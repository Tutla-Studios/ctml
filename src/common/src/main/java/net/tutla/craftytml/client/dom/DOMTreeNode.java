package net.tutla.craftytml.client.dom;

/**
 * A tree node, element or text. Tracks parent, root, depth and a revision of the last change beneath it.
 *
 * <p>The revision counter is global. Renderers compare it to their last layout, so unchanged frames skip layout.
 */
public abstract class DOMTreeNode {
    DOMTreeElement parent;

    /** Global counter bumped by any layout-affecting change (style, property, text, tree shape, drag, scroll). */
    private static long revision;

    /** Revision of the last change in this subtree. */
    private long subtree;

    public static long revision(){
        return revision;
    }

    /** Bumps the global revision. */
    public static void touch(){
        revision++;
    }

    /** Marks this node and its ancestors changed, so untouched siblings can reuse their cached layout. */
    public void touched(){
        revision++;
        for (DOMTreeNode node = this; node != null; node = node.parent) node.subtree = revision;
    }

    public long subtreeRevision(){
        return subtree;
    }

    public DOMTreeElement getParent(){
        return parent;
    }

    public DOMTreeElement getRoot(){
        DOMTreeNode node = this;
        while (node.parent != null) node = node.parent;
        return node instanceof DOMTreeElement e ? e : null;
    }

    public int getDepth(){
        int depth = 0;
        for (DOMTreeNode node = parent; node != null; node = node.parent) depth++;
        return depth;
    }

    public void detach(){
        if (parent != null) {
            parent.children.remove(this);
            parent.touched();
        }
        parent = null;
    }

    public abstract String render(String indent);
}
