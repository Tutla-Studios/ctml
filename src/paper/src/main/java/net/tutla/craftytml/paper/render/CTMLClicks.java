package net.tutla.craftytml.paper.render;

import net.tutla.craftytml.client.ctml.element.input.FormControl;
import net.tutla.craftytml.client.ctml.element.input.Input;
import net.tutla.craftytml.client.dom.CTMLCallback;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.CTMLDrag;
import net.tutla.craftytml.client.render.CTMLEvents;
import net.tutla.craftytml.client.render.CTMLFocus;
import net.tutla.craftytml.client.render.CTMLLayout;
import net.tutla.craftytml.client.render.CTMLScroll;
import net.tutla.craftytml.client.render.CTMLStates;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.logging.Level;

/**
 * Handles a click on a laid-out tree, for windows and holograms: a control under it takes it first, otherwise the
 * callback under it fires.
 *
 * <p>Checkboxes, radios and sliders change immediately. Text fields, textareas, selects, numbers, dates and colours
 * open a dialog form on Paper; Spigot and Bukkit have no dialogs.
 */
public final class CTMLClicks {
    /** Slider thumb width, for track click math. */
    private static final int THUMB = 4;

    /** Whether Paper dialogs exist. Checked without loading PaperForms. */
    private static final boolean DIALOGS = present("io.papermc.paper.dialog.Dialog");

    /** Whose click, hover or form is being answered, while its callback runs. */
    private static Player acting;

    private CTMLClicks(){}

    /** The player the callback running now is for, or null outside of one. A shared hologram has many it could be. */
    public static Player player(){
        return acting;
    }

    private static boolean present(String name){
        try {
            Class.forName(name, false, CTMLClicks.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * A press of a {@link CTMLEvents.MouseButton} at a layout point, in screen order: a left press focuses the box
     * under it and grabs a scrollbar if hit; then a control, then the callback; otherwise grabs a draggable. Returns
     * what was grabbed (bar or box) for the caller to hold until the next click, or null.
     */
    static CTMLHold press(Plugin plugin, Player player, CTMLLayout.Box layout, DOMContext ctx, CTMLStates states,
                          int button, double x, double y){
        if (layout == null) return null;
        boolean left = button == CTMLEvents.MouseButton.LEFT;
        if (left) {
            DOMTreeElement focus = CTMLFocus.at(layout, x, y);
            if (focus != null) states.keyboard(focus);

            CTMLHold bar = CTMLHold.of(CTMLScroll.grab(layout, x, y));
            if (bar != null) {
                pickedUp(player);
                return bar;
            }
            CTMLLayout.Box control = control(CTMLFocus.path(layout, x, y));
            if (control != null) {
                operate(plugin, player, ctx, control, x);
                return null;
            }
        }

        boolean[] taken = { false };
        fire(plugin, player, () -> taken[0] = CTMLEvents.click(layout, ctx, button, x, y));
        if (taken[0]) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, SoundCategory.MASTER, 0.5f, 1.2f);
            return null;
        }
        if (!left) return null;
        CTMLHold box = CTMLHold.of(CTMLDrag.grab(layout, x, y));
        if (box != null) pickedUp(player);
        return box;
    }

    /** Plays the pick-up sound (and a lower one on drop). */
    static void pickedUp(Player player){
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, SoundCategory.MASTER, 0.5f, 1.0f);
    }

    static void putDown(Player player){
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, SoundCategory.MASTER, 0.5f, 0.8f);
    }

    /** Whether a control is filled in by a form (not a button or hidden). */
    static boolean isControl(FormControl control){
        if (!(control instanceof Input input)) return true;
        return switch (input.kind()) {
            case BUTTON, SUBMIT, RESET, HIDDEN -> false;
            default -> true;
        };
    }

    /** The innermost form-filled control in the chain, or null. */
    private static CTMLLayout.Box control(List<CTMLLayout.Box> chain){
        for (int i = chain.size() - 1; i >= 0; i--) {
            if (chain.get(i).element().getElement() instanceof FormControl control && isControl(control)) {
                return chain.get(i);
            }
        }
        return null;
    }

    /** Clicks a control: direct for those that can, a form for the rest. */
    private static void operate(Plugin plugin, Player player, DOMContext ctx, CTMLLayout.Box box, double x){
        FormControl control = (FormControl) box.element().getElement();
        if (!control.isEditable()) return;
        DOMTreeElement element = box.element();

        if (control instanceof Input input) {
            boolean changed;
            switch (input.kind()) {
                case CHECKBOX -> changed = input.setChecked(!input.isChecked());
                case RADIO -> changed = tick(ctx, element, input);
                case RANGE -> changed = input.slideTo((float) ((x - box.x() - THUMB / 2.0) / Math.max(1, box.width() - THUMB)));
                default -> {
                    form(plugin, player, ctx);
                    return;
                }
            }
            if (changed) {
                fire(plugin, player, () -> ctx.fire(CTMLCallback.CallbackType.INPUT, element, CTMLCallback.NO_KEY));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, SoundCategory.MASTER, 0.5f, 1.2f);
            }
            return;
        }
        form(plugin, player, ctx);
    }

    private static void form(Plugin plugin, Player player, DOMContext ctx){
        if (!DIALOGS) {
            player.sendMessage("Typing into a form needs a Paper server.");
            return;
        }
        PaperForms.open(plugin, player, ctx);
    }

    /**
     * Checks a radio and unchecks others with the same name in the tree. Returns whether anything changed; an already
     * checked radio stays checked.
     */
    static boolean tick(DOMContext ctx, DOMTreeElement element, Input radio){
        if (!radio.setChecked(true)) return false;
        String group = element.getString("name");
        if (group == null || group.isEmpty() || ctx == null || ctx.getHeadNode() == null) return true;
        ctx.getHeadNode().walk(node -> {
            if (node != element && node instanceof DOMTreeElement other
                    && other.getElement() instanceof Input input && input.kind() == Input.Kind.RADIO
                    && group.equals(other.getString("name"))) {
                input.setChecked(false);
            }
        });
        return true;
    }

    /** Runs a callback for a player, logging anything it throws. */
    static void fire(Plugin plugin, Player player, Runnable callback){
        Player before = acting;
        acting = player;
        try {
            callback.run();
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "a ctml callback threw", e);
        } finally {
            acting = before;
        }
    }
}
