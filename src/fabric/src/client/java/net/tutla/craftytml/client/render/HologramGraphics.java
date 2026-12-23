package net.tutla.craftytml.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gui graphics that keep what is drawn instead of putting it on the screen, so {@link CTMLRenderer} can paint a tree
 * onto a plane in the world. As big as the hologram rather than the window.
 *
 * <p>The world has no scissor, so everything is cut to its clip here. It has a depth buffer instead, so whatever is
 * drawn over something else is lifted a layer off the plane.
 *
 * <p>Only what {@link CTMLRenderer} and {@link CTMLControls} draw is kept: fills, gradients, text and whole textures.
 */
final class HologramGraphics extends GuiGraphicsExtractor {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("craftytml", "textures/white.png");

    /** Sky and block light at their brightest, so a hologram reads the same at night. */
    private static final int FULL_BRIGHT = 0xF000F0;

    /** Alpha under which the text shader, which fills are drawn with as well, drops a pixel altogether. */
    private static final int FAINTEST = 26;

    /** How far above its shadow minecraft lifts text drawn in the world. */
    private static final float TEXT_LIFT = 0.03f;

    /** Layers a line of text can take up: its shadow, the glyphs and a line through them. */
    private static final int TEXT_LAYERS = 3;

    /** Things looked through for an overlap before a new layer is started regardless. */
    private static final int LAYER_SIZE = 64;

    private final int width;
    private final int height;
    private final Sheet sheet;

    HologramGraphics(int width, int height, int mouseX, int mouseY){
        this(new Sheet(), width, height, mouseX, mouseY);
    }

    private HologramGraphics(Sheet sheet, int width, int height, int mouseX, int mouseY){
        // set before the super constructor, which asks how big the gui is to clip everything to it
        this.width = width;
        this.height = height;
        this.sheet = sheet;
        super(Minecraft.getInstance(), sheet, mouseX, mouseY);
    }

    @Override public int guiWidth(){ return width; }
    @Override public int guiHeight(){ return height; }

    @Override
    public void blit(GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height,
                     int across, int down, int textureWidth, int textureHeight, int color){
        // what reaches the sheet is the texture on the gpu, and a render type in the world is made from its name
        sheet.texture = texture;
        super.blit(pipeline, texture, x, y, u, v, width, height, across, down, textureWidth, textureHeight, color);
        sheet.texture = null;
    }

    /**
     * Hands over everything drawn. The plane maps gui pixels, and layers along z, to camera-relative blocks. Takes
     * orders from the given one up, to keep things in the order they were painted, and returns the next free one.
     */
    int submit(SubmitNodeCollector collector, PoseStack poseStack, Matrix4fc plane, int order){
        for (Run run : sheet.runs) {
            // the solid phase, though most of it blends: the only one drawn in order with improved transparency on
            collector.order(order++).submitCustom(SubmitRenderPhases.SOLID, new CustomFeatureRenderer.Submit(
                    poseStack.last().copy(), run.type,
                    (pose, out) -> run.draw(pose.pose().mul(plane, new Matrix4f()), out)));
        }
        return order;
    }

    /** A corner of a quad: gui pixels, the layer it is on, texture coordinates and colour. */
    private record Corner(float x, float y, float layer, float u, float v, int color) {
        /** The point part of the way to another corner. */
        Corner towards(Corner to, float share){
            return new Corner(x + (to.x - x) * share, y + (to.y - y) * share, layer + (to.layer - layer) * share,
                    u + (to.u - u) * share, v + (to.v - v) * share, mix(color, to.color, share));
        }

        private static int mix(int from, int to, float share){
            if (from == to) return from;
            int mixed = 0;
            for (int shift = 0; shift < 32; shift += 8) {
                int a = (from >>> shift) & 0xFF, b = (to >>> shift) & 0xFF;
                mixed |= (Math.round(a + (b - a) * share) & 0xFF) << shift;
            }
            return mixed;
        }
    }

    /** Quads in a row of one render type, four corners each. */
    private record Run(RenderType type, List<Corner> corners) {
        void draw(Matrix4fc plane, VertexConsumer out){
            boolean textured = type != RenderTypes.debugQuads();
            for (Corner corner : corners) {
                out.addVertex(plane, corner.x, corner.y, corner.layer).setColor(corner.color);
                if (textured) out.setUv(corner.u, corner.v).setLight(FULL_BRIGHT);
            }
        }
    }

    /** Where the graphics put what they draw: turned into clipped quads, in the order it was painted. */
    private static final class Sheet extends GuiRenderState {
        private final List<Run> runs = new ArrayList<>();
        private final Quads quads = new Quads();

        /** What lies on the current layer. Nothing on a layer overlaps anything else on it. */
        private final List<ScreenRectangle> onLayer = new ArrayList<>();
        private int layer;
        private int thickness = 1;

        /** The texture being drawn, if one is. */
        private Identifier texture;

