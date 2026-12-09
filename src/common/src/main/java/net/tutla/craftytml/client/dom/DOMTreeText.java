package net.tutla.craftytml.client.dom;

/** A text run in the tree, so text can sit between elements as in html. Has no style; inherits from its parent. */
public class DOMTreeText extends DOMTreeNode {
    private String text;

    public DOMTreeText(String text){
        this.text = text == null ? "" : text;
    }

    /** The text with ${variables} filled from the parent's context, or as written if there is none. */
    public String getText(){
        DOMTreeElement owner = getParent();
        return owner == null ? text : owner.resolve(text);
    }

    /** The text exactly as written. */
    public String getWrittenText(){
        return text;
    }

    public void setText(String text){
        String value = text == null ? "" : text;
        if (value.equals(this.text)) return;
        this.text = value;
        touched();
    }

    @Override
    public String render(String indent){
        return text.isBlank() ? "" : indent + text + "\n";
    }
}
