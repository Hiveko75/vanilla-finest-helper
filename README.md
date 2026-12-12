# Vanilla Finest Helper

The players' side of the Vanilla Finest modpacks, in one Fabric mod: the setup screen, an automatic GUI
scale, and where screenshots, schematics, replays and blueprints are kept. It changes little between pack
versions.

## Setup screen (all versions)

One screen for everything the player sets, in five steps: **Welcome**, **Settings**, **Folders**, **Look**
and **Ready to play**. It opens on the first start of an instance (`setup.done=true` in
`config/vanilla-finest-helper.properties` afterwards), from the settings icon on the title and pause
screens, and from Mod Menu's Configure button.

- Drawn like Options opened from the title screen: panorama, blur, the real Minecraft logo, then a fixed
  panel of 430×262 GUI pixels with Minecraft's own buttons, sliders, font and tooltips (so resource packs
  and Enhanced Tooltips style it). On small windows the panel shrinks and the step scrolls.
- Minecraft's own settings (languages, mouse, key bindings, graphics API, render distance, GUI scale)
  apply at once, as in Options. Voxy, the two picture switches, the folders and the look are applied with ✔.
- Every other mod is optional and reached by name: Language Reload (several languages), Multi Key
  Bindings (profile name), Keycaps (Keyboard Map), Voxy, cbbg (Smooth Gradients; its settings class is
  found by its shape, since cbbg's jars rename it), Salt's Anti Aliasing (Smooth Edges, only the Vanilla
  Finest builds with "+opengl" or "+vf" in the version), Iris, Iris Shader Folder, Packed Packs
  (profiles), Screenshot Gallery, Litematica, Flashback (Settings), Axiom, EaseGUI (animations kept off
  this screen).
- Texts: `assets/vanilla-finest-helper/setup/<language>.json` in the jar (English and Hungarian); a file
  with the same name in `config/vanilla-finest-helper/setup/` wins per text, so the wording changes without
  a new build. `{key:<key binding id>}` (or `{key:minihud:<hotkey>}` for malilib) shows a key's current name.
- **Welcome text:** the modpack's own, so the jar has none. The pack ships
  `config/vanilla-finest-helper/setup/welcome.md` (Markdown) and `welcome.<language>.md` for other
  languages (Vanilla Finest: `welcome.hu_hu.md`); reopen the setup screen to see a change. Without one the
  Welcome page says which file to create and where (`welcome.missing` in the language files). The links
  at the end of the text (a line of text links) are the pack's too: `welcome.links` in the pack's
  `config/vanilla-finest-helper/setup/en_us.json` (and `<language>.json` for translated labels), e.g.
  `"welcome.links": [{"label": "Discord", "url": "https://…"}]`; none in the jar.
- **Folder pointers:** when a folder is kept outside the instance (the Minecraft, Desktop or Documents
  preset, or a folder set in the mod's own settings), a shortcut is written where the files would normally
  be, e.g. `screenshots/Screenshots are in Documents - Minecraft - screenshots.url` (`.webloc` on macOS,
  `.desktop` on Linux) plus a `.txt` with the full path. Checked at start-up, when the setup screen applies
  its folders and when Litematica's, Flashback Settings' or a Cloth Config settings screen (Screenshot
  Gallery) closes. Only the helper's own files are replaced or removed (they carry a marker line); never a
  real folder link, so exporting the instance does not copy the shared files.
- Look page: "Style" is the Packed Packs profile; "Shaders" lists every shader pack in Iris's folder.
  With Iris Shader Folder installed, the list uses its filter, order, colours and tooltips
  (`config/iris_shader_folder.properties`), the same as Iris's own shader list. "None" comes first.

## Shader Folder tooltips (all versions)

Iris Shader Folder's tooltip texts are in one language. With Shader Folder 1.4.x installed, the helper
shows each text in the game's language when `<lang>.json` (in the jar or in
`config/vanilla-finest-helper/setup/`) has a `"shader.tooltips"` object that maps the English text to the
translation, in Iris's shader list and on the setup screen. Without a translation the text stays as it is.
A written `\n` in a tooltip rule becomes a line break (Shader Folder keeps each rule on one line), and a
text without a translation of its own is translated line by line.

A shader pack that has a tooltip rule there shows only that tooltip: Shader Folder would put the pack's own
description (from its `shaders/lang` file or `pack.json`) above it, and the helper leaves that out. Packs
without a rule, such as ones added by hand, keep their own description.

## Packed Packs profile descriptions (all versions)

Packed Packs keeps one description per resource or data pack profile, in one language. With Packed Packs
2.4.x or 2.5.x installed, the profile list's tooltip (and the setup screen's Style tooltip) shows each line in the
game's language when `<lang>.json` has a `"profile.descriptions"` object that maps the English line to the
translation. The profile files and Packed Packs' edit form keep the English text, so it is never saved
translated.

## GUI scale module (all versions)

