package wtf.kennn.vetrachat.messaging;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.moderation.ModerationService;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class PrivateMessageService {
    private final PlayerState state;
    private final Messages messages;
    private final ModerationService moderation;
    private final Map<UUID, UUID> lastContact = new HashMap<>();

    public PrivateMessageService(PlayerState state, Messages messages, ModerationService moderation) {
        this.state = state;
        this.messages = messages;
        this.moderation = moderation;
    }

    public void sendTo(Player sender, String recipientName, String text) {
        Player recipient = Bukkit.getPlayerExact(recipientName);
        if (recipient == null || !sender.canSee(recipient)) {
            messages.tell(sender, "not-online");
            return;
        }
        deliver(sender, recipient, text);
    }

    public void reply(Player sender, String text) {
        UUID contactId = lastContact.get(sender.getUniqueId());
        Player recipient = contactId == null ? null : Bukkit.getPlayer(contactId);
        if (recipient == null) {
            messages.tell(sender, "no-reply");
            return;
        }
        if (text.isBlank()) {
            messages.tell(sender, "usage-reply");
            return;
        }
        deliver(sender, recipient, text);
    }

    private void deliver(Player sender, Player recipient, String text) {
        if (sender.equals(recipient)) {
            messages.tell(sender, "self");
            return;
        }
        UUID senderId = sender.getUniqueId();
        UUID recipientId = recipient.getUniqueId();
        if (state.privateDisabled(senderId) || state.privateDisabled(recipientId)) {
            messages.tell(sender, "private-unavailable");
            return;
        }
        if (state.ignores(senderId, recipientId) || state.ignores(recipientId, senderId)) {
            messages.tell(sender, "unavailable");
            return;
        }
        String accepted = moderation.review(sender, text);
        if (accepted == null) {
            return;
        }
        Component body = sender.hasPermission("vetrachat.color")
                ? messages.color(accepted) : Component.text(accepted);
        Map<String, Component> values = Map.of(
                "sender", Component.text(sender.getName()),
                "recipient", Component.text(recipient.getName()),
                "message", body);
        messages.sendTemplate(sender, "messages.private-sent",
                "&8[&6You &8→ &e{recipient}&8] &r{message}", values);
        messages.sendTemplate(recipient, "messages.private-received",
                "&8[&6{sender} &8→ &eYou&8] &r{message}", values);
        messages.sound(recipient, "private-messages.sound");
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(sender) && !viewer.equals(recipient) && state.socialSpy(viewer.getUniqueId())
                    && viewer.hasPermission("vetrachat.socialspy")) {
                messages.sendTemplate(viewer, "messages.private-spy",
                        "&8[&cSpy&8] &6{sender} &8→ &e{recipient}&8: &7{message}", values);
            }
        }
        lastContact.put(senderId, recipientId);
        lastContact.put(recipientId, senderId);
    }

    public void forget(UUID playerId) {
        lastContact.remove(playerId);
        lastContact.values().removeIf(playerId::equals);
    }
}
