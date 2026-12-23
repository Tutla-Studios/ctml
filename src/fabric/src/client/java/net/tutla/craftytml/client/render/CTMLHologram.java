package net.tutla.craftytml.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tutla.craftytml.client.ctml.element.input.FormControl;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.dom.DOMTreeNode;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Draws the same tree a {@link CTMLScreen} would, but standing in the world. Only this client sees it: the server and
 * other players know nothing of it.
 *
 * <p>Everything a screen draws is drawn, rounded corners, shadows and images included. The crosshair is the mouse: the
 * attack key presses, drags for as long as it is held and lets go, the use key is a right click, and scrolling scrolls
 * the box under the crosshair. Pressing a text field opens the tree as a {@link CTMLScreen} to type in, since the
 * keyboard is walking the player around.
 *
 * <p>Made and kept by {@link CTMLHolograms}.
 */
public final class CTMLHologram {
    /**
     * FIXED keeps its placed orientation. CAMERA faces the camera fully; VERTICAL turns only around the vertical axis.
     */
    public enum Facing { FIXED, VERTICAL, CAMERA }

    /** Where it is: a level, its centre, and the yaw and pitch its front looks along when fixed, in degrees. */
    public record Place(ResourceKey<Level> level, Vec3 center, float yaw, float pitch) {}

    /** Facing, clockwise roll in degrees, layout size in gui pixels, and blocks per pixel. */
    public record Settings(Facing facing, double roll, int width, int height, double blocksPerPixel) {
        /** Fixed, no roll, 320x180, 3.2x1.8 blocks. */
        public static final Settings DEFAULT = new Settings(Facing.FIXED, 0, 320, 180, 0.01);

        public Settings {
            if (facing == null) facing = Facing.FIXED;
            if (width <= 0 || height <= 0) throw new IllegalArgumentException("a hologram needs a size");
            if (blocksPerPixel <= 0) throw new IllegalArgumentException("a pixel needs a size");
        }

        public Settings withFacing(Facing to){ return new Settings(to, roll, width, height, blocksPerPixel); }
        public Settings withRoll(double to){ return new Settings(facing, to, width, height, blocksPerPixel); }
        public Settings withSize(int width, int height, double blocksPerPixel){
            return new Settings(facing, roll, width, height, blocksPerPixel);
        }
    }

    /** Distance in blocks past which it is not drawn. */
    private static final double VIEW_RANGE = 64;

    /** Space between layers for each block away: small enough not to be seen, big enough for the depth buffer. */
    private static final double LAYER_STEP = 1e-5;

    /** A point of the plane the crosshair is on, in layout pixels, and how many blocks away it is. */
    record Point(double x, double y, double distance) {}

    /** Which way the plane is turned: right and up as someone reading it sees them, and the normal out of its front. */
    private record Basis(Vec3 right, Vec3 up, Vec3 normal) {}

    private final String id;
    private final DOMTreeElement tree;
    private final DOMContext ctx;
    private Place place;
    /** The player it follows, or null if it stands where it was put. */
    private Attachment attachment;
    private Settings settings;

    /** Last frame's boxes, drawn and hit-tested, and the revision they were laid out at. */
    private CTMLLayout.Box layout;
    private long revision = -1;
    /** Whether the last layout had anything to click. */
    private boolean interactive;

    private final CTMLStates states = new CTMLStates();

    /** The crosshair as of the last frame, or null while it is elsewhere. */
    private Point crosshair;
    private DOMTreeElement hovered;
    private DOMTreeElement focus;

    // what the attack key is holding on to, at most one of them
    private CTMLDrag.Grip grip;
    private CTMLScroll.Grip bar;
    private DOMTreeElement slider;
    private CTMLControls.Hold held;

    CTMLHologram(String id, Place place, DOMTreeElement tree, DOMContext ctx, Settings settings){
        this.id = id;
        this.place = place;
        this.tree = tree;
        this.ctx = ctx;
        this.settings = settings;
    }

    /** Its id. */
    public String id(){ return id; }

    /** The tree it shows. */
    public DOMTreeElement tree(){ return tree; }

    /** Its context; variables and callbacks can change while it stands. */
    public DOMContext context(){ return ctx; }

    /** Where it is. For one attached to a player, where it was last drawn. */
    public Place place(){ return place; }

    /** The player it is attached to, or null. */
    public Attachment attachment(){ return attachment; }

    /** Its settings. */
    public Settings settings(){ return settings; }

    void place(Place to){
        place = to;
        attachment = null;
    }

    void place(Place to, double roll){
        place(to);
        settings = settings.withRoll(roll);
    }

    void attach(Attachment to){
        attachment = to;
    }

