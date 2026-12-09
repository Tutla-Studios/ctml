import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.ctml.CTMLElement;
import net.tutla.craftytml.client.ctml.element.*;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.dom.DOMTreeText;
import net.tutla.craftytml.client.render.CTMLLayout;
import net.tutla.craftytml.client.render.FontMetrics;
import net.tutla.craftytml.client.tusan.CTMLTusan;
import net.tutla.craftytml.client.tusan.register.ElementRegistry;

/** Shared helpers for headless layout tests. */
public class Harness {
    public static int failures = 0;

    /** Fixed metrics: 6px per character, 9px lines, baseline at 7. */
    public record Stub() implements CTMLLayout.TextMetrics {
        public int width(String text){ return text.length() * 6; }
        public int width(String text, ElementStyle style){ return text.codePointCount(0, text.length()) * 6; }
        public int lineHeight(){ return 9; }
        public int ascent(){ return 7; }
        public int[] pictureSize(String source){ return new FontMetrics(null).pictureSize(source); }
    }

    public static DOMTreeElement div(String classes){
        DOMTreeElement element = new DOMTreeElement(new Division());
        if (classes != null) element.getElement().applyClassStyles(classes);
        return element;
    }

    public static DOMTreeElement span(String classes){
        DOMTreeElement element = new DOMTreeElement(new Span());
        if (classes != null) element.getElement().applyClassStyles(classes);
        return element;
    }

    /** Builds a registered element by tag. */
    public static DOMTreeElement tag(String name, String classes){
        CTMLTusan.init(); // fills the element and property registries, once however often it is called

        CTMLElement found = null;
        for (CTMLElement element : ElementRegistry.getRegister()) {
            if (element.name.equals(name)) found = element;
        }
        if (found == null) throw new IllegalArgumentException("no element is registered as <" + name + ">");

        CTMLElement made;
        try {
            made = found.getClass().getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }

        DOMTreeElement node = new DOMTreeElement(made);
        if (classes != null) node.getElement().applyClassStyles(classes);
        return node;
    }

    /** A table cell with text and spans. */
    public static DOMTreeElement cell(String name, String text, int colspan, int rowspan){
        DOMTreeElement node = tag(name, null);
        if (text != null) node.property("text", text, null);
        if (colspan > 1) node.property("colspan", colspan, null);
        if (rowspan > 1) node.property("rowspan", rowspan, null);
        return node;
    }

    public static DOMTreeElement root(String classes){
        DOMTreeElement element = new DOMTreeElement(new CTML());
        if (classes != null) element.getElement().applyClassStyles(classes);
        return element;
    }

    public static DOMTreeElement text(DOMTreeElement element, String text){
        element.property("text", text, null);
        return element;
    }

    public static DOMTreeText raw(String text){
        return new DOMTreeText(text);
    }

    public static CTMLLayout.Box lay(DOMTreeElement root, int width, int height){
        return new CTMLLayout(new Stub(), width, height).layout(root, 0, 0, width, height);
    }

    /** Lays out the element alone on an 854x480 screen. */
    public static CTMLLayout.Box only(DOMTreeElement element){
        DOMTreeElement page = root("w-full h-full");
        page.append(element);
        return lay(page, 854, 480).children().get(0);
    }

    public static void check(String what, Object got, Object want){
        boolean ok = String.valueOf(got).equals(String.valueOf(want));
        if (!ok) failures++;
        System.out.printf("%s %-48s got %s want %s%n", ok ? "ok  " : "FAIL", what, got, want);
    }

    public static void section(String name){
        System.out.println("-- " + name + " --");
    }

    public static void report(){
        System.out.println(failures == 0 ? "\nall ok" : "\n" + failures + " FAILED");
        if (failures > 0) System.exit(1);
    }

    /** A box's "x,y,w,h". */
    public static String rect(CTMLLayout.Box box){
        return box.x() + "," + box.y() + " " + box.width() + "x" + box.height();
    }
}
