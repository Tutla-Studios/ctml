package net.tutla.craftytml.client.tums;

import net.tutla.tums.TumsAPI;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.Utils;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.interpreter.InterpreterData;
import net.tutla.tums.tusan.interpreter.TokenManager;
import net.tutla.tums.tusan.lexer.LexerRule;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.TokenType;
import net.tutla.tums.tusan.lexer.util.WordedPattern;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.nodes.expression.Expression;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The {@code ctml} effect in tums scripts, which shows uis and sets their variables:
 * <pre>{@code
 * ctml register "shop" from "shop.ctml" as window
 * ctml run "shop" to event_player
 *
 * ctml window|screen|hud|hologram open <id> [from <ui>] ...
 * ctml window|screen|hud|hologram create <id> with <markup> ...
 * ctml window close <player>, ctml screen close, ctml hud close <id>
 * ctml hologram open <id> [from <ui>] attach to <player> [up <blocks>] ...
 * ctml hologram attach <id> to <player> [up <blocks>]
 * ctml hologram move <id> at ..., remove <id>, demo [id] at ...
 * ctml window|screen|hud|hologram list as <variable>
 *
 * ctml variable put <id> <name> to <value>
 * ctml variable get <id> <name> as <variable>
 * ctml variable remove <id> <name>
 * ctml variable list <id> as <variable>
 *
 * ctml on <id> <callback> [hover|drag|right_click|middle_click] ... end
 * ctml callback remove <id> <callback>
 * ctml callback list <id> as <variable>
 * }</pre>
 *
 * <p>Its words are matched by what they say, so they are only special after {@code ctml} and scripts can still use
 * them as names.
 */
public final class CtmlEffect extends Node {
    private enum Type implements TokenType { CTML }

    private static final List<String> FACINGS = List.of("fixed", "vertical", "camera");

    public CtmlEffect(TusanContext ctx){
        super(ctx);
    }

    /** Adds the effect to the language tums runs scripts in. Has to happen before tums reads its scripts. */
    public static void register(){
        TumsAPI.getGlobalTusan().registerLexerRule(new LexerRule(Type.CTML, WordedPattern.makeOneWordPattern("ctml"))
                .setGroup(PrebuiltTusanTokenGroup.EFFECT));
        TumsAPI.getGlobalTusan().linkNodeToStatement(Type.CTML, CtmlEffect.class);
    }

    /** Starts on the word after ctml, and ends on the last token of the effect. */
    @Override
    public CtmlEffect create(){
        String action = word();
        switch (action) {
            case "register" -> register(text());
            case "run" -> run(text());
            case "variable" -> variable(nextWord());
            case "on" -> on(text(), text());
            case "callback" -> callback(nextWord());
            default -> {
                UIKind kind = UIKind.of(action);
                if (kind == null) {
                    wrong(action, "register, run, on, variable, callback, window, screen, hud or hologram");
                } else {
                    show(kind, nextWord());
                }
            }
        }
        return this;
    }

    // ---------------------------------------------------------------- the effects

    private void register(String name){
        expect("from");
        String file = text();
        expect("as");
        String word = nextWord();
        UIKind kind = UIKind.of(word);
        if (kind == null) wrong(word, "window, screen, hud or hologram");
        act(actions -> actions.register(name, file, kind));
    }

    private void run(String name){
        UIKind kind = ask(actions -> actions.kind(name));
        show(kind, name, name, null);
    }

