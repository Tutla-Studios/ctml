package net.tutla.craftytml.client;

import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.UIRegistry;
import net.tutla.craftytml.client.tusan.CTMLTusan;
import net.tutla.tums.Tums;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.interpreter.InterpreterData;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Runs ctml scripts the same way on every platform. It shows nothing: hand the tree to a {@link
 * net.tutla.craftytml.client.render.UIRenderer} for that. A failing script is reported and skipped.
 *
 * <p>Scripts run as {@link MinecraftEnvironment#CLIENT} unless the platform calls {@link #setEnvironment} once at
 * startup.
 */
public class CTMLAPI {
    private static final CTMLTusan tusan = CTMLTusan.tusan();

    private static MinecraftEnvironment environment = MinecraftEnvironment.CLIENT;

    /** Sets the side every later script runs on. Called once by the platform at startup. */
    public static void setEnvironment(MinecraftEnvironment side){
        environment = side;
    }

    public static void runAllScripts(Path scriptsDir){
        try (Stream<Path> stream = Files.list(scriptsDir)) {
            stream.filter(Files::isRegularFile)
                    .forEach(CTMLAPI::createUI);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void createUI(Path script){
        Interpreter interpreter = setupInterpreter(null, null, script);
        runScript(script.getFileName().toString(), interpreter);
    }

    public static void createUI(String name, String script){
        Interpreter interpreter = setupInterpreter(null, script, null);
        runScript(name, interpreter);
    }

    /**
     * Runs a script and returns the tree it builds, or null. Every call builds a new, unregistered tree, so its events
     * are never fired. The variables are in scope from the first line.
     */
    public static DOMTreeElement buildUI(Path script, Map<String, Object> variables){
        return build(null, script, variables);
    }

    /** Same as {@link #buildUI(Path, Map)}, for markup in a string. */
    public static DOMTreeElement buildUI(String markup, Map<String, Object> variables){
        return build(markup, null, variables);
    }

    private static DOMTreeElement build(String markup, Path script, Map<String, Object> variables){
        HashMap<String, Variable> scope = new HashMap<>();
        variables.forEach((name, value) -> scope.put(name, new Variable(name, value, null)));

        Interpreter interpreter = setupInterpreter(new InterpreterData(scope, null, null, null), markup, script);
        try {
            interpreter.compile();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
        return interpreter.returned instanceof DOMTreeElement tree ? tree : null;
    }

    private static Interpreter setupInterpreter(InterpreterData data, String script, Path scriptPath){
        Interpreter interpreter = new Interpreter(tusan);
        interpreter.setup(data, null, script, scriptPath, environment);
        // the > of a tag, a comment or a tag there is no element for: tums stops at characters no rule knows, ctml skips them
        interpreter.tokenManager.setTokens(interpreter.tokenManager.getAll().stream()
                .filter(token -> token.type != PrebuiltTusanTokenType.UNKNOWN).toList());
        return interpreter;
    }

    private static void runScript(String name, Interpreter interpreter){
        try{
            interpreter.compile();
        } catch (Exception e){
            e.printStackTrace();
            return; // a script that fails is skipped, its listeners and half built tree with it
        }

        Tums.getRegister().add(interpreter.data);

        if (interpreter.returned instanceof DOMTreeElement tree){
            UIRegistry.register(name, tree);
        }
    }
}
