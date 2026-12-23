package net.tutla.craftytml.client.render;

import java.util.UUID;

/**
 * The player a hologram is attached to, on a client and on a server alike. It hangs above their name tag and goes
 * wherever they go, until it is moved, removed, or they leave.
 *
 * <p>Hand one to a {@code HologramRenderer} or to {@code CTMLHolograms} where a place would go. The hologram is hidden
 * while the player is dead, invisible or a spectator. It never takes clicks from the player wearing it, and lets clicks
 * through to what is behind it if there is nothing in it to click.
 *
 * @param player who it is attached to
 * @param up how many blocks higher than just above the name tag it hangs, or lower if below 0
 */
public record Attachment(UUID player, double up) {
    /** Room for the name tag, from the top of the head to the bottom of the hologram. */
    private static final double NAME_TAG = 0.65;

    public Attachment {
        if (player == null) throw new IllegalArgumentException("a hologram is attached to a player");
        if (!Double.isFinite(up)) throw new IllegalArgumentException("up has to be a number of blocks");
    }

    /** Just above the player's name tag. */
    public Attachment(UUID player){
        this(player, 0);
    }

    /** From the player's feet up to the middle of the hologram, given how tall both are in blocks. */
    public double middle(double playerHeight, double hologramHeight){
        return playerHeight + NAME_TAG + hologramHeight / 2 + up;
    }
}
