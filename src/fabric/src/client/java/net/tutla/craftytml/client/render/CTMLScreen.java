package net.tutla.craftytml.client.render;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.tutla.craftytml.client.ctml.element.input.FormControl;
import net.tutla.craftytml.client.ctml.element.input.Input;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.dom.DOMTreeNode;

import java.util.List;

/**
 * A tree as an interactive screen: callbacks fire, boxes drag, scrollbars grab, and hover:, focus: and active: work.
 *
 * <p>Relays out only when the dom revision or screen size changes.
 *
 * <p>For a non-interactive overlay, use {@link CTMLHud}.
 */
public class CTMLScreen extends Screen {
    private static final int LEFT_BUTTON = CTMLEvents.MouseButton.LEFT;

    private final DOMTreeElement domTreeHeadElement;
    private final DOMContext domCtx;
    private final Screen parent;

    /** Last frame's boxes, drawn and hit-tested. */
    private CTMLLayout.Box layout;

    /** Revision and size of that layout, to skip unchanged frames. */
    private long revision = -1;
    private int laidOutWidth = -1;
    private int laidOutHeight = -1;

    private CTMLDrag.Grip grip;

    /** A held scrollbar thumb; takes presses before draggables. */
    private CTMLScroll.Grip bar;

    /** A held range slider. */
    private DOMTreeElement slider;

    /** A held point in an open picker. */
    private CTMLControls.Hold held;

    /** A text field being drag-selected. */
    private DOMTreeElement selecting;

    /** The focused element: last pressed or tabbed to. Gets the focus ring and scroll keys. */
    private DOMTreeElement focus;

    /**
     * Whether text input is enabled. SDL only sends typed characters after it is requested, so focused fields request
     * it and release it after.
     */
    private boolean typing;

    /** Set when focus moves, to scroll the new focus into view once. */
    private boolean reveal;

    /** Last hovered element with a callback, so HOVER fires once on entry. */
    private DOMTreeElement hovered;

    /** Hover, focus and active state for the style variants. */
    private final CTMLStates states = new CTMLStates();

    /** Detects a missed release while something is held. */
    private final CTMLDrag.Watch watch = new CTMLDrag.Watch();

    /** Last frame time, for time-based smooth scrolling. */
    private long drawnAt;

    public CTMLScreen(String name, DOMTreeElement domTreeHeadElement, Screen parent, DOMContext domCtx){
        super(Component.literal(name));
        this.domTreeHeadElement = domTreeHeadElement;
        this.parent = parent;
        this.domCtx = domCtx;
    }

    /** Hands the keyboard to an element before the screen opens. */
    void focusOn(DOMTreeElement element){
        focus = element;
    }

    public DOMTreeElement getDomTreeHeadElement(){
        return domTreeHeadElement;
    }

    public Screen getParent(){
        return parent;
    }

