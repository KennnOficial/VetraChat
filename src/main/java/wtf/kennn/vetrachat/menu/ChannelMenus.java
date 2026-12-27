package wtf.kennn.vetrachat.menu;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.chat.ChannelService;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class ChannelMenus implements Listener, CommandExecutor, TabCompleter {
    private final JavaPlugin plugin;
    private final ChannelService channels;
    private final PlayerState state;
    private final Messages messages;
    private final Map<UUID, Input> pending = new ConcurrentHashMap<>();

    private Consumer<Player> gamesMenu;
    private Consumer<Player> languageMenu;

    private record Input(Consumer<String> accept, Runnable back) { }

    static final class Menu implements InventoryHolder {
        private Inventory inventory;
        private final UUID owner;
        private final Player viewer;
        private final boolean admin;
        private final Map<Integer, Runnable> actions = new HashMap<>();
        private Menu(Player player, boolean admin) {
            this.owner = player.getUniqueId();
            this.viewer = player;
            this.admin = admin;
        }
        @Override public Inventory getInventory() { return inventory; }
    }

    public ChannelMenus(JavaPlugin plugin, ChannelService channels, PlayerState state, Messages messages) {
        this.plugin = plugin;
        this.channels = channels;
        this.state = state;
        this.messages = messages;
    }

    public void languageMenu(Consumer<Player> menu) {
        this.languageMenu = menu;
    }

    public void gamesMenu(Consumer<Player> menu) {
        this.gamesMenu = menu;
    }

    String text(Player viewer, String key) {
        return messages.text(viewer, "menus." + key);
    }

    String line(Player viewer, String key, Object value) {
        String shown = value instanceof Boolean choice ? text(viewer, choice ? "yes" : "no") : String.valueOf(value);
        return text(viewer, key).replace("{value}", shown);
    }

    private String scope(Player viewer, String id) {
        return line(viewer, "scope", text(viewer, "scope-" + (channels.scope(id).equals("local") ? "local" : "global")));
    }

    void show(Player player, Menu menu) {
        player.openInventory(menu.inventory);
    }

    Menu menu(Player player, boolean admin, String title) {
        pending.remove(player.getUniqueId());
        Menu menu = new Menu(player, admin);
        menu.inventory = Bukkit.createInventory(menu, 54, messages.color(title));
        return menu;
    }

    void button(Menu menu, int slot, Material material, String title, List<String> lore, Runnable action) {
        ItemStack item = new ItemStack(material);
        var meta = item.getItemMeta();
        meta.displayName(messages.color(title));
        meta.lore(lore.stream().map(messages::color).toList());
        item.setItemMeta(meta);
        menu.inventory.setItem(slot, item);
        if (action != null) menu.actions.put(slot, action);
    }

    void button(Menu menu, int slot, Material material, String title, Runnable action) {
        button(menu, slot, material, title, List.of(text(menu.viewer, "click")), action);
    }

    public void admin(Player player) {
        if (!messages.allowed(player, "vetrachat.admin")) return;
        Menu menu = menu(player, true, text(player, "admin-title"));
        button(menu, 20, Material.CHEST, text(player, "channels-button"), () -> list(player, true, 0));
        button(menu, 22, Material.COMPARATOR, text(player, "settings-button"), () -> settings(player, 0));
        button(menu, 24, Material.BOOK, text(player, "player-button"), () -> list(player, false, 0));
        if (languageMenu != null) button(menu, 33, Material.WRITABLE_BOOK, text(player, "languages-button"), () -> languageMenu.accept(player));
        if (gamesMenu != null) button(menu, 31, Material.JUKEBOX, text(player, "games-button"), () -> gamesMenu.accept(player));
        player.openInventory(menu.inventory);
    }

    public void list(Player player, boolean admin, int requestedPage) {
        if (admin && !messages.allowed(player, "vetrachat.admin")) return;
        if (!admin && !channels.available(player, state.channel(player.getUniqueId())) && channels.available(player, "global")) {
            state.channel(player.getUniqueId(), "global");
            state.save();
        }
        List<String> ids = channels.ids().stream().filter(id -> admin || channels.available(player, id)).toList();
        int page = Math.max(0, Math.min(requestedPage, Math.max(0, (ids.size() - 1) / 45)));
        Menu menu = menu(player, admin, text(player, admin ? "manage-title" : "channels-title"));
        for (int index = page * 45; index < Math.min(ids.size(), page * 45 + 45); index++) {
            String id = ids.get(index);
            boolean active = id.equals(state.channel(player.getUniqueId()));
            Material icon = Material.matchMaterial(plugin.getConfig().getString("channels." + id + ".icon", "PAPER"));
            if (icon == null || icon.isAir() || !icon.isItem()) icon = Material.PAPER;
            List<String> lore = new ArrayList<>();
            lore.add(line(player, "id", id));
            lore.add(scope(player, id));
            lore.add(line(player, "enabled", channels.enabled(id)));
            lore.add(active ? text(player, "active") : text(player, "select"));
            if (admin) lore.add(text(player, "edit"));
            button(menu, index % 45, active ? Material.LIME_DYE : icon, "&6" + channels.name(id), lore, () -> {
                if (admin) edit(player, id);
                else if (channels.available(player, id)) {
                    state.channel(player.getUniqueId(), id);
                    state.save();
                    list(player, false, page);
                } else {
                    messages.tell(player, "channel-unavailable");
                    list(player, false, page);
                }
            });
        }
        navigation(menu, page, ids.size(), next -> list(player, admin, next));
        if (admin) {
            button(menu, 49, Material.ANVIL, text(player, "create"), () -> prompt(player, text(player, "create-prompt"), input -> {
                channels.create(input.trim().toLowerCase(java.util.Locale.ROOT), player);
                edit(player, input.trim().toLowerCase(java.util.Locale.ROOT));
            }, () -> list(player, true, page)));
            button(menu, 48, Material.ARROW, text(player, "back"), () -> admin(player));
        }
        player.openInventory(menu.inventory);
    }

    void navigation(Menu menu, int page, int count, Consumer<Integer> open) {
        if (page > 0) button(menu, 45, Material.ARROW, text(menu.viewer, "previous"), () -> open.accept(page - 1));
        if ((page + 1) * 45 < count) button(menu, 53, Material.ARROW, text(menu.viewer, "next"), () -> open.accept(page + 1));
    }

    private void edit(Player player, String id) {
        if (!channels.ids().contains(id)) { list(player, true, 0); return; }
        Menu menu = menu(player, true, "&6" + channels.name(id));
        String base = "channels." + id + ".";
        editButton(menu, 10, Material.NAME_TAG, base + "display-name", channels.name(id), () -> edit(player, id));
        editButton(menu, 11, Material.PAPER, id.equals("global") ? "chat.format" : base + "format", plugin.getConfig().getString(id.equals("global") ? "chat.format" : base + "format", "&6[" + id + "] &f{player} &8» &r{message}"), () -> edit(player, id));
        editButton(menu, 12, Material.TRIPWIRE_HOOK, base + "permission", "vetrachat.channel." + id, () -> edit(player, id));
        editButton(menu, 13, Material.COMPASS, base + "radius", plugin.getConfig().getDouble(base + "radius", 100), () -> edit(player, id));
        editButton(menu, 14, Material.ITEM_FRAME, base + "icon", "PAPER", () -> edit(player, id));
        button(menu, 15, Material.ENDER_PEARL, scope(player, id), () -> {
            plugin.getConfig().set(base + "scope", channels.scope(id).equals("local") ? "global" : "local");
            save(() -> edit(player, id));
        });
        button(menu, 16, Material.IRON_DOOR, line(player, "restricted", channels.restricted(id)), () -> {
            plugin.getConfig().set(base + "restricted", !channels.restricted(id));
            save(() -> edit(player, id));
        });
        button(menu, 22, Material.LEVER, line(player, "enabled", channels.enabled(id)), () -> {
            if (!id.equals("global")) plugin.getConfig().set(base + "enabled", !channels.enabled(id));
            save(() -> edit(player, id));
        });
        button(menu, 30, Material.PLAYER_HEAD, text(player, "members"), () -> members(player, id, 0));
        button(menu, 32, Material.WRITABLE_BOOK, text(player, "add-member"), () -> prompt(player,
                text(player, "member-prompt"), input -> {
                    if (!(input.startsWith("+") || input.startsWith("-") || input.startsWith("="))) throw new IllegalArgumentException("error-member-sign");
                    String target = input.substring(1).trim();
                    UUID uuid;
                    try { uuid = UUID.fromString(target); }
                    catch (IllegalArgumentException exception) {
                        var known = Bukkit.getOfflinePlayerIfCached(target);
                        if (known == null) throw new IllegalArgumentException("error-member-unknown");
                        uuid = known.getUniqueId();
                    }
                    if (input.startsWith("=")) channels.inherit(id, uuid.toString());
                    else channels.membership(id, uuid.toString(), input.startsWith("+"));
                    members(player, id, 0);
                }, () -> edit(player, id)));
        if (!List.of("global", "local", "staff").contains(id)) {
            button(menu, 40, Material.BARRIER, text(player, "delete"), () -> confirmDelete(player, id));
        }
        button(menu, 45, Material.ARROW, text(player, "back"), () -> list(player, true, 0));
        player.openInventory(menu.inventory);
    }

    private void confirmDelete(Player player, String id) {
        Menu menu = menu(player, true, text(player, "confirm"));
        button(menu, 20, Material.RED_CONCRETE, line(player, "delete-channel", id), () -> {
            plugin.getConfig().set("channels." + id, null);
            save(() -> list(player, true, 0));
        });
        button(menu, 24, Material.LIME_CONCRETE, text(player, "cancel"), () -> edit(player, id));
        player.openInventory(menu.inventory);
    }

    private void members(Player player, String id, int requestedPage) {
        var users = new java.util.LinkedHashMap<UUID, String>();
        for (Player online : Bukkit.getOnlinePlayers()) users.put(online.getUniqueId(), online.getName());
        for (String key : List.of("members", "blocked")) {
            for (String uuid : plugin.getConfig().getStringList("channels." + id + "." + key)) {
                try { users.putIfAbsent(UUID.fromString(uuid), uuid); } catch (IllegalArgumentException ignored) { }
            }
        }
        var ids = new ArrayList<>(users.keySet());
        int page = Math.max(0, Math.min(requestedPage, Math.max(0, (ids.size() - 1) / 45)));
        Menu menu = menu(player, true, text(player, "members-title") + " &8| " + id);
        for (int index = page * 45; index < Math.min(ids.size(), page * 45 + 45); index++) {
            UUID uuid = ids.get(index);
            var online = Bukkit.getPlayer(uuid);
            boolean blocked = plugin.getConfig().getStringList("channels." + id + ".blocked").contains(uuid.toString());
            boolean granted = plugin.getConfig().getStringList("channels." + id + ".members").contains(uuid.toString());
            boolean access = online != null ? channels.access(online, id) : granted && !blocked;
            button(menu, index % 45, access ? Material.LIME_DYE : Material.GRAY_DYE, "&e" + users.get(uuid),
                    List.of(line(player, "access", access), line(player, "grant", granted), line(player, "denial", blocked),
                            text(player, "toggle-member")), () -> {
                        channels.membership(id, uuid.toString(), !access);
                        members(player, id, page);
                    });
        }
        navigation(menu, page, ids.size(), next -> members(player, id, next));
        button(menu, 49, Material.ARROW, text(player, "back"), () -> edit(player, id));
        player.openInventory(menu.inventory);
    }

    private void settings(Player player, int requestedPage) {
        var config = plugin.getConfig();
        List<String> keys = config.getKeys(true).stream().filter(key -> !config.isConfigurationSection(key))
                .filter(key -> !key.startsWith("channels.") && !key.startsWith("games.")).sorted(Comparator.naturalOrder()).toList();
        int page = Math.max(0, Math.min(requestedPage, Math.max(0, (keys.size() - 1) / 45)));
        Menu menu = menu(player, true, text(player, "settings-title"));
        for (int index = page * 45; index < Math.min(keys.size(), page * 45 + 45); index++) {
            String key = keys.get(index);
            editButton(menu, index % 45, Material.COMPARATOR, key, config.get(key), () -> settings(player, page));
        }
        navigation(menu, page, keys.size(), next -> settings(player, next));
        button(menu, 49, Material.ARROW, text(player, "back"), () -> admin(player));
        player.openInventory(menu.inventory);
    }

    void editButton(Menu menu, int slot, Material icon, String path, Object fallback, Runnable back) {
        Object current = plugin.getConfig().get(path, fallback);
        button(menu, slot, icon, "&6" + path, List.of("&7" + current, text(menu.viewer, "edit-value")), () -> {
            Player player = Bukkit.getPlayer(menu.owner);
            if (player == null) return;
            if (current instanceof Boolean value) {
                plugin.getConfig().set(path, !value);
                save(back);
                return;
            }
            prompt(player, text(player, "value-prompt"), input -> {
                if (path.startsWith("channels.")) {
                    String id = path.split("\\.")[1];
                    if (!channels.ids().contains(id)) throw new IllegalArgumentException("error-channel-gone");
                }
                Object value = path.endsWith(".permission") && input.equalsIgnoreCase("none") ? "" : input;
                if (current instanceof Number) {
                    double number = Double.parseDouble(input);
                    if (!Double.isFinite(number) || number < 0) throw new IllegalArgumentException("error-number");
                    if (path.endsWith("max-caps-percent") && number > 100) throw new IllegalArgumentException("error-percent");
                    if (current instanceof Integer || current instanceof Long) {
                        if (number != Math.floor(number) || number > Integer.MAX_VALUE) throw new IllegalArgumentException("error-whole");
                        value = (int) number;
                    } else value = number;
                } else if (current instanceof List<?>) value = List.of(input.split("\\|", -1));
                if (path.endsWith(".icon")) {
                    Material material = Material.matchMaterial(input);
                    if (material == null || material.isAir() || !material.isItem()) throw new IllegalArgumentException("error-material");
                    value = material.name();
                }
                if (path.endsWith(".format") && !input.contains("{message}")) throw new IllegalArgumentException("error-format");
                plugin.getConfig().set(path, value);
                save(back);
            }, back);
        });
    }

    void save(Runnable back) {
        plugin.saveConfig();
        back.run();
    }

    /** Checks report the menu text to show; anything else comes from reading a number. */
    private String problem(Player player, IllegalArgumentException exception) {
        String key = String.valueOf(exception.getMessage());
        return text(player, key.startsWith("error-") ? key : "error-number");
    }

    void prompt(Player player, String instruction, Consumer<String> accept, Runnable back) {
        player.closeInventory();
        Input input = new Input(accept, back);
        pending.put(player.getUniqueId(), input);
        player.sendMessage(messages.color("&6VetraChat &8» &e" + instruction));
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (pending.remove(player.getUniqueId(), input) && player.isOnline()) {
                player.sendMessage(messages.color(text(player, "expired")));
            }
        }, 1200L);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void input(AsyncChatEvent event) {
        Input input = pending.remove(event.getPlayer().getUniqueId());
        if (input == null) return;
        event.setCancelled(true);
        String value = PlainTextComponentSerializer.plainText().serialize(event.message());
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            Player player = event.getPlayer();
            if (!player.isOnline() || !messages.allowed(player, "vetrachat.admin")) return;
            if (List.of("cancel", "cancelar").contains(value.trim().toLowerCase(java.util.Locale.ROOT))) { input.back.run(); return; }
            try {
                if (value.length() > 1024) throw new IllegalArgumentException("error-length");
                input.accept.accept(value);
            } catch (IllegalArgumentException exception) {
                player.sendMessage(messages.color("&c" + problem(player, exception)));
                prompt(player, text(player, "retry"), input.accept, input.back);
            }
        });
    }

    @EventHandler public void quit(PlayerQuitEvent event) { pending.remove(event.getPlayer().getUniqueId()); }

    @EventHandler public void click(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !menu.owner.equals(player.getUniqueId())) return;
        if (menu.admin && !player.hasPermission("vetrachat.admin")) { player.closeInventory(); return; }
        Runnable action = menu.actions.get(event.getRawSlot());
        if (action != null) plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && (!menu.admin || player.hasPermission("vetrachat.admin"))
                    && player.getOpenInventory().getTopInventory().getHolder() == menu) action.run();
        });
    }

    @EventHandler public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }

    public void close() {
        pending.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Menu) player.closeInventory();
        }
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player player) list(player, false, 0);
        else messages.tell(sender, "players-only");
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        return List.of();
    }
}
