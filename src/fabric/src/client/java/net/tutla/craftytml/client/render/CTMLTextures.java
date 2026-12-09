package net.tutla.craftytml.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Resolves image names to textures and sizes for both backgrounds and <img>, so they agree.
 *
 * <p>The gui never measures textures, so sizes are read from the png header and cached.
 */
public final class CTMLTextures {
    /** PNG file signature. */
    private static final byte[] SIGNATURE = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };

    /** Bytes up to and including the IHDR width and height. */
    private static final int HEADER = 24;

    /** A found texture and its png size. */
    public record Texture(Identifier id, int width, int height) {
        /** Whether the size is known (not for missing images). */
        public boolean isMeasured(){ return width > 0 && height > 0; }
    }

    private static final Map<String, Texture> KNOWN = new HashMap<>();

    /** Size lookup, swappable for tests or other hosts. */
    public interface Sizes {
        /** { width, height }, or null if missing. */
        int[] sizeOf(Identifier id);
    }

    private static Sizes sizes = CTMLTextures::fromPacks;

    private CTMLTextures(){}

    /** Replaces the size lookup and clears the cache. */
    public static void sizedBy(Sizes lookup){
        sizes = lookup == null ? CTMLTextures::fromPacks : lookup;
        forget();
    }

    /**
     * The texture for an image name, or null if it isn't a valid identifier. Missing images still return, unsized, and
     * draw as the missing texture.
     */
    public static Texture of(String source){
        if (source == null || source.isBlank()) return null;
        Texture known = KNOWN.get(source);
        if (known != null) return known;

        Identifier id = Identifier.tryParse(source.strip());
        if (id == null) return null;

        int[] size = sizes.sizeOf(id);
        Texture texture = new Texture(id, size == null ? 0 : size[0], size == null ? 0 : size[1]);
        KNOWN.put(source, texture);
        return texture;
    }

    /** Clears cached sizes, for resource reloads. */
    public static void forget(){
        KNOWN.clear();
    }

    /** Reads the png size from the resource packs. */
    private static int[] fromPacks(Identifier id){
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getResourceManager() == null) return null;

        Optional<Resource> resource = minecraft.getResourceManager().getResource(id);
        if (resource.isEmpty()) return null;

        try (InputStream stream = resource.get().open()) {
            return size(stream.readNBytes(HEADER));
        } catch (IOException e) {
            return null;
        }
    }

    /** Width and height from a png header (the first chunk, big-endian), or null if not a png. */
    public static int[] size(byte[] header){
        if (header == null || header.length < HEADER) return null;
        for (int i = 0; i < SIGNATURE.length; i++) if (header[i] != SIGNATURE[i]) return null;
        if (header[12] != 'I' || header[13] != 'H' || header[14] != 'D' || header[15] != 'R') return null;

        int width = int32(header, 16);
        int height = int32(header, 20);
        return width > 0 && height > 0 ? new int[]{ width, height } : null;
    }

    private static int int32(byte[] bytes, int at){
        return ((bytes[at] & 0xFF) << 24) | ((bytes[at + 1] & 0xFF) << 16)
                | ((bytes[at + 2] & 0xFF) << 8) | (bytes[at + 3] & 0xFF);
    }
}