    /** Relays out only when the dom revision or screen size changes; otherwise redraws the cached boxes. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();

        // anything part way through a smooth scroll moves on by however long the last frame took,
        // which marks the tree as changed and so brings it back through the layout below
        long now = System.nanoTime();
        float elapsed = drawnAt == 0 ? 0 : Math.min(0.25f, (now - drawnAt) / 1_000_000_000.0f);
        drawnAt = now;
        CTMLScroll.animate(layout, elapsed);

        // the chain of boxes under the cursor, which both the hover callback and the hover: variant
        // are worked out from. It is tested against the boxes of the frame before, which is the only
        // layout there is at this point; anything a state moves bumps the revision, so the layout
        // below is worked out again with the new styles and this frame draws where things end up
        List<CTMLLayout.Box> under = CTMLFocus.path(layout, mouseX, mouseY);
        states.cursor(under);
        states.keyboard(focus);
        wantText(focus != null && focus.getElement() instanceof FormControl field
                && ((field.isTextField() && field.isEditable())
                    || (field instanceof Input color && color.kind() == Input.Kind.COLOR && color.isOpen())));

        CTMLLayout.Box was = layout;
        long current = DOMTreeNode.revision();
        if (layout == null || current != revision || width != laidOutWidth || height != laidOutHeight) {
            layout = CTMLRenderer.layout(domTreeHeadElement, width, height);

            // what a script asked to be brought into view, whatever tab has just walked to, and holding
            // still whatever a resize above it would otherwise have pushed out from under the user's
            // eye. All of them move a scroll offset, so the tree is laid out once more and this frame
            // draws where things end up rather than the frame after it
            boolean moved = CTMLScroll.intoViewPending(layout) | CTMLScroll.anchor(layout);
            if (reveal) {
                reveal = false;
                moved |= focus != null && CTMLScroll.intoView(layout, focus);
            }
            // a text field that has just had its caret moved scrolls to keep it in sight
            if (focus != null && focus.getElement() instanceof FormControl field && field.takeReveal()) {
                moved |= CTMLControls.reveal(layout, focus, font);
            }
            if (moved) layout = CTMLRenderer.layout(domTreeHeadElement, width, height);

            laidOutWidth = width;
            laidOutHeight = height;
            // laying out clamps the scroll and drag offsets it finds, which bumps the revision itself
            revision = DOMTreeNode.revision();
        }

        // the boxes have moved, so where the cursor is may have as well. Worked out once more against
        // where things ended up, so what hears about a hover is what is under the cursor now
        if (layout != was) {
            under = CTMLFocus.path(layout, mouseX, mouseY);
            states.cursor(under);
        }

        // a press ends on a release, and one that never arrives would leave the box following the
        // cursor for good, so a cursor drawn away from where the drag last saw it lets go instead
        if (holding() && watch.lost(mouseX, mouseY)) release();

        // the cursor moving onto something that wants to hear about it, which is told once on the way in
        DOMTreeElement over = CTMLEvents.at(under, domCtx);
        if (over != hovered) {
            hovered = over;
            CTMLEvents.hover(domCtx, over);
        }

        CTMLRenderer.paint(layout, graphics, focus);
        CTMLControls.paintPopup(layout, graphics, font, mouseX, mouseY); // over everything, the way a list opens
    }

    /** Grabs the draggable box under the press, consuming the click if found. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        release(); // a press means whatever was held before is long since let go, heard of or not

        // an open list or picker is what a press is meant for first, and the focus stays where it was
        if (event.button() == LEFT_BUTTON && CTMLControls.listOpen(layout)
                && (held = CTMLControls.hold(layout, domCtx, width, height, event.x(), event.y())) != null) {
            watch.saw(event.x(), event.y());
        }
        if (event.button() == LEFT_BUTTON && CTMLControls.listOpen(layout)
                && CTMLControls.press(layout, domCtx, font, width, height, event.x(), event.y(), false)) {
            return true;
        }

        if (event.button() == LEFT_BUTTON) {
            // everything the press landed in is active while it is held, the way css has it
            states.press(CTMLFocus.path(layout, event.x(), event.y()));

            // a press hands the keyboard to whatever it landed on, or to the nearest box above it that
            // can take it. Nothing focusable under the cursor leaves the focus where it was
            DOMTreeElement pressed = CTMLFocus.at(layout, event.x(), event.y());
            if (pressed != null) focus = pressed;

            bar = CTMLScroll.grab(layout, event.x(), event.y()); // the bars are drawn over everything in their box
            if (bar != null) {
                focus = bar.element();
                watch.saw(event.x(), event.y());
                return true;
            }
        }

        // the things a user fills in take the press themselves, so one change is told of once
        if (event.button() == LEFT_BUTTON) {
            slider = CTMLControls.slider(layout, event.x(), event.y());
            selecting = CTMLControls.field(layout, event.x(), event.y());
            if (CTMLControls.press(layout, domCtx, font, width, height, event.x(), event.y(), event.hasShiftDown())) {
                if (slider != null || selecting != null) watch.saw(event.x(), event.y());
                return true;
            }
            slider = null;
            selecting = null;
        }

        // whatever under the cursor names a callback hears about the press, which is what a button is for
        if (CTMLEvents.click(layout, domCtx, event.button(), event.x(), event.y())) return true;

        if (event.button() == LEFT_BUTTON) {
            grip = CTMLDrag.grab(layout, event.x(), event.y());
            if (grip != null) {
                watch.saw(event.x(), event.y());
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Places the element at the cursor rather than applying deltas, so late or clamped moves don't make it lag. */
    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (holding() && event.button() != LEFT_BUTTON) {
            release(); // another button is doing the dragging now, so the left one is no longer down
            return super.mouseDragged(event, deltaX, deltaY);
        }

