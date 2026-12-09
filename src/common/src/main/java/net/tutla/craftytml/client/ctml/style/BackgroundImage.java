package net.tutla.craftytml.client.ctml.style;

import java.util.ArrayList;
import java.util.List;

/**
 * A background image: source, size, position and repeat. Tile placement is computed here, independent of drawing.
 *
 * <p>source is a texture identifier ("craftytml:textures/gui/panel.png"). An explicit width or height overrides fit, as
 * with css background-size.
 */
public record BackgroundImage(String source, Fit fit, Length width, Length height,
                              Length x, Length y, Repeat repeat) {

    /** AUTO is natural size; COVER is the smallest that covers the box; CONTAIN the largest that fits. */
    public enum Fit { AUTO, COVER, CONTAIN }

    public enum Repeat { REPEAT, REPEAT_X, REPEAT_Y, NO_REPEAT }

    /** Minimum tile size, so a zero size can't request endless tiles. */
    private static final int LEAST = 1;

    /** Maximum tiles drawn. */
    public static final int MOST_TILES = 4096;

    /** No background image; the starting value for every background class. */
    public static final BackgroundImage NONE =
            new BackgroundImage(null, Fit.AUTO, null, null, null, null, Repeat.REPEAT);

    public static BackgroundImage of(String source){
        return NONE.withSource(source);
    }

    public BackgroundImage withSource(String source){
        return new BackgroundImage(source, fit, width, height, x, y, repeat);
    }

    public BackgroundImage withFit(Fit fit){
        return new BackgroundImage(source, fit, null, null, x, y, repeat);
    }

    public BackgroundImage withSize(Length width, Length height){
        return new BackgroundImage(source, Fit.AUTO, width, height, x, y, repeat);
    }

    public BackgroundImage withPosition(Length x, Length y){
        return new BackgroundImage(source, fit, width, height, x, y, repeat);
    }

    public BackgroundImage withRepeat(Repeat repeat){
        return new BackgroundImage(source, fit, width, height, x, y, repeat);
    }

    /** Whether a source is set. */
    public boolean isDrawable(){
        return source != null && !source.isBlank();
    }

    /** One tile's screen rectangle; the full image is drawn into it. */
    public record Tile(int x, int y, int width, int height) {
        public int right(){ return x + width; }
        public int bottom(){ return y + height; }
    }

    /** Size of one tile as { width, height }. Setting only one axis keeps the aspect ratio. */
    public int[] size(int areaWidth, int areaHeight, int imageWidth, int imageHeight,
                      int viewWidth, int viewHeight){
        if (imageWidth <= 0 || imageHeight <= 0) return new int[]{ 0, 0 };

        if (width != null || height != null) {
            int sized = width == null ? Length.UNRESOLVED
                    : width.resolve(areaWidth, viewWidth, viewHeight);
            int tall = height == null ? Length.UNRESOLVED
                    : height.resolve(areaHeight, viewWidth, viewHeight);

            if (sized == Length.UNRESOLVED && tall == Length.UNRESOLVED) {
                return new int[]{ imageWidth, imageHeight };
            }
            if (sized == Length.UNRESOLVED) sized = Math.round(tall * (float) imageWidth / imageHeight);
            if (tall == Length.UNRESOLVED) tall = Math.round(sized * (float) imageHeight / imageWidth);
            return new int[]{ Math.max(LEAST, sized), Math.max(LEAST, tall) };
        }

        if (fit == Fit.AUTO) return new int[]{ imageWidth, imageHeight };

        float across = (float) areaWidth / imageWidth;
        float down = (float) areaHeight / imageHeight;
        float scale = fit == Fit.COVER ? Math.max(across, down) : Math.min(across, down);
        return new int[]{ Math.max(LEAST, Math.round(imageWidth * scale)),
                Math.max(LEAST, Math.round(imageHeight * scale)) };
    }

    /**
     * Tile rectangles over a box, in reading order. Tiles may overhang; the caller clips them. Draws once instead if it
     * would exceed MOST_TILES.
     */
    public List<Tile> tiles(int areaX, int areaY, int areaWidth, int areaHeight,
                            int imageWidth, int imageHeight, int viewWidth, int viewHeight){
        List<Tile> tiles = new ArrayList<>();
        if (areaWidth <= 0 || areaHeight <= 0) return tiles;

        int[] size = size(areaWidth, areaHeight, imageWidth, imageHeight, viewWidth, viewHeight);
        int wide = size[0];
        int tall = size[1];
        if (wide <= 0 || tall <= 0) return tiles;

        int originX = areaX + offset(x, areaWidth, wide, viewWidth, viewHeight);
        int originY = areaY + offset(y, areaHeight, tall, viewWidth, viewHeight);

        boolean across = repeat == Repeat.REPEAT || repeat == Repeat.REPEAT_X;
        boolean down = repeat == Repeat.REPEAT || repeat == Repeat.REPEAT_Y;
        if (across && down && (long) count(areaWidth, wide) * count(areaHeight, tall) > MOST_TILES) {
            across = false;
            down = false;
        } else if (across && count(areaWidth, wide) > MOST_TILES) {
            across = false;
        } else if (down && count(areaHeight, tall) > MOST_TILES) {
            down = false;
        }

        int firstX = across ? originX + Math.floorDiv(areaX - originX, wide) * wide : originX;
        int firstY = down ? originY + Math.floorDiv(areaY - originY, tall) * tall : originY;
        int lastX = areaX + areaWidth;
        int lastY = areaY + areaHeight;

        for (int at = firstY; at < lastY; at += tall) {
            if (at + tall > areaY) {
                for (int along = firstX; along < lastX; along += wide) {
                    if (along + wide > areaX) tiles.add(new Tile(along, at, wide, tall));
                    if (!across) break;
                }
            }
            if (!down) break;
        }
        return tiles;
    }

    /** Tiles needed along one axis. */
    private static int count(int area, int tile){
        return area / Math.max(LEAST, tile) + 2;
    }

    /**
     * Offset of the first tile from the box edge. Percentages align that point of the image with that point of the box
     * (50% centres); other lengths are a plain offset.
     */
    public static int offset(Length length, int area, int image, int viewWidth, int viewHeight){
        if (length == null) return 0;
        if (length.isPercent()) return Math.round((area - image) * length.value() / 100.0f);
        return length.resolve(area, viewWidth, viewHeight, 0);
    }
}