        @Override
        public void addGuiElement(GuiElementRenderState element){
            ScreenRectangle bounds = element.bounds();
            if (bounds == null) return; // clipped away
            boolean textured = element.textureSetup().texure0() != null;
            if (textured && texture == null) return;

            List<Corner> corners = quads.of(element.scissorArea(), layerFor(bounds, 1), element::buildVertices);
            if (corners.isEmpty()) return;
            RenderType type = textured ? RenderTypes.text(texture)
                    // too faint for the text shader, a box shadow mostly, so drawn by one that keeps every pixel
                    : faint(corners) ? RenderTypes.debugQuads()
                    : RenderTypes.text(WHITE);
            add(type, corners);
        }

        @Override
        public void addText(GuiTextRenderState text){
            ScreenRectangle bounds = text.bounds();
            if (bounds == null) return;
            int at = layerFor(bounds, TEXT_LAYERS);
            Matrix4f pose = new Matrix4f().mul(text.pose);
            text.ensurePrepared().visit(new Font.GlyphVisitor() {
                @Override
                public void acceptRenderable(TextRenderable glyph){
                    add(glyph.renderType(Font.DisplayMode.NORMAL), quads.of(text.scissor, at,
                            out -> glyph.render(pose, out, FULL_BRIGHT, false)));
                }
            });
        }

        private void add(RenderType type, List<Corner> corners){
            if (corners.isEmpty()) return;
            if (runs.isEmpty() || runs.getLast().type != type) runs.add(new Run(type, new ArrayList<>()));
            runs.getLast().corners.addAll(corners);
        }

        /** The layer for something with these bounds: the current one, or a new one if it would overlap what is on it. */
        private int layerFor(ScreenRectangle bounds, int thick){
            boolean covered = onLayer.size() >= LAYER_SIZE;
            for (int i = 0; i < onLayer.size() && !covered; i++) covered = onLayer.get(i).intersects(bounds);
            if (covered) {
                layer += thickness;
                thickness = 1;
                onLayer.clear();
            }
            thickness = Math.max(thickness, thick);
            onLayer.add(bounds);
            return layer;
        }

        private static boolean faint(List<Corner> corners){
            for (Corner corner : corners) if ((corner.color >>> 24) < FAINTEST) return true;
            return false;
        }
    }

    /** Takes the vertices of gui elements and cuts the quads they make to a clip. */
    private static final class Quads implements VertexConsumer {
        private final List<Corner> taken = new ArrayList<>();
        private int layer;
        private boolean open;
        private float x, y, z, u, v;
        private int color;

        List<Corner> of(ScreenRectangle clip, int layer, Consumer<VertexConsumer> element){
            this.layer = layer;
            element.accept(this);
            close();

            List<Corner> quads = new ArrayList<>(taken.size());
            for (int i = 0; i + 3 < taken.size(); i += 4) cut(taken.subList(i, i + 4), clip, quads);
            taken.clear();
            return quads;
        }

        /** Finishes the last vertex, whose colour and texture coordinates follow its position. */
        private void close(){
            if (open) taken.add(new Corner(x, y, layer + Math.min(z / TEXT_LIFT, TEXT_LAYERS - 1), u, v, color));
            open = false;
        }

        private static void cut(List<Corner> quad, ScreenRectangle clip, List<Corner> into){
            List<Corner> shape = quad;
            if (clip != null) {
                shape = keep(shape, 1, 0, -clip.left());
                shape = keep(shape, -1, 0, clip.right());
                shape = keep(shape, 0, 1, -clip.top());
                shape = keep(shape, 0, -1, clip.bottom());
            }
            // a cut quad can have up to eight corners, so it goes in as a fan of quads, the last maybe a triangle
            for (int i = 1; i < shape.size() - 1; i += 2) {
                into.add(shape.getFirst());
                into.add(shape.get(i));
                into.add(shape.get(i + 1));
                into.add(shape.get(Math.min(i + 2, shape.size() - 1)));
            }
        }

        /** The part of a convex shape where x * across + y * down + from is positive. */
        private static List<Corner> keep(List<Corner> shape, int across, int down, int from){
            boolean whole = true;
            for (Corner c : shape) whole &= c.x * across + c.y * down + from >= 0;
            if (whole) return shape;

            List<Corner> kept = new ArrayList<>(shape.size() + 1);
            for (int i = 0; i < shape.size(); i++) {
                Corner a = shape.get(i), b = shape.get((i + 1) % shape.size());
                float insideA = a.x * across + a.y * down + from;
                float insideB = b.x * across + b.y * down + from;
                if (insideA >= 0) kept.add(a);
                if (insideA >= 0 != insideB >= 0) kept.add(a.towards(b, insideA / (insideA - insideB)));
            }
            return kept;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z){
            close();
            open = true;
            this.x = x;
            this.y = y;
            this.z = z;
            u = 0;
            v = 0;
            color = 0xFFFFFFFF;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a){
            return setColor((a << 24) | (r << 16) | (g << 8) | b);
        }

        @Override
        public VertexConsumer setColor(int color){
            this.color = color;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v){
            this.u = u;
            this.v = v;
            return this;
        }

        // the light is always full and the rest is nothing a gui draws with
        @Override public VertexConsumer setUv1(int u, int v){ return this; }
        @Override public VertexConsumer setUv2(int u, int v){ return this; }
        @Override public VertexConsumer setUv3(float u, float v){ return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z){ return this; }
        @Override public VertexConsumer setLineWidth(float width){ return this; }
    }
}