        watch.saw(event.x(), event.y());
        if (bar != null) {
            bar.follow(event.x(), event.y());
            return true;
        }
        if (slider != null) {
            CTMLControls.slide(layout, domCtx, slider, event.x());
            return true;
        }
        if (held != null) {
            held.follow(event.x(), event.y());
            return true;
        }
        if (selecting != null) {
            CTMLControls.extend(layout, font, selecting, event.x(), event.y());
            return true;
        }
        if (grip == null) return super.mouseDragged(event, deltaX, deltaY);
        grip.follow(event.x(), event.y());
        CTMLEvents.drag(domCtx, grip.element());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (holding() && event.button() == LEFT_BUTTON) {
            release();
            return true;
        }
        return super.mouseReleased(event);
    }

    /** Whether a box or scrollbar is held. */
    private boolean holding() {
        return grip != null || bar != null || slider != null || selecting != null || held != null;
    }

    /** Releases anything held. Safe when nothing is. */
    private void release() {
        grip = null;
        bar = null;
        slider = null;
        selecting = null;
        held = null;
        states.release(); // nothing is active once the button is up, held box or not
    }

    /** Scrolls the innermost scrollable box under the cursor, then outward. Doesn't change focus. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (CTMLScroll.wheel(layout, mouseX, mouseY, scrollX, scrollY)) return true;
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /**
     * Tab and shift+tab cycle focus and scroll it into view.
     *
     * <p>Arrows, page up/down, home and end scroll the focused element, then outward; with no focus, the outermost
     * scroll container.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isCycleFocus()) { // tab, which is what minecraft calls walking the focus on
            DOMTreeElement next = CTMLFocus.next(layout, focus, event.hasShiftDown());
            if (next == null) return super.keyPressed(event);
            CTMLControls.closeAll(layout); // a list or picker belongs to the control that opened it
            focus = next;
            reveal = true;
            return true;
        }

        // a control that has the keyboard hears its own keys first: the ones that edit, step or open it
        if (CTMLControls.key(domCtx, focus, event)) return true;

        // enter and space operate whatever has the focus, the way they press a button in a browser
        if (event.isSelection() && CTMLEvents.input(domCtx, focus, event.input())) return true;

        CTMLScroll.Nudge nudge = nudgeFor(event);
        if (nudge != null && CTMLScroll.key(layout, focus, nudge)) return true;
        return super.keyPressed(event);
    }

    /** Enables or disables text input, only on change. */
    private void wantText(boolean wanted) {
        if (wanted == typing || minecraft == null) return;
        typing = wanted;
        minecraft.textInputManager().onTextInputFocusChange(this, wanted);
    }

    /** Types into the focused field. */
    @Override
    public boolean charTyped(CharacterEvent event) {
        if (CTMLControls.type(domCtx, focus, event.codepoint())) return true;
        return super.charTyped(event);
    }

    private static CTMLScroll.Nudge nudgeFor(KeyEvent event) {
        if (event.isUp()) return CTMLScroll.Nudge.LINE_UP;
        if (event.isDown()) return CTMLScroll.Nudge.LINE_DOWN;
        if (event.isLeft()) return CTMLScroll.Nudge.LINE_LEFT;
        if (event.isRight()) return CTMLScroll.Nudge.LINE_RIGHT;
        return switch (event.input()) {
            case InputConstants.KEY_PAGEUP -> CTMLScroll.Nudge.PAGE_UP;
            case InputConstants.KEY_PAGEDOWN -> CTMLScroll.Nudge.PAGE_DOWN;
            case InputConstants.KEY_HOME -> CTMLScroll.Nudge.TO_START;
            case InputConstants.KEY_END -> CTMLScroll.Nudge.TO_END;
            default -> null;
        };
    }

    @Override
    protected void init() {
        super.init();
        release(); // a resize rebuilds the screen, and nothing held across it can be trusted
        CTMLControls.closeAll(layout);
        reveal = layout == null && focus != null; // opened with something to type in already
        // the first control that asked for the keyboard gets it, once: a resize leaves it where the user put it
        if (focus == null) {
            for (DOMTreeElement each : domTreeHeadElement.findByProperty("autofocus", true)) {
                if (each.getElement() instanceof FormControl control && !control.isDisabled()) {
                    focus = each;
                    reveal = true;
                    break;
                }
            }
        }
        hovered = null;
        states.clear();
    }

    /** Saves nothing on close. Hosts can use rememberState/restoreState if they want positions kept. */
    @Override
    public void removed() {
        release(); // the screen is going away mid drag, so the release will never arrive
        wantText(false); // nothing is typing once the screen is gone, whoever is shown next
        CTMLControls.closeAll(layout);
        states.clear(); // and nothing left on the tree should look hovered or focused the next time it is shown
        super.removed();
    }

    @Override
    public void onClose() {
        this.minecraft.setScreenAndShow(parent);
    }
}