    private void show(UIKind kind, String action){
        boolean hologram = kind == UIKind.HOLOGRAM;
        switch (action) {
            case "open" -> {
                String id = text();
                show(kind, id, accept("from") ? text() : id, null);
            }
            case "create" -> {
                String id = text();
                expect("with");
                show(kind, id, null, text());
            }
            case "close", "remove" -> {
                if (kind == UIKind.WINDOW) {
                    Object player = player();
                    act(actions -> actions.close(kind, player));
                } else if (kind == UIKind.SCREEN) {
                    act(actions -> actions.close(kind, null));
                } else {
                    String id = text();
                    act(actions -> actions.remove(kind, id));
                }
            }
            case "list" -> {
                List<Object> ids = new ArrayList<>(ask(actions -> actions.list(kind)));
                store(ids);
            }
            case "attach" -> {
                if (!hologram) wrong(action, "open, create, close or list");
                String id = text();
                UIRequest.Place to = attached();
                act(actions -> actions.attach(id, to));
            }
            case "move" -> {
                if (!hologram) wrong(action, "open, create, close or list");
                String id = text();
                Options options = options(kind);
                if (options.place != null && options.place.isAttached()) {
                    error("SyntaxError", "To attach one that is already up: ctml hologram attach \"" + id + "\" to event_player");
                }
                if (options.place == null) error("SyntaxError", "Say where the hologram moves to: at x, y, z");
                if (options.facing != null || options.perPlayer || options.sized) {
                    error("SyntaxError", "facing, size, scale and per_player are set when a hologram is put up. Open it again to change them");
                }
                act(actions -> actions.move(id, options.place(), options.turn()));
            }
            case "demo" -> {
                if (!hologram) wrong(action, "open, create, close or list");
                Token next = ctx.getNextToken();
                String id = next != null && next.type == PrebuiltTusanTokenType.STRING ? text() : "demo";
                Options options = options(kind);
                if (options.perPlayer) error("SyntaxError", "The demo is one ui, so it cannot be per_player");
                act(actions -> actions.demo(id, options.place(), options.turn(), options.size()));
            }
            default -> wrong(action, hologram ? "open, create, demo, attach, move, remove or list" : "open, create, close or list");
        }
    }

    private void show(UIKind kind, String id, String ui, String markup){
        Options options = options(kind);
        UIRequest request = new UIRequest(kind, id, ui, markup, options.player, options.offset, options.place(),
                options.turn(), options.size(), options.perPlayer);
        act(actions -> {
            actions.check(kind);
            actions.show(request);
        });
    }

    private void variable(String action){
        switch (action) {
            case "put" -> {
                String id = text(), name = text();
                expect("to");
                Object value = shown(value());
                if (value == null) error("TypeError", "nothing is no value. To clear it: ctml variable remove \"" + id + "\" \"" + name + "\"");
                act(actions -> actions.putVariable(id, name, value));
            }
            case "get" -> {
                String id = text(), name = text();
                store(read(ask(actions -> actions.variable(id, name))));
            }
            case "remove" -> {
                String id = text(), name = text();
                act(actions -> actions.removeVariable(id, name));
            }
            case "list" -> {
                String id = text();
                Map<String, Object> all = new LinkedHashMap<>();
                ask(actions -> actions.variables(id)).forEach((name, value) -> all.put(name, read(value)));
                store(all);
            }
            default -> wrong(action, "put, get, remove or list");
        }
    }

    /** Keeps the lines up to the end for {@link CtmlCallbacks} to run, with the variables as they are now. */
    private void on(String ui, String callback){
        CtmlCallbacks.Event event = CtmlCallbacks.Event.PRESS;
        for (CtmlCallbacks.Event other : CtmlCallbacks.Event.values()) {
            if (other != CtmlCallbacks.Event.PRESS && accept(other.word())) {
                event = other;
                break;
            }
        }
        List<Token> lines = Utils.collectInnerTokens(interpreter.tokenManager);
        lines.add(new Token(PrebuiltTusanTokenType.ENDSCRIPT, "ctml on", interpreter));

        Interpreter block = new Interpreter(interpreter.getTusan());
        TokenManager tokens = new TokenManager(block);
        // tokens of its own, as in a function or an event the ones here belong to a run that goes on
        tokens.setTokens(lines.stream().map(line -> new Token(line.type, line.value, block).setGroup(line.group)).toList());
        block.setup(snapshot(interpreter.data), tokens, null, null, interpreter.getCompileEnvironment());
        CtmlCallbacks.put(ui, callback, event, block);
    }

