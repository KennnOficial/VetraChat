package wtf.kennn.vetrachat.menu;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.language.Languages;
import wtf.kennn.vetrachat.message.Messages;

/** Chooses the default language and edits the texts of each one. */
public final class LanguageMenus {
    private final JavaPlugin plugin;
    private final ChannelMenus menus;
    private final Languages languages;
    private final Messages messages;

    public LanguageMenus(JavaPlugin plugin, ChannelMenus menus, Messages messages) {
        this.plugin = plugin;
        this.menus = menus;
        this.languages = messages.languages();
        this.messages = messages;
    }

    public void open(Player player) {
        if (!messages.allowed(player, "vetrachat.admin")) return;
        var menu = menus.menu(player, true, menus.text(player, "languages-title"));
        int slot = 20;
        for (String code : Languages.CODES) {
            boolean chosen = code.equals(Languages.defaultCode(plugin));
            menus.button(menu, slot, chosen ? Material.ENCHANTED_BOOK : Material.BOOK, "&6" + name(code),
                    List.of(menus.text(player, chosen ? "language-default" : "language-open")), () -> texts(player, code, 0));
            slot += 2;
        }
        menus.editButton(menu, 40, Material.PLAYER_HEAD, "language.use-client-language", true, () -> open(player));
        menus.button(menu, 45, Material.ARROW, menus.text(player, "back"), () -> menus.admin(player));
        menus.show(player, menu);
    }

    private String name(String code) {
        return languages.text(code, "name");
    }

    private void texts(Player player, String code, int requestedPage) {
        List<String> keys = languages.keys(code).stream().filter(key -> !key.equals("name")).toList();
        int page = Math.max(0, Math.min(requestedPage, (keys.size() - 1) / 45));
        var menu = menus.menu(player, true, "&6" + name(code));
        for (int index = page * 45; index < Math.min(keys.size(), page * 45 + 45); index++) {
            String key = keys.get(index);
            menus.button(menu, index % 45, Material.PAPER, "&6" + key,
                    List.of("&f" + languages.text(code, key), menus.text(player, "language-edit")), () -> edit(player, code, key, page));
        }
        menus.navigation(menu, page, keys.size(), next -> texts(player, code, next));
        menus.button(menu, 48, Material.ARROW, menus.text(player, "back"), () -> open(player));
        if (!code.equals(Languages.defaultCode(plugin))) {
            menus.button(menu, 50, Material.LIME_DYE, menus.text(player, "language-choose"), () -> {
                plugin.getConfig().set("language.default", code);
                menus.save(() -> open(player));
            });
        }
        menus.show(player, menu);
    }

    private void edit(Player player, String code, String key, int page) {
        menus.prompt(player, menus.text(player, "language-prompt"), input -> {
            languages.put(code, key, input);
            languages.save(code);
            texts(player, code, page);
        }, () -> texts(player, code, page));
    }
}
