package wtf.kennn.vetrachat.listener;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.chat.ChatFormatter;
import wtf.kennn.vetrachat.chat.ChannelService;
import wtf.kennn.vetrachat.chat.MentionService;
import wtf.kennn.vetrachat.game.GameService;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.messaging.PrivateMessageService;
import wtf.kennn.vetrachat.moderation.ModerationService;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class ChatListener implements Listener {
    private static final long PREPARATION_TIMEOUT_SECONDS = 3;

    private final JavaPlugin plugin;
    private final PlayerState state;
    private final ChannelService channels;
    private final MentionService mentions;
    private final Messages messages;
    private final ModerationService moderation;
    private final ChatFormatter formatter;
    private final PrivateMessageService conversations;
    private final GameService games;

    public ChatListener(JavaPlugin plugin, PlayerState state, Messages messages,
                        ModerationService moderation, ChatFormatter formatter,
                        PrivateMessageService conversations, GameService games) {
        this.plugin = plugin;
        this.channels = new ChannelService(plugin, state);
        this.mentions = new MentionService(plugin, state);
        this.state = state;
        this.messages = messages;
        this.moderation = moderation;
        this.formatter = formatter;
        this.conversations = conversations;
        this.games = games;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Future<PreparedChat> pending = null;
        try {
            PreparedChat prepared;
            if (event.isAsynchronous()) {
                pending = plugin.getServer().getScheduler().callSyncMethod(plugin, () -> prepare(event));
                prepared = pending.get(PREPARATION_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } else {
                prepared = prepare(event);
            }
            apply(event, prepared);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            cancel(event, pending);
        } catch (CancellationException | IllegalPluginAccessException exception) {
            cancel(event, pending);
        } catch (ExecutionException | TimeoutException exception) {
            cancel(event, pending);
            plugin.getLogger().warning("Could not prepare public chat: " + exception.getClass().getSimpleName());
        }
    }

    private PreparedChat prepare(AsyncChatEvent event) {
        Player sender = event.getPlayer();
        String channel = state.channel(sender.getUniqueId());
        if (!channels.available(sender, channel)) {
            if (channels.available(sender, "global")) {
                channel = "global";
                state.channel(sender.getUniqueId(), channel);
            }
            messages.tell(sender, "channel-unavailable");
            return null;
        }
        if (!channel.equals("staff") && state.isLocked() && !sender.hasPermission("vetrachat.bypass.lock")) {
            messages.tell(sender, "locked");
            return null;
        }
        String text = PlainTextComponentSerializer.plainText().serialize(event.message());
        // Before the anti-spam, which would reject quick guesses. The winning message is replaced by the announcement.
        if (!state.isMuted(sender.getUniqueId()) && !channels.restricted(channel)
                && games.answer(sender, text, System.currentTimeMillis())) {
            return null;
        }
        String accepted = moderation.review(sender, text);
        if (accepted == null) {
            return null;
        }
        Component body = accepted.equals(text) ? event.message() : Component.text(accepted);
        Set<Audience> hiddenRecipients = new HashSet<>();
        for (Audience viewer : event.viewers()) {
            if (!channels.canReceive(sender, viewer, channel)) {
                hiddenRecipients.add(viewer);
            }
        }
        Set<Audience> recipients = new HashSet<>(event.viewers());
        recipients.removeAll(hiddenRecipients);
        Component rendered = formatter.format(sender, body, channel, mentions);
        Runnable notification = mentions.enabled(sender) ? () -> mentions.notifyRecipients(sender, accepted, recipients) : null;
        return new PreparedChat(rendered, hiddenRecipients, notification);
    }

    private void apply(AsyncChatEvent event, PreparedChat prepared) {
        if (prepared == null) {
            event.setCancelled(true);
            return;
        }
        event.renderer((source, displayName, message, viewer) -> prepared.message());
        event.viewers().removeAll(prepared.hiddenRecipients());
        if (prepared.notification() != null) {
            if (event.isAsynchronous()) {
                plugin.getServer().getScheduler().runTask(plugin, prepared.notification());
            } else {
                prepared.notification().run();
            }
        }
    }

    private void cancel(AsyncChatEvent event, Future<PreparedChat> pending) {
        if (pending != null) {
            pending.cancel(false);
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        moderation.forget(playerId);
        conversations.forget(playerId);
    }

    private record PreparedChat(Component message, Set<Audience> hiddenRecipients, Runnable notification) {
    }
}