    // ---- where it is ----

    /**
     * Brings it to where its player is drawn this frame. False if it is not to be seen now: they are not near, or not
     * to be seen themselves.
     */
    boolean follow(Minecraft client, float partialTick){
        if (attachment == null) return true;
        Player player = client.level.getPlayerByUUID(attachment.player());
        if (player == null || !player.isAlive() || player.isSpectator() || player.isInvisibleTo(client.player)) return false;
        if (player == client.player && client.options.getCameraType().isFirstPerson()) return false;
        double up = attachment.middle(player.getBbHeight(), settings.height() * settings.blocksPerPixel());
        place = new Place(client.level.dimension(), player.getPosition(partialTick).add(0, up, 0), place.yaw(), place.pitch());
        return true;
    }

    /** Whether the crosshair can be on it. One on a player lets it through unless there is something to click. */
    boolean takesClicks(Minecraft client){
        return attachment == null || interactive && !attachment.player().equals(client.player.getUUID());
    }

    private Basis basis(CameraRenderState camera){
        // the way someone reading it straight on looks
        double yaw = Math.toRadians(settings.facing() == Facing.FIXED ? place.yaw() + 180 : camera.yRot);
        double pitch = Math.toRadians(switch (settings.facing()) {
            case FIXED -> -place.pitch();
            case VERTICAL -> 0;
            case CAMERA -> camera.xRot;
        });
        Vec3 look = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(look);

        double roll = Math.toRadians(settings.roll());
        return new Basis(right.scale(Math.cos(roll)).subtract(up.scale(Math.sin(roll))),
                up.scale(Math.cos(roll)).add(right.scale(Math.sin(roll))), look.scale(-1));
    }

    /** Where a look meets the plane, on the hologram or past its edges, or null if it misses or comes from behind. */
    Point lookedAt(CameraRenderState camera, Vec3 eye, Vec3 look){
        Basis basis = basis(camera);
        double towards = look.dot(basis.normal());
        if (towards > -1e-4) return null;
        double distance = place.center().subtract(eye).dot(basis.normal()) / towards;
        if (distance <= 0) return null;
        Vec3 off = eye.add(look.scale(distance)).subtract(place.center());
        return new Point(off.dot(basis.right()) / settings.blocksPerPixel() + settings.width() / 2.0,
                settings.height() / 2.0 - off.dot(basis.up()) / settings.blocksPerPixel(), distance);
    }

    /** Whether a point of the plane is on the hologram. */
    boolean covers(Point point){
        return point.x() >= 0 && point.y() >= 0 && point.x() < settings.width() && point.y() < settings.height();
    }

    // ---- each frame ----

    /** Moves on by the seconds since the last frame, with the crosshair at a point, or elsewhere if null. */
    void update(float elapsed, Point at){
        if (isTypedInto()) return; // the screen has the tree for now
        crosshair = at;
        CTMLScroll.animate(layout, elapsed);
        if (at != null) follow(at);

        List<CTMLLayout.Box> under = under();
        states.cursor(under);
        states.keyboard(focus);

        if (layout == null || DOMTreeNode.revision() != revision) {
            layout = CTMLRenderer.layout(tree, settings.width(), settings.height());
            // both move a scroll offset, so the tree is laid out once more to draw where things end up
            if (CTMLScroll.intoViewPending(layout) | CTMLScroll.anchor(layout)) {
                layout = CTMLRenderer.layout(tree, settings.width(), settings.height());
            }
            revision = DOMTreeNode.revision();
            interactive = CTMLEvents.isInteractive(tree);
            under = under(); // the boxes may have moved under the crosshair
            states.cursor(under);
        }

        DOMTreeElement over = CTMLEvents.at(under, ctx);
        if (over != hovered) {
            hovered = over;
            CTMLEvents.hover(ctx, over);
        }
    }

    private List<CTMLLayout.Box> under(){
        return crosshair == null || layout == null || !covers(crosshair)
                ? List.of() : CTMLFocus.path(layout, crosshair.x(), crosshair.y());
    }

    /** Whether it could be seen by the camera: near enough, on screen and not from behind. */
    boolean isVisible(CameraRenderState camera){
        Vec3 center = place.center();
        if (layout == null || distance(camera) > VIEW_RANGE) return false;
        if (basis(camera).normal().dot(camera.pos.subtract(center)) <= 0) return false;
        double reach = Math.hypot(settings.width(), settings.height()) * settings.blocksPerPixel();
        return camera.cullFrustum.isVisible(AABB.ofSize(center, reach, reach, reach));
    }

    double distance(CameraRenderState camera){
        return camera.pos.distanceTo(place.center());
    }

