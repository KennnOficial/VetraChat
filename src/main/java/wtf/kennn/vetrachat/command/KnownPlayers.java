package wtf.kennn.vetrachat.command;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

final class KnownPlayers {
    private KnownPlayers() {
    }

    /** Finds an online player, or an offline one this server remembers, without a web lookup. */
    static OfflinePlayer find(String name) {
        Player online = Bukkit.getPlayerExact(name);
        return online != null ? online : Bukkit.getOfflinePlayerIfCached(name);
    }
}
