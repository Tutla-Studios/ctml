package net.tutla.craftytml.client.tums;

/**
 * What a script asked to show. What it did not say is null.
 *
 * @param id the name it is shown under, which its variables go by
 * @param ui the registered ui or file to show, or null for markup
 * @param markup ctml written in the script, or null
 * @param player who sees it: the platform's own player or a name
 * @param offset how far a window is to the right of and above straight ahead, in blocks
 */
public record UIRequest(UIKind kind, String id, String ui, String markup, Object player, Offset offset, Place place,
                        Turn turn, Size size, boolean perPlayer) {
    public record Offset(double right, double up) {}

    /**
     * Where a hologram goes: in front of a player, at coordinates, with a yaw and a world if given, or attached to a
     * player, that many blocks up from just above their name tag.
     */
    public record Place(Object player, double x, double y, double z, Double yaw, String world, Double up) {
        /** Attached to a player. */
        public Place(Object player, double up){
            this(player, 0, 0, 0, null, null, up);
        }

        public boolean isAttached(){
            return up != null;
        }
    }

    /** How big a window or hologram is: the gui pixels it is laid out in, and how many times as large they are drawn. */
    public record Size(int width, int height, double scale) {
        public static final Size DEFAULT = new Size(320, 180, 1);
        private static final double BLOCKS_PER_PIXEL = 0.01;

        public Size {
            if (width <= 0 || height <= 0) throw new IllegalArgumentException("A size has to be more than 0");
            if (scale <= 0) throw new IllegalArgumentException("A scale has to be more than 0");
        }

        public double blocksPerPixel(){
            return BLOCKS_PER_PIXEL * scale;
        }
    }

    /** How a hologram is turned: fixed, vertical or camera, then pitch and roll in degrees. */
    public record Turn(String facing, Double pitch, Double roll) {}
}