    /** Draws it, taking submit orders from the given one up. Returns the next free one. */
    int draw(SubmitNodeCollector collector, PoseStack poseStack, CameraRenderState camera, int order){
        boolean on = crosshair != null && covers(crosshair);
        int x = on ? (int) crosshair.x() : -1, y = on ? (int) crosshair.y() : -1;
        HologramGraphics graphics = new HologramGraphics(settings.width(), settings.height(), x, y);
        CTMLRenderer.paint(layout, graphics, focus);
        CTMLControls.paintPopup(layout, graphics, Minecraft.getInstance().font, x, y);
        return graphics.submit(collector, poseStack, plane(camera), order);
    }

    /** Layout pixels, and layers towards the reader along z, to blocks from the camera. */
    private Matrix4f plane(CameraRenderState camera){
        Basis basis = basis(camera);
        double pixel = settings.blocksPerPixel();
        Vec3 right = basis.right().scale(pixel);
        Vec3 down = basis.up().scale(-pixel);
        Vec3 out = basis.normal().scale(LAYER_STEP * Math.max(3, distance(camera)));
        Vec3 corner = place.center().subtract(camera.pos)
                .subtract(right.scale(settings.width() / 2.0)).subtract(down.scale(settings.height() / 2.0));
        return new Matrix4f(
                (float) right.x, (float) right.y, (float) right.z, 0,
                (float) down.x, (float) down.y, (float) down.z, 0,
                (float) out.x, (float) out.y, (float) out.z, 0,
                (float) corner.x, (float) corner.y, (float) corner.z, 1);
    }

    // ---- the player's hands ----

    /** Presses a {@link CTMLEvents.MouseButton} where the crosshair is, in the order a {@link CTMLScreen} does. */
    void press(int button){
        release();
        if (layout == null || crosshair == null || !covers(crosshair)) return;
        double x = crosshair.x(), y = crosshair.y();
        boolean left = button == CTMLEvents.MouseButton.LEFT;

        if (left) {
            if (CTMLControls.listOpen(layout)) {
                held = CTMLControls.hold(layout, ctx, settings.width(), settings.height(), x, y);
                if (pressControl(x, y)) return;
            }
            states.press(CTMLFocus.path(layout, x, y));
            DOMTreeElement pressed = CTMLFocus.at(layout, x, y);
            if (pressed != null) focus = pressed;

            bar = CTMLScroll.grab(layout, x, y);
            if (bar != null) return;

            DOMTreeElement field = CTMLControls.field(layout, x, y);
            slider = CTMLControls.slider(layout, x, y);
            if (pressControl(x, y)) {
                if (field != null && ((FormControl) field.getElement()).isEditable()) type(field);
                return;
            }
            slider = null;
        }
        if (CTMLEvents.click(layout, ctx, button, x, y)) return;
        if (left) grip = CTMLDrag.grab(layout, x, y);
    }

    private boolean pressControl(double x, double y){
        return CTMLControls.press(layout, ctx, Minecraft.getInstance().font, settings.width(), settings.height(),
                x, y, false);
    }

    /** Brings whatever is held to the crosshair. */
    private void follow(Point at){
        if (bar != null) bar.follow(at.x(), at.y());
        else if (slider != null) CTMLControls.slide(layout, ctx, slider, at.x());
        else if (held != null) held.follow(at.x(), at.y());
        else if (grip != null) {
            grip.follow(at.x(), at.y());
            CTMLEvents.drag(ctx, grip.element());
        }
    }

    /** Lets go of anything held. Safe when nothing is. */
    void release(){
        grip = null;
        bar = null;
        slider = null;
        held = null;
        states.release();
    }

    /** Scrolls the box under the crosshair. Returns whether anything scrolled. */
    boolean scroll(double x, double y){
        return layout != null && crosshair != null && covers(crosshair)
                && CTMLScroll.wheel(layout, crosshair.x(), crosshair.y(), x, y);
    }

    /** Opens the tree as a screen with a field ready to type in. Closing it goes back to the game. */
    private void type(DOMTreeElement field){
        forget();
        CTMLScreen screen = new CTMLScreen(id, tree, null, ctx);
        screen.focusOn(field);
        Minecraft.getInstance().setScreenAndShow(screen);
    }

    private boolean isTypedInto(){
        return Minecraft.getInstance().gui.screen() instanceof CTMLScreen screen && screen.getDomTreeHeadElement() == tree;
    }

    /** Leaves nothing on the tree looking hovered, focused or pressed, for whatever shows it next. */
    void forget(){
        release();
        CTMLControls.closeAll(layout);
        crosshair = null;
        hovered = null;
        focus = null;
        states.clear();
    }
}