An automatic GUI scale chosen from the window's width: `guiscale.rules` (`width:scale` pairs; the highest
width not wider than the window wins) and `guiscale.mode` (`auto` or a number) in
`config/vanilla-finest-helper.properties`. The default table gives 640×360 GUI pixels on every 16:9
screen (1280 → 2, 1920 → 3, 2560 → 4, 3840 → 6). It stays off while GUI Scaler is installed; the setup
screen's slider then switches GUI Scaler's own automatic setting.

The fixes for the packs' mods are a separate mod,
[Vanilla Finest Fixes](https://github.com/Hiveko75/vanilla-finest-fixes), which is bound to the mod
versions each pack ships.

## Data packs of other pack versions (all versions)

The worlds are shared between the versions of the modpack. Simple Datapacks copies this version's data packs into
a world and replaces the files of the same name, but a data pack that only another version has stays in the world.
If it does not load with this Minecraft version, the world cannot be opened ("Failed to load registries"), for
example a 26.1.2 world with "DnT Stronghold Overhaul LITE" in 26.3, which has the full "DnT Stronghold Overhaul".
Right before the game lists a world's data packs, the files named in
`config/vanilla-finest-helper/retired-datapacks.txt` (one per line, from the modpack) are moved from the world's
`datapacks` folder into `datapacks-moved-by-vanilla-finest` in the world folder; nothing is deleted. The log says
which file was moved. Without the list file nothing happens.

## Version check

A folder is only handled when its mod is installed in a version the module was made for, listed per
Minecraft version in `platform/mc<version>/resources/vanilla-finest-helper.modules.properties` and
compared with the number part of the mod's version. With another version that folder is left alone and
the log says why (`Flashback replays module off: made for Flashback 0.43.6, found …`).

| Minecraft | Flashback | Axiom |
|---|---|---|
| 26.4 | 0.43.6 | 6.1.x |
| 26.3 | 0.43.6 | 6.1.x |
| 26.2 | 0.43.6 | 6.1.x |
| 26.1.2 | 0.43.3 | 6.1.x |
| 1.21.11 | 0.39.10 | 6.1.x |
| 1.21.1 | 0.39.10 | 6.1.x |

## Home folders module (first start of an instance, off by default)

**Off by default:** screenshots, schematics, replays and blueprints stay in the
instance's own folders (each mod's default). To use the shared Minecraft folder instead, set
`homefolders.enabled=true` in `config/vanilla-finest-helper.properties`; the module then runs once
on the next start. Instances where an earlier test build already ran it keep the folders it set.

When switched on, the first time an instance starts, this module points the folder settings of three
mods at the player's shared Minecraft folder, so all instances use the same folders:

| Mod | Setting | Folder |
|---|---|---|
| Screenshot Gallery 2.x | screenshot folder, for saving and for the gallery (`customScreenshotDir`) | `<minecraft>/screenshots` |
| Litematica | custom schematic folder, switched on | `<minecraft>/schematics` |
| Flashback Settings | Flashback's replay folder (`replayFolder`) | `<minecraft>/flashback/replays` |

- `<minecraft>` is the launcher's Minecraft folder, found the way One World Folder finds it:
  `%APPDATA%\.minecraft` on Windows, `~/Library/Application Support/minecraft` on macOS,
  `~/.minecraft` on Linux. If it does not exist, nothing is changed.
- It runs once per instance, before the mods read their settings, and leaves the file
  `config/vanilla-finest-helper.home-folders.done`. After that it never changes these settings
  again. Delete that file to let it run once more.
- A folder the player already chose is kept: a setting that names a folder which exists on this
  computer is not changed. An empty setting, or a folder that is not there, is replaced.
- Only the settings files of installed mods are changed. A missing settings file is started from
  the modpack's default for it (`config/modpack_defaults/config/`).
- With Screenshot Gallery's folder set, the game saves new screenshots there and the gallery shows
  that folder. Screenshot Gallery 1.x (Minecraft 1.21.1) has no such setting.

## Folders module (Flashback, Axiom, screenshots without Screenshot Gallery)

More folders the helper sets:

| Mod | Folder | How | Versions |
|---|---|---|---|
| Flashback (without Flashback Settings) | where replays are saved and listed | Flashback has no setting, so the helper redirects `Flashback.getReplayFolder`; the folder is `folder.flashback.replays` in `config/vanilla-finest-helper.properties` | 0.43.6, 0.43.3, 0.39.10 |
| Axiom | blueprint folder | Axiom's own setting: `customPath` in the `blueprint` part of `config/axiom/axiom.json` (Axiom reads it once at start-up; the folder must exist, the helper creates it) | 6.1.x |
| Minecraft (without Screenshot Gallery) | where screenshots are saved | the game has no setting, so the helper redirects its save step (`Screenshot.grab`: `lambda$grab$2` on 26.4, 26.3, 26.2, 1.21.11, `lambda$grab$0` on 26.1.2, `_grab` on 1.21.1); the folder is `folder.screenshots` in `config/vanilla-finest-helper.properties` | all versions |
| Essential (without Screenshot Gallery) | the folder Essential's Screenshot Manager shows | Essential has no setting either; the helper redirects `HelpersKt.getScreenshotFolder` to the same folder | 26.3; Essential 1.5.x |

