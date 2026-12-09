package net.tutla.craftytml.client.ctml.style;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * A tailwind variant prefix (hover:, md:, ...). They stack, and all must hold for the class to apply.
 *
 * <p>Element variants are answered by {@link State}; screen variants read {@link Media}.
 *
 * <p>Not supported: group-/peer-, print, motion-reduce, contrast-more, and arbitrary selectors. Those are reported as
 * unknown classes.
 */
public enum Variant {
    /** Cursor over the element or a descendant. */
    HOVER("hover"),
    /** Element has keyboard focus. */
    FOCUS("focus"),
    /** Same as focus; ctml focus is always visible. */
    FOCUS_VISIBLE("focus-visible"),
    /** Element or a descendant has focus. */
    FOCUS_WITHIN("focus-within"),
    /** Mouse held on the element or a descendant. */
    ACTIVE("active"),

    /** Element is drawn dark (nearest colour scheme, else the host's). */
    DARK("dark"),

    // the breakpoints, in gui pixels: see Media for why they are not css's numbers
    SM("sm", 320, true),
    MD("md", 480, true),
    LG("lg", 640, true),
    XL("xl", 854, true),
    XXL("2xl", 1024, true),
    MAX_SM("max-sm", 320, false),
    MAX_MD("max-md", 480, false),
    MAX_LG("max-lg", 640, false),
    MAX_XL("max-xl", 854, false),
    MAX_XXL("max-2xl", 1024, false),

    // where the element comes among the elements beside it, which is css's :first-child and friends
    /** First sibling. */
    FIRST("first"),
    /** Last sibling. */
    LAST("last"),
    /** Only child. */
    ONLY("only"),
    /** Odd position, counting from one. */
    ODD("odd"),
    /** Even position, counting from one. */
    EVEN("even");

    /** What element variants query. */
    public interface State {
        boolean isHovered();
        boolean isFocused();
        /** Whether a descendant (not the element itself) has focus. */
        boolean isFocusWithin();
        boolean isActive();
        /** Whether the element is drawn dark. */
        boolean isDark();

        /** Zero-based index among siblings, or negative with no parent. */
        int siblingIndex();

        /** Number of siblings including this one, or 0 with no parent. */
        int siblingCount();
    }

    private static final Map<String, Variant> BY_NAME = new HashMap<>();

    static {
        for (Variant variant : values()) BY_NAME.put(variant.name, variant);
    }

    public final String name;
    private final int breakpoint; // the gui width it is about, or zero where it is not about a width
    private final boolean atLeast; // and whether it wants to be over that width or under it

    Variant(String name){
        this(name, 0, true);
    }

    Variant(String name, int breakpoint, boolean atLeast){
        this.name = name;
        this.breakpoint = breakpoint;
        this.atLeast = atLeast;
    }

    /** The variant with this name, or null. */
    public static Variant named(String name){
        return BY_NAME.get(name);
    }

    /** Whether this variant holds for the state. */
    public boolean holds(State state){
        if (breakpoint > 0) return atLeast ? Media.width() >= breakpoint : Media.width() < breakpoint;

        return switch (this) {
            case HOVER -> state.isHovered();
            case FOCUS, FOCUS_VISIBLE -> state.isFocused();
            case FOCUS_WITHIN -> state.isFocused() || state.isFocusWithin();
            case ACTIVE -> state.isActive();
            case DARK -> state.isDark();
            // css counts the children from one, so the first child is the odd one
            case FIRST -> state.siblingIndex() == 0;
            case LAST -> state.siblingIndex() >= 0 && state.siblingIndex() == state.siblingCount() - 1;
            case ONLY -> state.siblingIndex() >= 0 && state.siblingCount() == 1;
            case ODD -> state.siblingIndex() >= 0 && state.siblingIndex() % 2 == 0;
            case EVEN -> state.siblingIndex() >= 0 && state.siblingIndex() % 2 == 1;
            default -> false;
        };
    }

    /** A variant set as a bitmask, so holding variants are tested against each layer with one AND. */
    public static long mask(Set<Variant> variants){
        long mask = 0;
        for (Variant variant : variants) mask |= 1L << variant.ordinal();
        return mask;
    }

    @Override
    public String toString(){ return name; }
}
