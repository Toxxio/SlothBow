package me.sloth;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class SlothBow {
    private static NamespacedKey key;

    public static void init(SlothPlugin plugin) { key = new NamespacedKey(plugin, "sloth_bow"); }

    private static Component line(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    public static ItemStack create() {
        ItemStack bow = new ItemStack(Material.BOW);
        ItemMeta meta = bow.getItemMeta();
        meta.displayName(line("☾ SLOTH ☽", NamedTextColor.AQUA).decorate(TextDecoration.BOLD));
        meta.lore(List.of(
                line("Why chase them? Let them sleep.", NamedTextColor.GRAY),
                line("Shift + Left Click: Eternal Slumber", NamedTextColor.WHITE),
                line("Shift + F: Thousand Naps", NamedTextColor.WHITE)));
        meta.setUnbreakable(true);
        meta.addEnchant(Enchantment.INFINITY, 1, true);
        meta.addEnchant(Enchantment.POWER, 5, true);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        bow.setItemMeta(meta);
        return bow;
    }

    public static boolean is(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }
}
