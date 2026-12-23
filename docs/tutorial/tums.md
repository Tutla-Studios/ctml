---
title: "Tums scripts"
summary: "The ctml effect: register, show and update uis from a Tums script, with no java."
created: "2026-12-23"
updated: "2026-12-23"
isdoc: true
---

CraftyTML adds one effect to [Tums](https://wiki.tutla.net/tums), `ctml`. With it a script can show any
`.ctml` file and change what it says, on a client and on a server.

## Register and run

Say once what a file is, then run it by name:

```text
ctml register "shop" from "shop.ctml" as window

on player_join
  ctml run "shop" to event_player
end
```

The file is one in your ui folder: `ctml/ui/` on a client, `plugins/CraftyTML/ui/` on a server. The name
goes into the `UIRegistry`, so java and `/ctml open` find it too. A ui is one of four things:

| Written | Where | Shown to |
| --- | --- | --- |
| `window` | server | the player after `to` |
| `screen` | client | you |
| `hud` | client | you, until it's closed |
| `hologram` | both | everyone on a server, only you on a client |

Asking for one the side doesn't have, like a screen on a server, stops the script with an error that names
what to use instead.

## Windows, screens and huds

Each kind has effects of its own, which don't need anything registered first:

```text
ctml window open "shop.ctml" to event_player
ctml window open "shop" to event_player at -1.5, 0
ctml window close event_player

ctml screen open "menu.ctml"
ctml screen close

ctml hud open "score.ctml"
ctml hud close "score.ctml"
```

- A window's `at` is how many blocks right of and above straight ahead it opens.
- A window can be another [size](#size).
- `open "a" from "b"` shows the ui `b` under the name `a`.
- `create` takes the markup itself: `ctml screen create "hi" with "<ctml><div text='hello'></div></ctml>"`
- `list` puts the names of the open ones in a variable: `ctml hud list as open_huds`

## Holograms

Everything `/ctml hologram` does:

```text
ctml hologram open "board" from "shop.ctml" at 0, 70, 0
ctml hologram create "sign" with "<ctml><div text='hello'></div></ctml>" at event_player
ctml hologram move "board" at 0, 72, 0
ctml hologram remove "board"
ctml hologram demo at 0, 70, 0
ctml hologram list as holograms
```

The place is `at x, y, z`, with a yaw after another comma if you like: `at 0, 70, 0, 90`. On a server,
`at event_player` puts it three blocks in front of a player, facing them. On a client, leave `at` out for
the same thing. After that, in any order:

| Written | What it does |
| --- | --- |
| `world "world_nether"` | The world to stand in, on a server. The first world if left out |
| `facing camera` | Turns to face each viewer. `vertical` only turns sideways, `fixed` stays still |
| `pitch 10`, `roll 5` | Tilts and rolls it, in degrees |
| `size 480, 270`, `scale 2` | How big it is, see [size](#size) |
| `per_player` | Gives each player near it a ui of their own, on a server |

`move` keeps the world, yaw, pitch and roll you don't mention.

## Size

Windows and holograms are laid out at 320 by 180 gui pixels, 100 to a block, which makes them 3.2 by 1.8
blocks. Both can be changed when one is opened, with `open`, `create`, `run` or `hologram demo`:

```text
ctml window open "shop" to event_player size 200, 100
ctml hologram open "board" from "shop" at 0, 70, 0 size 480, 270 scale 2
```

- `size` is the width and height in pixels. More of them fit more in, and take up more room.
- `scale` draws every pixel that many times as large, so the same layout gets bigger or smaller.

The board above is 480 by 270 pixels, and 9.6 by 5.4 blocks. Screens and huds always fill the game's window.

## Variables

A ui's `${coins}` is set by the name the ui is shown under:

```text
ctml variable put "shop" "coins" to 5
ctml variable get "shop" "coins" as coins
ctml variable put "shop" "coins" to coins + 1
ctml variable remove "shop" "coins"
ctml variable list "shop" as everything
```

What's open changes straight away, and what's opened later under that name starts with the same values.
They belong to the name, so everyone with a window called `shop` sees the same coins. For a value of each
player's own, open it under a name of their own:

```text
set mine to "shop " + event_player's name
ctml variable put mine "coins" to 5
ctml window open mine from "shop" to event_player
```

`get` and `list` put what they find in the script variable after `as`, making it if it isn't there yet. They
don't return a value, so `set coins to ctml variable get ...` is an error.

`get` also reads a variable java put on an open ui, and gives `nothing` if there is none. On a server these
are the same variables `/ctml variable` sets.

## Good to know

- Scripts can't answer callbacks yet. On a server, `/ctml callback` can run a command for one.
- Every `run` and `open` reads the file again, so an edit to a `.ctml` file shows the next time it's opened.
- A mistake, like a file that isn't there, stops the script and says why in the console.
- A script that uses `ctml` while the client is still starting waits until it has started.
