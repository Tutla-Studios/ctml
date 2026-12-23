---
title: "Huds"
summary: "Build a CTMLHud around the same tree to draw it over the game, what a hud cannot do, holograms, and the client's /ctml command."
created: "2026-11-01"
updated: "2026-12-23"
isdoc: true
---

A hud is the same file, the same elements, the same classes and the same interpreter. The only
difference is which class you build around the tree: `CTMLScreen` opens it as a screen, `CTMLHud`
draws it over the game.

Nothing in the markup says which it is. You can hand the same tree to either.

## A counter in the corner

Create `fpscounter.ctml`:

```html
<ctml class="w-full h-full relative text-shadow">

  <div class="absolute top-1 left-1 w-fit bg-slate-900/70 border border-slate-600 rounded px-1 py-[1px] flex flex-row gap-1 items-center">
    <span class="text-xs text-slate-400" text="fps"></span>
    <span class="text-xs font-bold ${fpsMood}" text="${fps}"></span>
  </div>

</ctml>
```

The root fills the window, as it always does, so a hud is laid out against the whole display. Put
`relative` on it and the panel can sit wherever you like with `absolute` and an inset. `w-fit` keeps
the box only as wide as what is in it.

A hud draws over the game, so a background at an alpha is usually what you want: `bg-slate-900/70`
reads over grass and over a cave alike.

## Register it

A hud goes in through Fabric's own hud registry, so it takes its turn with the vanilla elements:

```java
public static void addFpsCounter(){
    DOMTreeElement tree = UIRegistry.getUIFromName("fpscounter.ctml");
    if (tree == null) return;

    DOMContext ctx = new DOMContext(tree);
    HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("yourmod", "fps-counter"),
            new CTMLHud(tree, ctx));

    ClientTickEvents.END_CLIENT_TICK.register(client -> {
        int fps = client.getFps();
        ctx.putVariable("fps", fps);
        ctx.putVariable("fpsMood", fps < 30 ? "text-rose-400" : fps < 60 ? "text-amber-300" : "text-emerald-300");
    });
}
```

`CTMLHud` is a `HudElement`, so anything the registry can do with one it can do with this: `addLast`
puts it over everything, and `attachElementBefore` or `attachElementAfter` with a
`VanillaHudElements` identifier puts it next to a particular vanilla one.

Register it once, on your client initialiser, after the scripts have run.

## What a hud cannot do

A hud gets no press, no wheel, no key and no cursor. That means:

- **Callbacks never fire.** A `callback` property on a hud element says nothing.
- **`hover:`, `focus:`, `focus-visible:`, `focus-within:` and `active:` never hold**, there being
  nothing to tell the tree about the mouse or the keyboard.
- **A draggable box is never dragged**, and a scrollbar is drawn but cannot be taken hold of.

Everything a script drives still works: the variables a `${name}` reads, a class list written from
java, and `scrollx`, `scrolly` and `scrollinto`, which a hud animates the way a screen does.

The `dark:` variant and the breakpoints still hold, since those are questions about the element and
the window rather than about the user.

## The same tree, both ways

Because the file says nothing about which it is, a panel can be both: a hud while you play, and a
screen you can actually press when you open it. Build two views over two trees:

```java
DOMTreeElement hudTree = UIRegistry.getUIFromName("stats.ctml");
DOMContext hudCtx = new DOMContext(hudTree);
HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("yourmod", "stats"), new CTMLHud(hudTree, hudCtx));
```

Give each view its own tree and its own context. One tree in two views at once would have both
laying the same boxes out, which is one more thing than either of them expects.

For a second tree of the same markup, register the file under two names:

```java
CTMLAPI.createUI("stats-hud.ctml", markup);
CTMLAPI.createUI("stats-screen.ctml", markup);
```

## In the world

A hologram is the same tree standing in the world. Unlike a hud, it can be used:

```java
CTMLHologram.Place place = new CTMLHologram.Place(
        client.level.dimension(), new Vec3(0, 70, 0), 180, 0);   // its middle, then the yaw and pitch it faces
new HologramRenderer(place).show("stats", tree, ctx);
```

Only this client sees it, and the server doesn't have to know about CraftyTML. It draws everything a
screen draws, rounded corners, shadows and images included.

- **Looking** at it from up to 6 blocks away makes the crosshair the cursor, so `hover:` works.
- **The attack button** is a left click, and holding it drags. **The use button** is a right click.
- **The wheel** scrolls a box that scrolls, and changes the hotbar slot everywhere else.
- **Typing:** pressing a text field opens the same tree as a screen to type in. Closing the screen goes
  back to the hologram.

It is laid out at 320 by 180 gui pixels, 100 to a block. Hand the renderer an id and settings to change
that, or to have it turn to the player:

```java
CTMLHologram.Settings settings = CTMLHologram.Settings.DEFAULT
        .withFacing(CTMLHologram.Facing.CAMERA)      // or VERTICAL, which only turns sideways
        .withSize(200, 100, 0.01);
new HologramRenderer(place, "board", settings).show("stats", tree, ctx);
```

Give it a player instead of a place and it hangs above their name tag, wherever they go. It's placed anew
every frame, so it never trails behind:

```java
new HologramRenderer(new Attachment(player.getUUID())).show("tag", tree, ctx);
new HologramRenderer(new Attachment(player.getUUID(), 0.5), "tag").show("tag", tree, ctx);   // half a block higher
```

It turns to face the camera unless its settings say otherwise, and it's hidden while the player is too far
away to see, dead, invisible or a spectator. You see your own only in third person. `Attachment` is the same
class [on a server](/ctml/tutorial/paper#attached-to-a-player).

`CraftytmlClient.holograms()` can `move`, `attach`, `remove`, `get` and list them. They aren't saved, and leaving
the world removes them all.

## From a command

The mod has a `/ctml` command, so you can look at a ui without writing any java. It runs on your client and
works in singleplayer and on any server:

```text
/ctml run stats.ctml
/ctml hologram open board stats.ctml ~ ~2 ~3
/ctml hologram create tag --attach=Steve --size=80x20 --scale=2 <ctml class="w-full h-full bg-slate-900/80 text-center"><span text="${word}"></span></ctml>
/ctml variable put tag word builder
/ctml execute menu {"home":"warp home"} <ctml><button callback="home" text="home"></button></ctml>
```

- **`open`**, **`run`** and **`execute`** open a screen. `run` reads the file each time, so an edit shows
  without a restart.
- **A callback's command** is one you run by pressing it, as if you had typed it.
- **`variable`** and **`callback`** reach anything by name, including the screens, huds and holograms of a
  [Tums script](/ctml/tutorial/tums). A hud itself is put up by a script or by java.

If the server has a `/ctml` you may use, that name is the server's. `/ctmlc` is always your client's. The
[reference](/ctml/reference/commands-fabric) has every subcommand.

## On a server

A server can't draw on a player's screen, so there are no huds. The closest thing is a hologram, and a
server's is one that everyone near it can see:

```java
DOMTreeElement tree = UIRegistry.getUIFromName("stats.ctml");
DOMContext ctx = new DOMContext(tree);
new HologramRenderer(location).show("stats", tree, ctx);
```

Or without java: `/ctml hologram open stats stats.ctml`. A hologram stands where it's put, or hangs
[above a player](/ctml/tutorial/paper#attached-to-a-player) and follows them, so it suits a scoreboard in a lobby
or a name tag better than a counter in the corner of the screen. [Paper and Spigot](/ctml/tutorial/paper#holograms) has the rest.

## Next

[Scrolling](/ctml/tutorial/scrolling) is about content that does not fit, which works in both views.
