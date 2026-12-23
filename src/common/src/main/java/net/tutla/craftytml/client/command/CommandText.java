package net.tutla.craftytml.client.command;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Reads what is typed after {@code /ctml}, the same way for a server's command and a client's. */
public final class CommandText {
    /** A coordinate: a number, or ~ with an optional offset. */
    public static final Pattern COORDINATE = Pattern.compile("~(-?\\d+(\\.\\d+)?)?|-?\\d+(\\.\\d+)?");
    public static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");
    /** A size in pixels, like 480x270. */
    public static final Pattern SIZE = Pattern.compile("([1-9]\\d{0,4})x([1-9]\\d{0,4})");

    private CommandText(){}

    /** The optional callback json and the ctml from execute and hologram create. */
    public record Markup(Map<String, String> callbacks, String ctml) {}

    /** Splits leading callback json from the text. Throws with a message for the player if the json is malformed. */
    public static Markup markup(String text){
        String rest = text.strip();
        Map<String, String> callbacks = Map.of();
        if (rest.startsWith("{")) {
            int end = jsonEnd(rest);
            if (end < 0) throw new IllegalArgumentException("The callback json is missing its closing }.");
            try {
                callbacks = new Gson().fromJson(rest.substring(0, end), new TypeToken<Map<String, String>>(){}.getType());
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("The callback json has to map callback names to commands, like "
                        + "{\"buy\":\"give {player} diamond 1\"}: " + e.getMessage());
            }
            if (callbacks == null) callbacks = Map.of();
            rest = rest.substring(end).strip();
        }
        return new Markup(callbacks, rest);
    }

    /** Index just past the leading json object's closing brace, or -1. */
    private static int jsonEnd(String text){
        int depth = 0;
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '\\') i++;
                else if (c == '"') quoted = false;
                continue;
            }
            if (c == '"') quoted = true;
            else if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return i + 1;
        }
        return -1;
    }

    /** Whether an argument begins the json or the ctml, after which nothing is an option. */
    public static boolean isMarkup(String arg){
        return arg.startsWith("<") || arg.startsWith("{");
    }

    /** Arguments from an index on, joined with spaces. */
    public static String rest(String[] args, int from){
        return String.join(" ", Arrays.copyOfRange(args, from, args.length));
    }

    /** A number, or ~ and an offset from the base. */
    public static double coordinate(String written, double base){
        if (!written.startsWith("~")) return Double.parseDouble(written);
        return written.length() == 1 ? base : base + Double.parseDouble(written.substring(1));
    }

    /** The args completion counts: those already written without their --options, and the one being typed. */
    public static String[] withoutOptions(String[] args){
        List<String> kept = new ArrayList<>();
        for (int i = 0; i < args.length - 1; i++) if (!args[i].startsWith("--")) kept.add(args[i]);
        kept.add(args[args.length - 1]);
        return kept.toArray(String[]::new);
    }

    /** Options starting with the typed prefix. */
    public static List<String> matching(List<String> options, String typed){
        return options.stream().filter(option -> option.startsWith(typed)).toList();
    }
}
