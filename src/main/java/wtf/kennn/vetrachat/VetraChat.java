package wtf.kennn.vetrachat;

import java.util.Objects;
import wtf.kennn.vetrachat.command.ChannelCommand;
import wtf.kennn.vetrachat.command.PreferenceCommand;
import wtf.kennn.vetrachat.chat.ChannelService;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.chat.ChatFormatter;
import wtf.kennn.vetrachat.command.GameCommand;
import wtf.kennn.vetrachat.command.HelpMenu;
import wtf.kennn.vetrachat.command.IgnoreCommand;
import wtf.kennn.vetrachat.command.MessageCommand;
import wtf.kennn.vetrachat.command.MuteCommand;
import wtf.kennn.vetrachat.command.MuteHistoryCommand;
import wtf.kennn.vetrachat.command.PublicChatCommand;
import wtf.kennn.vetrachat.command.RootCommand;
import wtf.kennn.vetrachat.command.SocialSpyCommand;
import wtf.kennn.vetrachat.game.GameService;
import wtf.kennn.vetrachat.integration.LobbyIntegration;
import wtf.kennn.vetrachat.language.Languages;
import wtf.kennn.vetrachat.language.LegacyTexts;
import wtf.kennn.vetrachat.listener.ChatListener;
import wtf.kennn.vetrachat.listener.MuteListener;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.messaging.PrivateMessageService;
import wtf.kennn.vetrachat.moderation.ModerationService;
import wtf.kennn.vetrachat.moderation.StaffAlerts;
import wtf.kennn.vetrachat.storage.GameScores;
import wtf.kennn.vetrachat.storage.MuteHistory;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class VetraChat extends JavaPlugin {
    private wtf.kennn.vetrachat.menu.ChannelMenus menus;
    private PlayerState playerState;
    private Languages languages;
    private LobbyIntegration lobbyIntegration;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Messages messages = new Messages(this);
        messages.languages().load();
        LegacyTexts.migrate(this, messages.languages());
        getConfig().options().copyDefaults(true);
        saveConfig();
        playerState = new PlayerState(this);
        playerState.load();
        languages = messages.languages();
        StaffAlerts alerts = new StaffAlerts(this, messages);
        MuteHistory history = new MuteHistory(this);
        history.load();
        ModerationService moderation = new ModerationService(this, playerState, messages, alerts);
        PrivateMessageService conversations = new PrivateMessageService(playerState, messages, moderation);
        ChatFormatter formatter = new ChatFormatter(this, languages);
        lobbyIntegration = new LobbyIntegration(this);
        GameScores scores = new GameScores(this);
        scores.load();
        GameService games = new GameService(this, playerState, messages, scores, new java.util.Random());

        registerCommand("channel", new ChannelCommand(new ChannelService(this, playerState), playerState, messages));
        registerCommand("staffchat", new ChannelCommand(new ChannelService(this, playerState), playerState, messages));
        registerCommand("msgtoggle", new PreferenceCommand(playerState, messages, false));
        registerCommand("mentions", new PreferenceCommand(playerState, messages, true));
        menus = new wtf.kennn.vetrachat.menu.ChannelMenus(this, new ChannelService(this, playerState), playerState, messages);
        var gameMenus = new wtf.kennn.vetrachat.menu.GameMenus(this, menus, games, messages);
        menus.gamesMenu(gameMenus::open);
        menus.languageMenu(new wtf.kennn.vetrachat.menu.LanguageMenus(this, menus, messages)::open);
        registerCommand("chatgames", new GameCommand(games, scores, messages, gameMenus::open));
        RootCommand root = new RootCommand(messages, new HelpMenu(messages), this::reloadSettings);
        root.adminMenu(menus::admin);
        registerCommand("vetrachat", root);
        registerCommand("channels", menus);
        getServer().getPluginManager().registerEvents(menus, this);
        registerCommand("chat", new PublicChatCommand(playerState, messages));
        registerCommand("mute", new MuteCommand(playerState, messages, history, alerts, true));
        registerCommand("unmute", new MuteCommand(playerState, messages, history, alerts, false));
        registerCommand("mutehistory", new MuteHistoryCommand(history, messages));
        registerCommand("socialspy", new SocialSpyCommand(playerState, messages));
        registerCommand("ignore", new IgnoreCommand(playerState, messages));
        registerCommand("msg", new MessageCommand(conversations, messages, false));
        registerCommand("reply", new MessageCommand(conversations, messages, true));

        getServer().getPluginManager().registerEvents(
                new ChatListener(this, playerState, messages, moderation, formatter, conversations, games), this);
        getServer().getPluginManager().registerEvents(new MuteListener(this, playerState, moderation, alerts), this);
        getServer().getPluginManager().registerEvents(lobbyIntegration, this);
        lobbyIntegration.refresh();
        getServer().getScheduler().runTaskTimer(this, () -> {
            games.tick(System.currentTimeMillis());
            var expired = playerState.expireMutes();
            if (!expired.isEmpty()) {
                playerState.save();
                for (var playerId : expired) {
                    var player = getServer().getPlayer(playerId);
                    if (player != null) messages.tell(player, "unmuted");
                }
            }
        }, 20L, 20L);
    }

    private void registerCommand(String name, CommandExecutor handler) {
        var command = Objects.requireNonNull(getCommand(name), "Missing command in plugin.yml: " + name);
        command.setExecutor(handler);
        if (handler instanceof TabCompleter completer) {
            command.setTabCompleter(completer);
        }
    }

    private void reloadSettings() {
        reloadConfig();
        languages.load();
        lobbyIntegration.refresh();
    }

    @Override
    public void onDisable() {
        if (menus != null) menus.close();
        if (lobbyIntegration != null) {
            lobbyIntegration.close();
        }
        if (playerState != null) {
            playerState.save();
        }
    }
}
