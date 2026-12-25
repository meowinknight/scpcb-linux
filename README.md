# SCP - Containment Breach, for Linux

An unofficial Linux port of [SCP - Containment Breach](https://github.com/Regalis11/scpcb) v1.3.11. It runs natively, without Wine, and adds controller support.

It is not made or endorsed by the original developers. Please report problems with this version here, not to them.

**Status:** developed on one computer (Gentoo, X11, AMD graphics) and only partly tested. Many of the newer features have been built but not played through, and a full playthrough has not been done.

## What is different from the original

- Runs natively on 64-bit Linux, using [TuxBlitz](https://github.com/meowinknight/tuxblitz), a fork of Blitz3D NG
- Controller support with its own settings tab, button rebinding, rumble and an on-screen keyboard
- Menus that can be used without a cursor
- Levers and the controls of SCP-914 can be pulled with the sticks
- A drop button and four quick slots for items
- Autosaves in a separate slot
- Hold or toggle for crouching and sprinting, text size, field of view
- Faster drawing of 3D models, text and blur
- A new game no longer overwrites an older save with the same name

Startup videos, bump mapping and full 3D sound don't work yet.

## Controls

These are the defaults. Both sets can be changed in the options.

| | Controller (Xbox layout) | Keyboard and mouse |
|---|---|---|
| Move, look | Left stick, right stick | See the CONTROLS tab, mouse |
| Interact, hold to pull | A | Left mouse button |
| Put item away | B | Right mouse button |
| Drop held item | X | G |
| Inventory | Y | See the CONTROLS tab |
| Blink, sprint, crouch | RB, RT, LT | See the CONTROLS tab |
| Quick slots | D-pad | 1 to 4 |
| Quick save, pause | Back, Start | See the CONTROLS tab, Esc |
| Open the console, if enabled | L3 + R3 | See the CONTROLS tab |

In the inventory, X uses the selected item, RB drops it, and LB with a D-pad direction (or the keys 1 to 4) puts it into a quick slot.

## Download

Get the `.tar.xz` file from the [releases page](https://github.com/meowinknight/scpcb-linux/releases/latest), unpack it, and run `./play.sh`. Saves and settings are kept in the game's folder.

It needs 64-bit Linux with glibc 2.34 or newer (Ubuntu 22.04, Debian 12, Fedora 35 or later), OpenGL and fontconfig.

## Building

This is only needed to change the game or to run it on an older system. Build the engine first, then the game. You need git, CMake, Ninja, a C++ compiler, and the development files of LLVM and LLD. The port was built with LLVM 22; other versions may need changes.

Engine:

```bash
git clone https://github.com/meowinknight/tuxblitz
cd tuxblitz
git -c submodule.deps/llvm.update=none -c submodule.wxwidgets.update=none submodule update --init --depth 1
cmake -G Ninja -S . -B build/x86_64-linux-release -DBB_PLATFORM=linux -DBB_ENV=release -DARCH=x86_64 -DCMAKE_POLICY_VERSION_MINIMUM=3.5 -DBB_LLVM_VERSION=22.1
ninja -C build/x86_64-linux-release
export blitzpath=$PWD/_release
cd ..
```

Game:

```bash
git clone https://github.com/meowinknight/scpcb-linux
cd scpcb-linux
mkdir -p build
$blitzpath/bin/blitzcc -c -o build/scpcb Main.bb
./build/scpcb
```

Start it from the game's folder, because it loads its files from there. The `.exe` and `.dll` files come from the original repository. The game doesn't run them, but it still checks that `fmod.dll` and `zlibwapi.dll` exist.

## Credits and license

SCP - Containment Breach was created by Joonas Rikkonen (Regalis) and the contributors listed in [Credits.txt](Credits.txt). It is based on the works of the [SCP Foundation](http://www.scp-wiki.net/) community.

The game, its source code and the changes made for this port are licensed under the [Creative Commons Attribution-ShareAlike 3.0 License](http://creativecommons.org/licenses/by-sa/3.0/). The changes are listed above, and the commit history shows them in detail.

The Linux port was written with the help of [Claude Code](https://claude.com/claude-code).