    /** A copy of all the variables that can be seen from a scope, a function's own over its script's. */
    private static InterpreterData snapshot(InterpreterData scope){
        InterpreterData own = scope.copy();
        if (scope.parent == null) return own;
        InterpreterData all = snapshot(scope.parent);
        all.vars.putAll(own.vars);
        return all;
    }

    private void callback(String action){
        switch (action) {
            case "remove" -> CtmlCallbacks.remove(text(), text());
            case "list" -> store(new ArrayList<Object>(CtmlCallbacks.names(text())));
            default -> wrong(action, "remove or list. To answer one: ctml on \"ui\" \"callback\" ... end");
        }
    }

    // ---------------------------------------------------------------- what can follow a ui, in any order

    private static final class Options {
        Object player;
        UIRequest.Offset offset;
        UIRequest.Place place;
        String world, facing;
        Double pitch, roll;
        boolean perPlayer;
        int width = UIRequest.Size.DEFAULT.width(), height = UIRequest.Size.DEFAULT.height();
        double scale = UIRequest.Size.DEFAULT.scale();
        boolean sized;

        UIRequest.Size size(){
            return new UIRequest.Size(width, height, scale);
        }

        UIRequest.Place place(){
            if (place == null || world == null) return place;
            return new UIRequest.Place(place.player(), place.x(), place.y(), place.z(), place.yaw(), world, null);
        }

        UIRequest.Turn turn(){
            return new UIRequest.Turn(facing, pitch, roll);
        }
    }

    private Options options(UIKind kind){
        Options options = new Options();
        while (true) {
            if (kind == UIKind.WINDOW && accept("to")) {
                options.player = player();
            } else if (kind == UIKind.WINDOW && accept("at")) {
                double right = number();
                comma();
                options.offset = new UIRequest.Offset(right, number());
            } else if ((kind == UIKind.WINDOW || kind == UIKind.HOLOGRAM) && accept("size")) {
                options.width = pixels();
                comma();
                options.height = pixels();
                options.sized = true;
            } else if ((kind == UIKind.WINDOW || kind == UIKind.HOLOGRAM) && accept("scale")) {
                options.scale = number();
                if (options.scale <= 0) error("ValueError", "A scale has to be more than 0");
                options.sized = true;
            } else if (kind != UIKind.HOLOGRAM) {
                break;
            } else if (accept("at")) {
                options.place = place();
            } else if (accept("attach")) {
                options.place = attached();
            } else if (accept("world")) {
                options.world = text();
            } else if (accept("facing")) {
                options.facing = nextWord();
                if (!FACINGS.contains(options.facing)) wrong(options.facing, "fixed, vertical or camera");
            } else if (accept("pitch")) {
                options.pitch = number();
            } else if (accept("roll")) {
                options.roll = number();
            } else if (accept("per_player")) {
                options.perPlayer = true;
            } else {
                break;
            }
        }
        if (options.world != null && (options.place == null || options.place.player() != null)) {
            error("SyntaxError", "world goes with coordinates: at x, y, z world \"world_nether\"");
        }
        if (options.place != null && options.place.isAttached() && options.pitch != null) {
            error("SyntaxError", "pitch goes with a place, not with attach");
        }
        return options;
    }

    /** Reads {@code to} and the player to hang above, and maybe how much higher. */
    private UIRequest.Place attached(){
        expect("to");
        Object player = player();
        return new UIRequest.Place(player, accept("up") ? number() : 0);
    }

    /** A player to stand in front of, or x, y, z and maybe a yaw. */
    private UIRequest.Place place(){
        Object first = value();
        if (!(first instanceof Number x)) return new UIRequest.Place(player(first), 0, 0, 0, null, null, null);
        comma();
        double y = number();
        comma();
        double z = number();
        Double yaw = null;
        if (nextIs(PrebuiltTusanTokenType.COMMA)) {
            comma();
            yaw = number();
        }
        return new UIRequest.Place(null, x.doubleValue(), y, z, yaw, null, null);
    }

    // ---------------------------------------------------------------- reading the script
    // every one of these starts on the token before what it reads, and ends on its last token

    private Object value(){
        ctx.nextToken();
        return new Expression(ctx).create().value;
    }

