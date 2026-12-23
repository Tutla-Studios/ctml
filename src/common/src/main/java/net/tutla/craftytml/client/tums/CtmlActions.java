package net.tutla.craftytml.client.tums;

import net.tutla.craftytml.client.CTMLAPI;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.UIRegistry;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the {@code ctml} effect acts through, one for each platform. Everything but {@link #run} is called on the game's
 * thread, and throws IllegalArgumentException for a script's mistake, with a message for its author.
 */
public abstract class CtmlActions {
    private static final CompletableFuture<CtmlActions> INSTALLED = new CompletableFuture<>();

    private record Registered(UIKind kind, Path file) {}

    /** The folder scripts name files in. */
    private final Path folder;
    private final Map<String, Registered> registered = new ConcurrentHashMap<>();

    protected CtmlActions(Path folder){
        this.folder = folder.toAbsolutePath().normalize();
    }

    /** Called by the platform once uis can be shown. Scripts that use the effect sooner wait for it. */
    public static void install(CtmlActions actions){
        INSTALLED.obtrudeValue(actions);
    }

    static CtmlActions get(){
        return INSTALLED.join();
    }

    // ---- registering ----

    /** Puts a file in the {@link UIRegistry} under a name, and remembers what to run it as. */
    final void register(String name, String file, UIKind kind){
        check(kind);
        Path path = file(file);
        if (path == null) throw new IllegalArgumentException("There is no " + file + " in " + folder);
        UIRegistry.register(name, built(CTMLAPI.buildUI(path, Map.of()), file));
        registered.put(name, new Registered(kind, path));
    }

    /** What a name was registered as. */
    final UIKind kind(String name){
        Registered ui = registered.get(name);
        if (ui == null) {
            throw new IllegalArgumentException("No ui called " + name
                    + " is registered. Register it first: ctml register \"" + name + "\" from \"file.ctml\" as screen");
        }
        return ui.kind();
    }

    /** A tree of its own for what was asked for. The variables are in scope while its script runs. */
    protected final DOMTreeElement build(UIRequest request, Map<String, Object> scope){
        if (request.markup() != null) return built(CTMLAPI.buildUI(request.markup(), scope), "That ctml");
        Path file = source(request.ui());
        if (file != null) return built(CTMLAPI.buildUI(file, scope), request.ui());
        // one java registered has no file to build another from
        DOMTreeElement tree = UIRegistry.getUIFromName(request.ui());
        if (tree == null) {
            throw new IllegalArgumentException("No ui called " + request.ui() + " is registered, and there is no such file in " + folder);
        }
        return tree;
    }

    /** Whether every {@link #build} of this makes another tree, which a per-player hologram needs. */
    protected final boolean rebuilds(UIRequest request){
        return request.markup() != null || source(request.ui()) != null;
    }

    private static DOMTreeElement built(DOMTreeElement tree, String what){
        if (tree == null) throw new IllegalArgumentException(what + " built no ui. Its errors are above");
        return tree;
    }

    private Path source(String ui){
        Registered known = registered.get(ui);
        return known != null ? known.file() : file(ui);
    }

    /** A file in the folder, or null. */
    private Path file(String name){
        Path path = folder.resolve(name).normalize();
        return path.startsWith(folder) && Files.isRegularFile(path) ? path : null;
    }

    // ---- the platform's part ----

    /** Runs something on the game's thread and waits for it. */
    protected abstract void run(Runnable action);

    /** Throws if this platform has no uis of that kind. */
    protected abstract void check(UIKind kind);

    /** Shows a ui, replacing what stood under its id. */
    protected abstract void show(UIRequest request);

    /** Puts up the intro and the demo as a hologram. */
    protected abstract void demo(String id, UIRequest.Place place, UIRequest.Turn turn, UIRequest.Size size);

    /** Attaches a hologram to a player. */
    protected abstract void attach(String id, UIRequest.Place to);

    /** Moves a hologram, detaching it from a player. A world, yaw, pitch or roll that is not given stays as it was. */
    protected abstract void move(String id, UIRequest.Place place, UIRequest.Turn turn);

    /** Takes a hud or hologram down. Nothing happens if there is none. */
    protected abstract void remove(UIKind kind, String id);

    /** Closes a player's window or this client's screen. Nothing happens if none is open. */
    protected abstract void close(UIKind kind, Object player);

    /** The ids showing now. */
    protected abstract List<String> list(UIKind kind);

    // variables go by id: what is open under it changes straight away, and what is shown under it later starts with them

    protected abstract void putVariable(String id, String name, Object value);

    protected abstract void removeVariable(String id, String name);

    /** A variable's value, whether a script or java set it, or null. */
    protected abstract Object variable(String id, String name);

    /** The variables set on an id. */
    protected abstract Map<String, Object> variables(String id);
}
