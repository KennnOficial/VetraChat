package wtf.kennn.vetrachat.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.game.GameService;
import wtf.kennn.vetrachat.game.GameType;
import wtf.kennn.vetrachat.game.RoundFactory;
import wtf.kennn.vetrachat.language.Languages;
import wtf.kennn.vetrachat.message.Messages;

/** Game screens, built with the inventory and chat input handling of ChannelMenus. */
public final class GameMenus {
    private final JavaPlugin plugin;
    private final ChannelMenus menus;
    private final GameService games;
    private final Messages messages;

    public GameMenus(JavaPlugin plugin, ChannelMenus menus, GameService games, Messages messages) {
        this.plugin = plugin;
        this.menus = menus;
        this.games = games;
        this.messages = messages;
    }

    public void open(Player player) {
        if (!messages.allowed(player, "vetrachat.admin")) return;
        Runnable here = () -> open(player);
        var menu = menus.menu(player, true, menus.text(player, "games-title"));
        menus.editButton(menu, 10, Material.LEVER, "games.enabled", true, here);
        menus.editButton(menu, 11, Material.REPEATER, "games.automatic", true, here);
        menus.editButton(menu, 12, Material.CLOCK, "games.interval-seconds", 600, here);
        menus.editButton(menu, 13, Material.COMPASS, "games.duration-seconds", 45, here);
        menus.editButton(menu, 14, Material.PLAYER_HEAD, "games.min-players", 2, here);
        menus.editButton(menu, 15, Material.ENDER_EYE, "games.show-answer", true, here);
        menus.button(menu, 16, Material.NOTE_BLOCK, menus.text(player, "games-sounds"), () -> sounds(player));

        int slot = 28;
        for (GameType type : GameType.values()) {
            boolean enabled = plugin.getConfig().getBoolean(type.path() + ".enabled");
            List<String> lore = new ArrayList<>(List.of(menus.line(player, "enabled", enabled)));
            if (type.usesEntries()) lore.add(menus.line(player, "entries", games.entryCount(type)));
            lore.add(menus.text(player, "click"));
            menus.button(menu, slot++, icon(type), "&6" + menus.text(player, "type-" + type.id()), lore, () -> type(player, type));
        }
        menus.button(menu, 34, Material.CHEST, menus.text(player, "games-rewards"),
                () -> rewards(player, "games.rewards", here));

        menus.button(menu, 45, Material.ARROW, menus.text(player, "back"), () -> menus.admin(player));
        menus.button(menu, 48, Material.LIME_DYE, menus.text(player, "games-start"), () -> start(player, null));
        menus.button(menu, 50, Material.RED_DYE, menus.text(player, "games-stop"), () -> {
            if (!games.stop(System.currentTimeMillis())) messages.tell(player, "game-none");
        });
        menus.show(player, menu);
    }

    private Material icon(GameType type) {
        return switch (type) {
            case TRIVIA -> Material.BOOK;
            case UNSCRAMBLE -> Material.HOPPER;
            case COMPLETE -> Material.NAME_TAG;
            case MATH -> Material.COMPARATOR;
            case TYPING -> Material.FEATHER;
        };
    }

    private void start(Player player, GameType type) {
        player.closeInventory();
        if (games.running()) messages.tell(player, "game-running");
        else if (!games.start(type, System.currentTimeMillis())) messages.tell(player, "game-unavailable");
    }

    private void type(Player player, GameType type) {
        Runnable here = () -> type(player, type);
        String path = type.path();
        var menu = menus.menu(player, true, menus.text(player, "games-title") + " &8| " + menus.text(player, "type-" + type.id()));
        menus.editButton(menu, 20, Material.LEVER, path + ".enabled", true, here);
        if (type == GameType.MATH) {
            menus.editButton(menu, 21, Material.COMPARATOR, path + ".max-number", 50, here);
            menus.editButton(menu, 22, Material.COMPARATOR, path + ".max-factor", 12, here);
            menus.editButton(menu, 23, Material.PAPER, path + ".operations", List.of("+", "-", "*"), here);
        } else {
            int slot = 21;
            for (String language : Languages.CODES) {
                boolean used = language.equals(Languages.defaultCode(plugin));
                menus.button(menu, slot++, used ? Material.ENCHANTED_BOOK : Material.WRITABLE_BOOK,
                        menus.text(player, "games-entries") + " &8(" + language + ")",
                    () -> list(player, RoundFactory.entriesPath(type, language), 0, here, menus.text(player, "games-entry-prompt-" + type.id()),
                            entry -> RoundFactory.problem(type, entry)));
            }
        }
        if (type == GameType.COMPLETE) menus.editButton(menu, 31, Material.GLASS, path + ".hidden-percent", 50, here);
        menus.button(menu, 24, Material.CHEST, menus.text(player, "games-type-rewards"),
                () -> rewards(player, path + ".rewards", here));
        menus.button(menu, 40, Material.LIME_DYE, menus.text(player, "games-start-type"), () -> start(player, type));
        menus.button(menu, 45, Material.ARROW, menus.text(player, "back"), () -> open(player));
        menus.show(player, menu);
    }

