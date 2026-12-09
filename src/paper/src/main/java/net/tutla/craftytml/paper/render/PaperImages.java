package net.tutla.craftytml.paper.render;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Locale;

/**
 * Server-side <img>: shows the texture's item, drawn by the client. {@code minecraft:textures/item/diamond.png} is the
 * diamond, {@code minecraft:textures/block/stone.png} the stone block; item ids like {@code minecraft:diamond} also
 * work. Other namespaces are item models, for resource pack items.
 *
 * <p>Minecraft textures without a matching item (e.g. {@code block/oak_log_top}) are omitted. All images are 16x16.
 */
final class PaperImages {
    static final int SIZE = 16;

    private PaperImages(){}

    /** The item model for a source, or null. */
    static NamespacedKey model(String source){
        if (source == null || source.isBlank()) return null;
        String name = source.trim().toLowerCase(Locale.ROOT);
        int colon = name.indexOf(':');
        String namespace = colon < 0 ? NamespacedKey.MINECRAFT : name.substring(0, colon);
        String path = colon < 0 ? name : name.substring(colon + 1);
        if (path.startsWith("textures/")) path = path.substring("textures/".length());
        if (path.endsWith(".png")) path = path.substring(0, path.length() - ".png".length());
        if (path.startsWith("item/")) path = path.substring("item/".length());
        else if (path.startsWith("block/")) path = path.substring("block/".length());

        NamespacedKey key = NamespacedKey.fromString(namespace + ":" + path);
        if (key == null) return null;
        if (!key.getNamespace().equals(NamespacedKey.MINECRAFT)) return key;
        Material material = Material.matchMaterial(key.toString());
        return material != null && material.isItem() ? key : null;
    }

    /** The display stack for a model. */
    static ItemStack stack(NamespacedKey model){
        if (model.getNamespace().equals(NamespacedKey.MINECRAFT)) {
            Material material = Material.matchMaterial(model.toString());
            if (material != null && material.isItem()) return new ItemStack(material);
        }
        ItemStack stack = new ItemStack(Material.PAPER);
        ItemMeta meta = stack.getItemMeta(); // only air has no meta
        meta.setItemModel(model);
        stack.setItemMeta(meta);
        return stack;
    }
}
