---
title: "Tutorial"
summary: "Build a CraftyTML screen, hud and hologram from nothing, one idea at a time, on a client or a server."
created: "2026-11-01"
updated: "2026-12-23"
isdoc: true
---

This tutorial builds one thing all the way through: a small stats panel, opened as a screen and then
drawn again as a hud. Each page adds one idea and leaves you something that runs.

Each page also covers a plugin on a Paper, Spigot or Bukkit server. Wherever a client and a server
differ, the server's way is in a short **On a server** part of its own. Everything else, the markup,
the classes, the variables and the callbacks, is the same code on both.

It assumes you have the dependency in place and a `.ctml` file being read, which
[Getting started](/ctml/getting-started) covers.

## The pages

| Page | What it adds |
| --- | --- |
| [Your first screen](/ctml/tutorial/first-screen) | The tree, the root element, and opening it |
| [Styling](/ctml/tutorial/styling) | Classes, the spacing scale, flex and grid, variants |
| [Variables](/ctml/tutorial/variables) | `${name}`, and changing what a screen says from java |
| [Callbacks](/ctml/tutorial/callbacks) | Buttons, presses, hovers and drags |
| [Huds](/ctml/tutorial/huds) | The same tree drawn over the game, standing in the world, or above a player |
| [Scrolling](/ctml/tutorial/scrolling) | Scrollports, styled bars and bringing a box into view |
| [Driving it from java](/ctml/tutorial/java) | Markup written in java, your own gui, headless checks |
| [Paper and Spigot](/ctml/tutorial/paper) | The same files on a server, as a window in front of one player or a hologram for everyone |
| [Tums scripts](/ctml/tutorial/tums) | The same things from a script, with no java |

## How the pieces fit

Three things do the work, and keeping them apart is most of understanding CraftyTML:

- **The tree.** A `.ctml` file is read once and becomes a `DOMTreeElement` with everything under it.
  Nothing in the file says whether it is a screen, a hud or a hologram.
- **The context.** A `DOMContext` holds the variables the tree reads and the callbacks it names. It
  is also how you reach into the tree by id.
- **The view.** On a client, a `CTMLScreen` opens the tree as a screen, a `CTMLHud` draws the same
  tree over the game and a `HologramRenderer` stands it in the world for that player. On a server, a `WindowRenderer` floats it in front of one player and a
  `HologramRenderer` stands it in the world for everyone. Either hologram can also hang above a player
  and follow them. The view is the only thing that differs
  between them.

```text
                                            client:
hello.ctml  ──CTMLAPI──▶  DOMTreeElement  ──┬──▶  CTMLScreen        (mouse, keyboard, callbacks)
                                 ▲          ├──▶  CTMLHud           (drawn only, hears nothing)
                                 │          ├──▶  HologramRenderer  (this player only: look, click, wheel)
                                 │          │ server:
                            DOMContext      ├──▶  WindowRenderer    (one player: look, click, hotbar)
         (variables, callbacks,             └──▶  HologramRenderer  (everyone near it: look, click, hotbar)
          getElementById)
```

A tree can only be in one view at a time, and a hud hears nothing from the user, so its callbacks
never fire. Everything else is the same.

## Two things to know up front

A `.ctml` file is read into the `UIRegistry` at startup only, so an edit needs the game, or the server,
restarted. `/ctml run` reads the file again each time, on a client and on a server, which is the quick way to
look at an edit. And every element is written with a closing tag, except `<hr>`, `<br>` and `<img>`, which
hold nothing and may be written either way.

The tutorial shows its uis from java. To do it without, see [Tums scripts](/ctml/tutorial/tums) and
the commands of [a client](/ctml/tutorial/huds#from-a-command) and [a server](/ctml/tutorial/paper#commands).
