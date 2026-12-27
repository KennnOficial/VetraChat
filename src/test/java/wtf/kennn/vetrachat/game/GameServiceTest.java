package wtf.kennn.vetrachat.game;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.GameScores;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GameServiceTest {
    @TempDir Path directory;
    private final PluginFixture fixture = new PluginFixture();
    private final PlayerState state = mock(PlayerState.class);
    private final Messages messages = mock(Messages.class);
    private final Server server = mock(Server.class);
    private final ConsoleCommandSender console = mock(ConsoleCommandSender.class);
    private final Player alice = fixture.player("Alice");
    private final Player bob = fixture.player("Bob");
    private final long now = System.currentTimeMillis();
    private GameScores scores;
    private GameService games;

    @BeforeEach void setUp() {
        when(fixture.plugin.getDataFolder()).thenReturn(directory.toFile());
        when(fixture.plugin.getServer()).thenReturn(server);
        when(server.getConsoleSender()).thenReturn(console);
        doReturn(List.of(alice, bob)).when(server).getOnlinePlayers();
        var scheduler = mock(BukkitScheduler.class);
        when(server.getScheduler()).thenReturn(scheduler);
        when(scheduler.runTask(any(), any(Runnable.class))).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return null;
        });
        when(alice.hasPermission("vetrachat.games.play")).thenReturn(true);
        fixture.config.set("games.types.trivia.entries.en", List.of("Capital de Francia? = París"));
        scores = new GameScores(fixture.plugin);
        games = new GameService(fixture.plugin, state, messages, scores, new Random());
    }

    @Test void onlyTheFirstPermittedAnswerWinsAndIsRewarded() {
        fixture.config.set("games.rewards", List.of("/give {player} diamond 1", "say hi"));
        assertFalse(games.answer(alice, "paris", now));
        assertTrue(games.start(GameType.TRIVIA, now));
        assertFalse(games.start(GameType.MATH, now));
        assertFalse(games.answer(bob, "paris", now + 1000));
        assertFalse(games.answer(alice, "roma", now + 1000));
        assertTrue(games.answer(alice, "PARIS", now + 1000));
        assertFalse(games.answer(alice, "paris", now + 1001));
        verify(server).dispatchCommand(console, "give Alice diamond 1");
        verify(server).dispatchCommand(console, "say hi");
        verify(messages).broadcast(eq("game-win"), anyMap());

        var restored = new GameScores(fixture.plugin);
        restored.load();
        assertEquals(List.of(new GameScores.Score("Alice", 1)), restored.top(10));
    }

    @Test void gameRewardsReplaceTheGeneralOnes() {
        fixture.config.set("games.rewards", List.of("general"));
        fixture.config.set("games.types.trivia.rewards", List.of("own {player}"));
        games.start(GameType.TRIVIA, now);
        games.answer(alice, "paris", now);
        verify(server).dispatchCommand(console, "own Alice");
        verify(server, never()).dispatchCommand(console, "general");
    }

    @Test void automaticGamesRespectIntervalPlayersAndLock() {
        long due = now + 601_000;
        games.tick(now + 1000);
        assertFalse(games.running());
        when(state.isLocked()).thenReturn(true);
        games.tick(due);
        assertFalse(games.running());
        when(state.isLocked()).thenReturn(false);
        doReturn(List.of(alice)).when(server).getOnlinePlayers();
        games.tick(due);
        assertFalse(games.running());
        doReturn(List.of(alice, bob)).when(server).getOnlinePlayers();
        games.tick(due);
        assertTrue(games.running());
        games.tick(due + 45_000);
        assertFalse(games.running());
        verify(messages).broadcast(eq("game-timeout"), anyMap());
        games.tick(due + 46_000);
        assertFalse(games.running());
    }

    @Test void disablingStopsTheRoundAndDisabledTypesAreNeverRandom() {
        games.start(GameType.TRIVIA, now);
        fixture.config.set("games.enabled", false);
        assertFalse(games.answer(alice, "paris", now));
        games.tick(now);
        assertFalse(games.running());
        assertFalse(games.start(null, now));
        fixture.config.set("games.enabled", true);
        for (GameType type : GameType.values()) fixture.config.set(type.path() + ".enabled", false);
        assertFalse(games.start(null, now));
        assertTrue(games.start(GameType.MATH, now));
        assertTrue(games.stop(now));
        assertFalse(games.stop(now));
    }
}
