package net.tutla.craftytml.paper.render;

import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.render.CTMLLayout;

/**
 * Server-side text metrics matching the vanilla font, so layout matches what clients draw.
 *
 * <p>Uses vanilla ascii glyph advances (gap included); bold adds a pixel. Non-ascii is assumed 6 pixels. Resource pack
 * fonts aren't accounted for.
 */
final class GlyphMetrics implements CTMLLayout.TextMetrics {
    static final GlyphMetrics VANILLA = new GlyphMetrics();

    private static final int LINE_HEIGHT = 9;
    private static final int DEFAULT_ADVANCE = 6;
    private static final int[] ASCII = new int[128];

    static {
        java.util.Arrays.fill(ASCII, 32, 127, DEFAULT_ADVANCE);
        set(4, " I[]t(){}*\"");
        set(2, "!',.:;i|");
        set(3, "`l");
        set(5, "<>fk");
        set(7, "@~");
    }

    private static void set(int advance, String glyphs){
        for (char glyph : glyphs.toCharArray()) ASCII[glyph] = advance;
    }

    private GlyphMetrics(){}

    @Override
    public int width(String text){
        return measure(text, false);
    }

    @Override
    public int width(String text, ElementStyle style){
        return measure(text, style.get(ElementStyle.BOLD, false));
    }

    @Override
    public int lineHeight(){
        return LINE_HEIGHT;
    }

    @Override
    public int ascent(){
        return CTMLLayout.FONT_ASCENT;
    }

    /** Images are items, always 16x16. */
    @Override
    public int[] pictureSize(String source){
        return PaperImages.model(source) != null ? new int[]{ PaperImages.SIZE, PaperImages.SIZE } : null;
    }

    private static int measure(String text, boolean bold){
        int width = 0;
        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            width += advance(codePoint, bold);
        }
        return width;
    }

    /** Glyph advance; 0 for control characters. */
    static int advance(int codePoint, boolean bold){
        int advance = codePoint < ASCII.length ? ASCII[codePoint] : DEFAULT_ADVANCE;
        return advance == 0 ? 0 : advance + (bold ? 1 : 0);
    }
}