- Empty means the mod's own folder in the instance (`flashback/replays`, `config/axiom/blueprints`); any
  other value is the folder to use (a full path).
- When switched on, the Home folders module sets both to the shared Minecraft folder once (see
  above). For Axiom, a folder already set in Axiom's settings is kept. By default both stay empty
  (the instance's own folders).
- **No settings screen of its own:** the setup screen (not built yet) will set these folders, and Mod
  Menu's Configure button for the helper will open that same setup screen. Until then the folders are
  set in the files above; Axiom's own settings screen shows and changes the same Axiom setting.
- Flashback reads the setting each time (a change counts at once); Axiom only at start-up.
- Screenshots without Screenshot Gallery: new screenshots go to the new folder at once. With Essential (26.3),
  its Screenshot Manager picks up the folder when the game starts, so it shows the new folder after a restart (the
  setup screen says so). With Screenshot Gallery 2.x installed its own setting is used and neither hook is applied;
  with Screenshot Gallery 1.x (1.21.1 pack) the row stays hidden, since its gallery would not show another folder. Essential is closed source; if its method is not found, the hook is skipped and Essential keeps its
  own folder.
- When Flashback Settings is installed (26.3, 26.2), its own setting decides the replay folder and the
  helper's Flashback hook is not applied.
- Files are never moved: replays or blueprints already saved stay where they are.
- The Flashback hook is in its own mixin configuration (`vanilla-finest-helper.mixins.json`,
  not required), so if another mod ever loads Flashback's class too early, the hook is skipped with an
  error in the log instead of stopping the game. Axiom cannot be hooked at all: its mixin plugin loads
  Axiom's main class before other mods' mixins are prepared (that crashed an earlier test build at start-up).

## Files

| File | Minecraft |
|---|---|
| `vanilla-finest-helper-*+mc26.4.jar` | 26.4 |
| `vanilla-finest-helper-*+mc26.3.jar` | 26.3 |
| `vanilla-finest-helper-*+mc26.2.jar` | 26.2 |
| `vanilla-finest-helper-*+mc26.1.2.jar` | 26.1.2 |
| `vanilla-finest-helper-*+mc1.21.11.jar` | 1.21.11 |
| `vanilla-finest-helper-*+mc1.21.1.jar` | 1.21, 1.21.1 |

The Flashback hook is in a non-required mixin configuration (`vanilla-finest-helper.mixins.json`): if
a mod ever loads Flashback's class too early, the hook is skipped (an error in the log) instead of
stopping the game.

## Building

GitHub Actions: *Build* builds every jar; *Release* builds them and publishes a release with the
version's `CHANGELOG.md` section as notes. Locally (Java 25 and 21):

```
./gradlew build -Pmc=26.3        # or 26.4, 26.2, 26.1.2 -> build/libs
./gradlew -p mc1.21.11 build     # -> mc1.21.11/build/libs
./gradlew -p mc1.21.1 build      # -> mc1.21.1/build/libs
```

The setup screen and the GUI scale module are written once, for 26.x, in `platform/mc26/java` (used by
the 26.4, 26.3, 26.2 and 26.1.2 builds). What differs by version is in `platform/mc<version>/java/.../setup/Compat.java`:
the folder picker (SDL3 on 26.3 and 26.4, LWJGL's tinyfd on GLFW versions), the key values malilib keeps, showing a
screen (`Minecraft.gui` from 26.2), the graphics API (OpenGL or Vulkan from 26.2, OpenGL before), drawing
calls, tooltips, links and the icon button. The 1.21.11 and 1.21.1 builds copy `platform/mc26/java` with a
short list of renames (`GuiGraphicsExtractor` → `GuiGraphics`, `extractRenderState` → `render`,
`Identifier` → `ResourceLocation` on 1.21.1, the mouse methods on 1.21.1; see their `build.gradle`). The 26.4 build copies it the same way through
`platform/mc26.4/mc26-renames.txt`: screens draw with only the `GuiGraphicsExtractor` there (mouse position and
partial tick come from it), and the in-world separator ids are taken from `Compat`.

Client-side only. Settings are in `config/vanilla-finest-helper.properties`.

## Source and licence

Vanilla Finest Helper is made for the Vanilla Finest modpacks and ships inside them; it is not published
on its own. The source is public so that players can see what it does with their folders and settings.

It is **not open source**: all rights reserved, see [LICENSE](LICENSE). Please don't copy the code into
other projects or include the mod in other modpacks without asking. Bug reports and questions are
welcome as issues.