    private void sounds(Player player) {
        var menu = menus.menu(player, true, menus.text(player, "games-sounds"));
        int row = 10;
        for (String sound : List.of("start", "win")) {
            String path = "games.sounds." + sound;
            menus.editButton(menu, row, Material.LEVER, path + ".enabled", true, () -> sounds(player));
            menus.editButton(menu, row + 1, Material.NOTE_BLOCK, path + ".name", "", () -> sounds(player));
            menus.editButton(menu, row + 2, Material.BELL, path + ".volume", 0.7, () -> sounds(player));
            menus.editButton(menu, row + 3, Material.AMETHYST_SHARD, path + ".pitch", 1.0, () -> sounds(player));
            row += 18;
        }
        menus.button(menu, 45, Material.ARROW, menus.text(player, "back"), () -> open(player));
        menus.show(player, menu);
    }

    private void rewards(Player player, String path, Runnable back) {
        list(player, path, 0, back, menus.text(player, "games-reward-prompt"),
                command -> command.replace("/", "").isBlank() ? "error-command" : null);
    }

    /** Edits a list one entry at a time. The check returns what is wrong with an entry, or null. */
    private void list(Player player, String path, int requestedPage, Runnable back, String prompt, Function<String, String> check) {
        List<String> entries = plugin.getConfig().getStringList(path);
        int page = Math.max(0, Math.min(requestedPage, Math.max(0, (entries.size() - 1) / 45)));
        Runnable here = () -> list(player, path, page, back, prompt, check);
        var menu = menus.menu(player, true, menus.text(player, "games-list-title"));
        for (int index = page * 45; index < Math.min(entries.size(), page * 45 + 45); index++) {
            String entry = entries.get(index);
            String problem = check.apply(entry);
            List<String> lore = new ArrayList<>();
            if (problem != null) lore.add(menus.line(player, "games-ignored", menus.text(player, problem)));
            lore.add(menus.text(player, "games-entry-click"));
            menus.button(menu, index % 45, problem == null ? Material.PAPER : Material.BARRIER, "&f" + entry, lore,
                    () -> entry(player, path, entry, here, prompt, check));
        }
        menus.navigation(menu, page, entries.size(), next -> list(player, path, next, back, prompt, check));
        menus.button(menu, 48, Material.ARROW, menus.text(player, "back"), back);
        menus.button(menu, 50, Material.ANVIL, menus.text(player, "games-add"), () -> menus.prompt(player, prompt, input -> {
            List<String> updated = new ArrayList<>(plugin.getConfig().getStringList(path));
            updated.add(checked(input, check));
            save(path, updated, () -> list(player, path, Integer.MAX_VALUE, back, prompt, check));
        }, here));
        menus.show(player, menu);
    }

    private void entry(Player player, String path, String entry, Runnable back, String prompt, Function<String, String> check) {
        var menu = menus.menu(player, true, menus.text(player, "games-list-title"));
        menus.button(menu, 13, Material.PAPER, "&f" + entry, List.of(), null);
        menus.button(menu, 29, Material.WRITABLE_BOOK, menus.text(player, "games-edit"), () -> menus.prompt(player, prompt,
                input -> replace(path, entry, checked(input, check), back), back));
        menus.button(menu, 33, Material.RED_CONCRETE, menus.text(player, "games-delete"), () -> replace(path, entry, null, back));
        menus.button(menu, 45, Material.ARROW, menus.text(player, "back"), back);
        menus.show(player, menu);
    }

    private String checked(String input, Function<String, String> check) {
        String entry = input.strip();
        String problem = check.apply(entry);
        if (problem != null) throw new IllegalArgumentException(problem);
        return entry;
    }

    /** Finds the entry by its text, since someone else may have changed the list meanwhile. */
    private void replace(String path, String entry, String replacement, Runnable back) {
        List<String> updated = new ArrayList<>(plugin.getConfig().getStringList(path));
        int index = updated.indexOf(entry);
        if (index >= 0) {
            if (replacement == null) updated.remove(index);
            else updated.set(index, replacement);
        }
        save(path, updated, back);
    }

    private void save(String path, List<String> entries, Runnable next) {
        plugin.getConfig().set(path, entries);
        menus.save(next);
    }
}
