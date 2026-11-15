package wtf.kennn.aurachat;

import java.util.Objects;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.aurachat.chat.ChatFormatter;
import wtf.kennn.aurachat.command.HelpMenu;
import wtf.kennn.aurachat.command.IgnoreCommand;
import wtf.kennn.aurachat.command.MessageCommand;
import wtf.kennn.aurachat.command.MuteCommand;
import wtf.kennn.aurachat.command.PublicChatCommand;
import wtf.kennn.aurachat.command.RootCommand;
import wtf.kennn.aurachat.integration.LobbyIntegration;
import wtf.kennn.aurachat.listener.ChatListener;
import wtf.kennn.aurachat.message.Messages;
import wtf.kennn.aurachat.messaging.PrivateMessageService;
import wtf.kennn.aurachat.moderation.ModerationService;
import wtf.kennn.aurachat.storage.PlayerState;

public final class AuraChat extends JavaPlugin {
    private PlayerState playerState;
    private LobbyIntegration lobbyIntegration;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        playerState = new PlayerState(this);
        playerState.load();
        Messages messages = new Messages(this);
        ModerationService moderation = new ModerationService(this, playerState, messages);
        PrivateMessageService conversations = new PrivateMessageService(playerState, messages, moderation);
        ChatFormatter formatter = new ChatFormatter(this);
        lobbyIntegration = new LobbyIntegration(this);

        registerCommand("aurachat", new RootCommand(messages, new HelpMenu(messages), this::reloadSettings));
        registerCommand("chat", new PublicChatCommand(playerState, messages));
        registerCommand("mute", new MuteCommand(playerState, messages, true));
        registerCommand("unmute", new MuteCommand(playerState, messages, false));
        registerCommand("ignore", new IgnoreCommand(playerState, messages));
        registerCommand("msg", new MessageCommand(conversations, messages, false));
        registerCommand("reply", new MessageCommand(conversations, messages, true));

        getServer().getPluginManager().registerEvents(
                new ChatListener(this, playerState, messages, moderation, formatter, conversations), this);
        getServer().getPluginManager().registerEvents(lobbyIntegration, this);
        lobbyIntegration.refresh();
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
        lobbyIntegration.refresh();
    }

    @Override
    public void onDisable() {
        if (lobbyIntegration != null) {
            lobbyIntegration.close();
        }
        if (playerState != null) {
            playerState.save();
        }
    }
}
