package net.tutla.craftytml.client.ctml;

import net.tutla.tums.tusan.TusanContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reports script problems without stopping the parse, unlike the interpreter's error(). Warnings print in the same
 * format as errors, pointing at the source location, and are kept so tests and tools can read them back.
 */
public final class CTMLDiagnostics {
    /** Most notes kept; the oldest are dropped past this. */
    private static final int KEPT = 200;

    private static final List<Note> NOTES = new ArrayList<>();
    private static boolean printing = true;

    /** One warning: its tag, message and source location. */
    public record Note(String tag, String message, String where) {
        @Override
        public String toString(){
            return tag + ": " + message;
        }
    }

    private CTMLDiagnostics(){}

    /** Prints a warning and continues. ctx only supplies the source location and may be null. */
    public static Note warn(String tag, String message, TusanContext ctx){
        Note note = new Note(tag, message, where(ctx));
        synchronized (NOTES) {
            NOTES.add(note);
            while (NOTES.size() > KEPT) NOTES.removeFirst();
        }
        if (printing) print(note);
        return note;
    }

    private static String where(TusanContext ctx){
        if (ctx == null || ctx.getInterpreter() == null) return null;
        try {
            return ctx.getInterpreter().arrowsAtPosition();
        } catch (Exception | LinkageError ignored) {
            return null; // nothing worth losing a warning over
        }
    }

    private static void print(Note note){
        StringBuilder sb = new StringBuilder("\n=============== WARNING ===============\n");
        sb.append(note.tag()).append(" : ").append(note.message()).append("\n");
        if (note.where() != null) {
            sb.append("============== POSITION ===============\n").append(note.where()).append("\n");
        }
        sb.append("=======================================");
        System.out.println(sb);
    }

    /** All notes so far, oldest first. */
    public static List<Note> notes(){
        synchronized (NOTES) {
            return List.copyOf(NOTES);
        }
    }

    /** The notes with this tag. */
    public static List<Note> notes(String tag){
        List<Note> matching = new ArrayList<>();
        for (Note note : notes()) if (note.tag().equals(tag)) matching.add(note);
        return Collections.unmodifiableList(matching);
    }

    public static void clear(){
        synchronized (NOTES) {
            NOTES.clear();
        }
    }

    /** Turns printing on or off; notes are kept either way. */
    public static void printing(boolean on){
        printing = on;
    }
}
