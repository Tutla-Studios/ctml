package net.tutla.craftytml.client.tums;

/** The ways a script can show a ui. Windows are a server's, screens and huds a client's, holograms both. */
public enum UIKind {
    WINDOW, SCREEN, HUD, HOLOGRAM;

    /** The kind written as this word, or null. */
    static UIKind of(String word){
        for (UIKind kind : values()) if (kind.word().equals(word)) return kind;
        return null;
    }

    /** How a script writes it. */
    public String word(){
        return name().toLowerCase();
    }
}