    private String text(){
        Object value = shown(value());
        if (value == null) error("TypeError", "ctml needs a text here, not nothing");
        return String.valueOf(value);
    }

    private double number(){
        if (value() instanceof Number n && Double.isFinite(n.doubleValue())) return n.doubleValue();
        error("TypeError", "ctml needs a number here");
        return 0;
    }

    private int pixels(){
        double n = number();
        if (n < 1 || n != Math.rint(n) || n > Integer.MAX_VALUE) error("ValueError", "A size is in whole pixels, 1 or more");
        return (int) n;
    }

    private Object player(){
        return player(value());
    }

    /** The platform's own player, or the name of one. */
    private Object player(Object value){
        if (value instanceof String) return value;
        if (value instanceof Variable v && v.properties != null && v.properties.get("javaclass") instanceof Variable main
                && main.value != null) {
            return main.value;
        }
        error("TypeError", "ctml needs a player here: a variable like event_player, or the name of one online");
        return null;
    }

    /** The current token as a plain word, or as nothing if it is a string. */
    private String word(){
        Token at = ctx.getCurrentToken();
        return at.type == PrebuiltTusanTokenType.STRING ? "" : at.value;
    }

    private String nextWord(){
        ctx.nextToken();
        return word();
    }

    private boolean accept(String word){
        Token next = ctx.getNextToken();
        if (next == null || next.type == PrebuiltTusanTokenType.STRING || !next.value.equals(word)) return false;
        ctx.nextToken();
        return true;
    }

    private void expect(String word){
        if (!accept(word)) {
            Token next = ctx.getNextToken();
            error("UnexpectedToken", "Expected " + word + " after " + ctx.getCurrentToken().value + ", got "
                    + (next == null || next.value.isEmpty() ? "the end of the script" : next.value));
        }
    }

    private boolean nextIs(TokenType type){
        Token next = ctx.getNextToken();
        return next != null && next.type == type;
    }

    private void comma(){
        interpreter.tokenManager.expectTokenType(PrebuiltTusanTokenType.COMMA);
    }

    // ---------------------------------------------------------------- values in and out

    /** A value as a ui shows it: 5 rather than 5.0, and a player as their name. */
    private static Object shown(Object value){
        if (value instanceof Double d && d == Math.rint(d) && Math.abs(d) < 1e15) return d.longValue();
        if (value instanceof Variable v && v.properties != null && v.properties.get("name") instanceof Variable name) {
            return name.value;
        }
        return value;
    }

    /** A value as a script counts with it, where every number is a double. */
    private static Object read(Object value){
        return value instanceof Number n ? n.doubleValue() : value;
    }

    /** Reads {@code as name}, and sets that variable. */
    private void store(Object value){
        expect("as");
        String name = nextWord();
        if (ctx.getCurrentToken().type != PrebuiltTusanTokenType.IDENTIFIER) {
            error("ReservedWord", (name.isEmpty() ? "A text" : name + " is a word of the language, so it") + " cannot be the name of a variable");
        }
        Map<String, Variable> scope = interpreter.data.scopeOf(name);
        (scope != null ? scope : interpreter.data.vars).put(name, new Variable(name, value, null));
    }

    // ---------------------------------------------------------------- acting

    private void act(Consumer<CtmlActions> effect){
        ask(actions -> {
            effect.accept(actions);
            return null;
        });
    }

    private <T> T ask(Function<CtmlActions, T> question){
        AtomicReference<T> answer = new AtomicReference<>();
        try {
            CtmlActions actions = CtmlActions.get();
            actions.run(() -> answer.set(question.apply(actions)));
        } catch (IllegalArgumentException | IllegalStateException e) {
            error("CTMLError", e.getMessage());
        }
        return answer.get();
    }

    private void wrong(String word, String expected){
        error("UnexpectedToken", "ctml expected " + expected + (word.isEmpty() ? "" : ", got " + word));
    }

    /** Prints the error and stops the script: it always throws. */
    private void error(String name, String detail){
        interpreter.error(name, detail, null);
    }
}
