# CraftyTML

Screens, huds and hologram as HTML (natively!) instead of java. Inspired by ImproperUI

![intro screen](https://cdn.modrinth.com/data/y5uBAABM/images/904230d2ff6219d10e03adc17ba50cb2e8a73c7d.png)

It work on both client and server. Elements are written like html, styled with tailwind-like classes, and powered by [Tusan](https://wiki.tutla.net/tusan) interpreter that powers [Tums](https://modrinth.com/mod/tums). Made for developers to avoid mixins, messy gui code and other gui issues.

#### UI Types
- **Screen (Client):** A Custom Minecraft Screen, for Minecraft Clients (Fabric)
- **HUD:** A Minecraft HUD, for Minecraft Clients
- **Window (Server):** A 3d window embedded into the world using DisplayEntities on Spigot/Paper.
- **Holograms:** A 3d UI standing in the world that you look at and click. On a server everyone can see it, on a client (Fabric) only that player does. It can also be attached to a player and go along above their name tag, on both.

📖 **Full documentation @ [Tutla Wiki](https://wiki.tutla.net/ctml)**

## How to install (for Players)

1. Download the latest version from [Modrinth](https://modrinth.com/mod/ctml), and [Tums](https://modrinth.com/mod/tums)
2. Drag and drop the downloaded `.jar` file into your `mods` folder
3. Start Minecraft
4. Put your `.ctml` files in `[YOUR MINECRAFT FOLDER]/ctml/ui/`

To check it works, join a world and run `/ctml help`. See [the commands](#commands-on-fabric).

## How to install (for Servers)

1. Download the latest version from [Modrinth](https://modrinth.com/mod/ctml), and [Tums](https://modrinth.com/mod/tums)
2. Drop both `.jar` files into your server's `plugins` folder (Paper, Spigot or Bukkit)
3. Start the server, and put your `.ctml` files in `plugins/CraftyTML/ui/`

To check it works, run `/ctml demo` in game for a window, or `/ctml hologram demo` for a hologram.

## For Servers

Every command needs the `craftytml.use` permission, which ops have. Where a player is optional, it is whoever runs the command. Every one is explained in full in the [commands reference](https://wiki.tutla.net/ctml/reference/commands), and in game by `/ctml help <command>`.

#### Holograms
![Holograms](https://cdn.modrinth.com/data/y5uBAABM/images/9824f7e83670a111375a62a0ab42fde4ec832495_350.webp)

Holograms are UIs that float in your world. On Spigot/Paper they are made of DisplayEntities, so players need nothing installed. The Fabric mod puts up its own, that only you see, from [a command](#commands-on-fabric), a [script](#from-a-tums-script) or [java](#demo).


#### Command List

| Command | What it does                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| --- |-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `/ctml open <name> [player] [--size=] [--scale=]` | Shows a ui from the ui folder                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| `/ctml run <script> [player] [--size=] [--scale=]` | Runs a script from the ui folder again, as a ui of that player's own                                                                                                                                                                                                                                                                                                                                                                                              |
| `/ctml execute [targets] [name] [--size=] [--scale=] [json] <ctml>` | Shows ctml written into the command itself. `targets` is a player or a selector like `@a`, the name defaults to `default`, and the json maps callbacks to commands: `{"buy":"give {player} diamond 1"}`                                                                                                                                                                                                                                                           |
| `/ctml variable list\|put\|remove [name] [variable] [value]` | Lists, sets or clears the variables of an executed ui or a hologram, on every window of it straight away                                                                                                                                                                                                                                                                                                                                                          |
| `/ctml callback list\|put\|remove [name] [callback] [command]` | Lists, sets or clears the callback commands of an executed ui or a hologram, on every window of it straight away                                                                                                                                                                                                                                                                                                                                                  |
| `/ctml hologram create <id> [x y z] [yaw] [--options] [json] <ctml>` | Completely customizable hologram for everyone to see and click, at a place (`~` works) facing yaw. `--pitch=` and `--roll=` turn it, `--face=camera` or `--face=vertical` turn it to face each viewer, `--size=480x270` and `--scale=2` set how big it is, and `--per-player` gives every player a ui of their own. `--attach=<player>` hangs it above a player instead, wherever they go. `open <id> <ui>` does the same with a registered ui, and `attach`, `move`, `remove` and `list` manage them. Players looking at one get a cursor and can click, drag and scroll it |
| `/ctml demo [player]` | Shows the intro and the demo                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| `/ctml close [player]` | Closes a player's window                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| `/ctml list [registered\|running]` | Names the registered uis, the windows open right now and who has them open, or both                                                                                                                                                                                                                                                                                                                                                                               |
| `/ctml help [command]` | Lists every command, or explains one                                                                                                                                                                                                                                                                                                                                                                                                                              |


#### Size

Windows and holograms are 320 by 180 pixels, 100 to a block. `--size=480x270` fits more in, and `--scale=2` draws the same layout twice as large.

#### Attached to a player

`--attach=` and `attach` hang a hologram above a player's name tag. It follows them everywhere, is hidden while they are dead, invisible or a spectator, and is removed when they leave:

```text
/ctml hologram create tag --attach=Steve --up=0.5 --size=80x20 --scale=2 <ctml class="w-full h-full bg-slate-900/80 text-center"><span text="builder"></span></ctml>
/ctml hologram attach board Steve
```

## Commands on Fabric

The mod has a `/ctml` of its own. It runs on your client, so it works in singleplayer and on any server, needs no permission, and only you see what it opens. If a server has its own `/ctml` and you may use it, `/ctml` is the server's and `/ctmlc` is yours.

| Command | What it does |
| --- | --- |
| `/ctml open <name>` | Opens a registered ui as a screen |
| `/ctml run <script>` | Runs a script from the ui folder again and opens it as a screen, so an edit shows without a restart |
| `/ctml execute [name] [json] <ctml>` | Opens ctml written into the command itself as a screen. The json maps callbacks to commands you run by pressing them: `{"home":"warp home"}` |
| `/ctml hologram create <id> [x y z] [yaw] [--options] [json] <ctml>` | A hologram only you see, with the server's options except `--per-player` and `--shared`. `open`, `demo`, `attach`, `move`, `remove` and `list` work as on a server |
| `/ctml variable list\|put\|remove [name] [variable] [value]` | Lists, sets or clears the variables of a screen, hud or hologram, those of a Tums script too |
| `/ctml callback list\|put\|remove [name] [callback] [command]` | Lists, sets or clears the callback commands of a screen or hologram |
| `/ctml list [registered\|running]` | Names the registered uis, the screen, huds and holograms showing now, or both |
| `/ctml demo` | Shows the intro and the demo |
| `/ctml close` | Closes the open screen, for a button to run |
| `/ctml help [command]` | Lists every command, or explains one |

Every one is explained in full in the [Fabric commands reference](https://wiki.tutla.net/ctml/reference/commands-fabric).

## For Developers

### How to install (Fabric)

To get started, follow these steps:

1. Download the jar and put it in `[PROJECT FOLDER]/libs/`
```yaml
├── build
├── build.gradle
├── gradle
├── gradle.properties
├── gradlew
├── gradlew.bat
├── libs
│   └── craftytml-26.4.1-1.1.0.jar <-- here!
├── LICENSE
├── README.md
├── settings.gradle
└── src
├── client
└── main
```
2. Add the mod as a dependancy in `build.gradle` under the `dependencies` section.
```cpp
dependencies {
    minecraft "com.mojang:minecraft:${project.minecraft_version}"

    implementation "net.fabricmc:fabric-loader:${project.loader_version}"

    implementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_api_version}"
    implementation files("libs/[MOD FILENAME].jar") // <---- HERE!
    implementation "maven.modrinth:tums:1.1.0" // CraftyTML needs Tums, from https://api.modrinth.com/maven
}
```
3. Import `CTMLAPI` and start developing!

### How to install (Paper / Spigot / Bukkit)

The same jar is the plugin. Compile against it and the server's api, and load after it:

`build.gradle`
```groovy
dependencies {
    compileOnly "io.papermc.paper:paper-api:26.4.1.build.83-alpha"
    compileOnly files("libs/craftytml-26.4.1-1.1.0.jar")
}
```

`plugin.yml`
```yaml
# plugin.yml
depend: [CraftyTML]
```

There is no folder to point at: CraftyTML runs every script in `plugins/CraftyTML/ui/` into the `UIRegistry` as it starts, you can write your own markup using the API.

Read the full docs in the [CTML documentation](https://wiki.tutla.net/ctml/), starting with [Getting started](https://wiki.tutla.net/ctml/getting-started).


## How to write a UI?

Create a new file with a `.ctml` extension in `[YOUR MINECRAFT FOLDER]/ctml/ui/` on a client or `plugins/CraftyTML/ui/` on a server, *or write it within your mod or plugin and register it directly using the `CTMLAPI`.*

```html
<ctml class="w-full h-full flex flex-col items-center justify-center gap-2 bg-slate-900 text-slate-100">

    <div class="text-2xl font-bold text-amber-400" text="Hello, World!"></div>

    <button class="px-2 py-1 bg-sky-600 rounded hover:bg-sky-500 active:bg-sky-700"
            callback="sayHi" text="press me"></button>

</ctml>
```

A string anywhere in the markup can name a variable with `${name}`, and it is read again every frame it changes.

```html
<div class="text-xs ${fpsMood}" text="fps ${fps}"></div>
```

### What you can write

| | |
| --- | --- |
| **Elements** | `ctml`, `div`, `span`, `img`, `button`, the inputs (`input`, `textarea`, `select`, `option`), the table tags (`table`, `thead`, `tbody`, `tfoot`, `caption`, `tr`, `th`, `td`) and the markdown set (`h1`–`h6`, `p`, `ul`, `ol`, `li`, `blockquote`, `pre`, `code`, `hr`, `br`, `b`, `strong`, `i`, `em`, `s`, `del`, `u`, `ins`) |
| **Properties** | `class`, `text`, `id`, `callback`, `draggable`, `tabindex`, `src`, `colspan`, `rowspan`, `start`, `reversed`, `scrollx`, `scrolly`, `scrollinto`, and those of the [inputs](#inputs) |
| **Layout** | block flow, inline text, flexbox, grid, floats, multi-column, tables, relative, absolute, fixed and sticky positions, z-index, min and max sizes |
| **Colours** | the whole Tailwind palette, `/50` alphas and your own like `bg-[#ff00aa]` |
| **Paint** | borders (solid, dashed, dotted, double) and radii, linear, radial and conic gradients, background images, box shadows, focus rings, opacity |
| **Text** | sizes, bold, italic, underline, strikethrough, alignment, line height, letter spacing, shadow, gradient text, `truncate`, `line-clamp-*`, wrapping, list markers |
| **Overflow** | scrollable boxes, scrollbars you can style, the wheel, the keys, smooth scrolling, scroll anchoring |
| **Variants** | `hover:`, `focus:`, `focus-visible:`, `focus-within:`, `active:`, `dark:`, `first:`, `last:`, `odd:`, `even:`, `only:`, and the breakpoints `sm:` to `2xl:` and `max-sm:` to `max-2xl:`. They stack, like `md:hover:underline` |

Every one is listed in the [reference](https://wiki.tutla.net/ctml/reference/). There are no animations, transitions or custom fonts yet.

### Inputs

```html
<input type="text" placeholder="name" maxlength=16 callback="nameChanged">
<input type="checkbox" checked callback="optionChanged">
<input type="range" min=0 max=100 step=5 value=40 callback="volumeChanged">
<input type="color" alpha value="#38bdf880" callback="colourChanged">
<select callback="fruitChanged">
  <option value="a" text="Apple"></option>
  <option value="b" selected text="Bee"></option>
</select>
```

- **Types:** `text`, `password`, `email`, `search`, `url`, `tel`, `number`, `checkbox`, `radio`, `range`, `date`, `color`, `button`, `submit`, `reset` and `hidden`, along with `textarea` and `select`. `submit` and `reset` are plain buttons.
- **Text fields** have selection, copy and paste, undo and redo, and a caret, hint and highlight you can colour.
- **`date`** opens a calendar, and **`color`** a picker with a wheel, a box, sliders, swatches and, with `alpha`, an opacity bar.
- **Properties:** `value`, `placeholder`, `checked`, `selected`, `name`, `min`, `max`, `step`, `minlength`, `maxlength`, `pattern`, `required`, `disabled`, `readonly`, `autofocus`, `size`, `rows`, `cols`, `label` and `alpha`.
- **Checking:** `isValid()` tells you if a value fits `required`, `pattern`, the lengths and the limits. Nothing is refused for you.

### Screens, Huds & Callbacks

These are all the various UI renderers you can render using CTML:

- **`CTMLScreen`** opens it as a screen. The mouse and the keyboard reach it, so callbacks fire, boxes drag, scrollbars can be grabbed and `hover:` and other variants work.
- **`CTMLHud`** draws it over the game as a hud. Everything a script runs still works except callbacks.
- **`WindowRenderer`** shows it on a server, as a window in front of one player, who is held still until it closes. Works the same as a screen
- **`HologramRenderer`** Creates a customizable hologram floating in the world. Everyone looking at it gets a cursor of their own and can click, drag and scroll it. A per-player hologram gives every player near it a ui of their own instead. Hand it an `Attachment` instead of a location and it goes along above a player. Holograms are gone after a restart. Fabric has its own `HologramRenderer`, whose holograms only that client sees and which are gone when the player leaves the world.

*Note: A window or a hologram on a server is drawn out of display entities, so rounded corners, shadows, focus rings, background images and letter-spacing are left out there, and gradients are drawn in bands. An `<img>` shows the item or block its texture belongs to. A hologram on Fabric draws everything a screen does.*

Everything before showing a tree, building it with `CTMLAPI`, its context, its variables and callbacks, is the same code on a client and on a server. Only the renderer at the end is different.


#### Callbacks

These are event listeners that let developers recieve events from elements in the DOM.

```java
ctx.putCallBack("sayHi", callback -> {
        if (!callback.isPress()) return;
        callback.getCtx().getElementById("greeting").property("text", "hi!", null);
});
```

One callback hears everything that happens to its element: `LEFT_CLICK`, `RIGHT_CLICK`, `MIDDLE_CLICK`, `HOVER`, `DRAG` and `INPUT`, which is a pressed button or a changed input. `getCallbackType()` says which, and `isPress()` leaves out hovers, drags and the other two clicks.

#### Keeping what the user did

`ctx.rememberState("stats")` keeps how far each box was dragged and scrolled, and `ctx.restoreState("stats")` puts it back the next time you show the ui. It lasts until the game or server restarts.

### Demo

1. Create the UI
```java
// create a tree from ui folder or markup and register it
CTMLAPI.createUI(uiPath);               // any .ctml file
CTMLAPI.createUI("my window name", markup);  // or markup you wrote in java, the first parameter (name) can be anything
DOMTreeElement tree = UIRegistry.getUIFromName("my window name"); // in the case of a ctml file, itll be the file name. Pass this to whatever you want to run it with.
```
2. Create Context
```java
DOMContext ctx = new DOMContext(tree);
```
3. Add variables/callback (optional)
```java
// a variable: every ${cookies} in the markup says this, from the next frame on
ctx.putVariable("cookies", 12);

// a callback, by the name the markup wrote in its callback property
ctx.putCallBack("sayHi", callback -> {
        if (!callback.isPress()) return;
        callback.getCtx().getElementById("greeting").property("text", "hi!", null);
});
```


4. Render it
**These first 3 steps are universal to all loaders (fabric and paper).** From there render using the renderer of your choice.

As a Screen (Fabric, Client-Side)
```java
// and then show it: on a client, as a screen
minecraft.setScreenAndShow(new CTMLScreen("myui", tree, parent, ctx));
```

As a HUD (Fabric, Client-Side)
```java
HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("mymod", "myui"), new CTMLHud(tree, ctx));
```

As a hologram (Fabric, Client-Side)
```java
// its middle, then the yaw and pitch its front faces
var place = new CTMLHologram.Place(minecraft.level.dimension(), new Vec3(0, 70, 0), 180, 0);
new HologramRenderer(place).show("myui", tree, ctx);

// or above a player, wherever they go
new HologramRenderer(new Attachment(player.getUUID())).show("myui", tree, ctx);
```

On server
```java
// on a server, a tree of one player's own: built afresh, never registered, with the player in its scope
        DOMTreeElement theirs = CTMLAPI.buildUI(markup, Map.of("player", player));

// or on a server, in front of one player: straight ahead, or anywhere around them
        new WindowRenderer(player).show("myui", tree, ctx);
        new WindowRenderer(player).show("myui", tree, ctx, new CTMLWindow.Position(-1.5, 0)); // off to their left
```

On server, as hologram
```java
// or in the world for everyone, its middle at a location and its front facing the way the location looks
        new HologramRenderer(location).show("myui", tree, ctx);

// or above a player, wherever they go
        new HologramRenderer(new Attachment(player.getUniqueId())).show("myui", tree, ctx);
```

### From a Tums script

No java needed: CraftyTML adds a `ctml` effect to [Tums](https://modrinth.com/mod/tums).

```text
ctml register "shop" from "shop.ctml" as window

on player_join
  ctml variable put "shop" "coins" to 5
  ctml run "shop" to event_player
end

ctml on "shop" "buy"
  send "Bought!" to event_player
end

on player_join
  ctml hologram open "tag " + event_player's name from "tag.ctml" attach to event_player size 80, 20 scale 2
end
```

| Effect | Function                                                                                                                |
| --- |-------------------------------------------------------------------------------------------------------------------------|
| `ctml register "shop" from "shop.ctml" as window` | Names a ui and says what it is: a `window`, `screen`, `hud` or `hologram`                                               |
| `ctml run "shop"` | Shows a registered ui                                                                                                   |
| `ctml window\|screen\|hud\|hologram open\|create\|list` | Shows a file or markup written in the script, and lists what is open                                                    |
| `ctml window\|screen\|hud close` | Closes one                                                                                                              |
| `ctml hologram move\|attach\|remove\|demo` | Does what `/ctml hologram` does                                                                                         |
| `ctml variable put\|get\|remove\|list` | Sets and reads the variables of a ui                                                                                    |
| `ctml on "shop" "buy" ... end` | Runs its lines on each press. After the callback, `hover`, `drag`, `right_click` or `middle_click` answers that instead |
| `ctml callback list\|remove` | Lists or forgets those blocks                                                                                           |

Windows are for servers, screens and huds for clients, and holograms for both. In a `ctml on` block, `event_player`, `event_ui`, `event_id`, `event_value` and `event_type` say what happened. On a client, `send` takes no `to`.

Everything is explained in [Tums scripts](https://wiki.tutla.net/ctml/tutorial/tums).

## For Tusan developers

CraftyTML, Tums & Tusan are fully open source

`CTMLAPI` runs and registers scripts, and `CTMLRenderer.layout` and `CTMLRenderer.paint` are public as well, so you can lay a tree out and draw it inside a gui of your own. Anything that shows trees, the demos included, can take a `UIRenderer` and run unchanged on both platforms: `ScreenRenderer` or `HologramRenderer` on a client, `WindowRenderer` or `HologramRenderer` on a server.

The layout engine is pure arithmetic over a dom tree, so all of it can be checked without a running game; refer [`tools/headless`](https://github.com/Tutla-Studios/ctml/tree/master/tools/headless/README.md).

### Building it yourself

The project is an Architectury build in three modules under `src/`:

| Module | What it is                                                                              |
| --- |-----------------------------------------------------------------------------------------|
| `common` | The ctml language, the dom, layout, `CTMLAPI`, `UIRegistry`, `UIRenderer` and the demos |
| `fabric` | The client mod: screens, huds, holograms, painting with minecraft's gui and the client's `/ctml` command              |
| `paper` | The server plugin: windows, holograms, dialogs and the server's `/ctml` command                  |

- `./gradlew build` builds one universal jar, `build/libs/craftytml-<version>.jar`, which loads as a Fabric mod and as a Paper, Spigot or Bukkit plugin.
- `./gradlew :fabric:runClient` starts a dev client with `run/ctml/ui` as its ui folder.
- `./gradlew :paper:runServer` starts a Paper test server with Tums beside it, `run/ctml/ui` is loaded on each start.
- `./docs/generate.sh` writes the reference pages, README and tutorials. 

Read the full developer docs in the [CraftyTML reference](https://wiki.tutla.net/ctml/reference/), including the [java API](https://wiki.tutla.net/ctml/reference/java) and the commands [on a server](https://wiki.tutla.net/ctml/reference/commands) and [on Fabric](https://wiki.tutla.net/ctml/reference/commands-fabric).

---

## 💬 Support, Tracking & More

- 💬 Join our [**Discord**](https://discord.tutla.net) for sneak peeks & community support
- ⭐ Star us on [**GitHub**](https://github.com/Tutla-Studios/ctml)
- 🌐 Visit our [**Website**](https://tutla.net) for updates
- 💙 Contribute by [**donating**](https://donatr.ee/tutlamc?utm_source=copy&utm_medium=share)

Think we’re missing something? **Contribute on [GitHub](https://github.com/Tutla-Studios/ctml)**

---

## 🧪 Other Tutla Studio Projects

- 🍬 [**Tums**](https://modrinth.com/mod/tums) – A Minecraft Mod that makes Minecraft Modding simpler
- ⚔️ [**PvP+**](https://modrinth.com/plugin/pvp+plugin) – A Comprehensive PvP Plugin for Paper servers
- 🛡️ [**LeaveBind!**](https://modrinth.com/mod/leavebind) – Leave the server with a click of a button
- 🧾 [**Leave This, GoBack!**](https://modrinth.com/mod/leave-this-go-back) – Pressing on a slot twice returns you back to the previous slot. Useful for attribute swapping / quick tool swapping / mace pvp
