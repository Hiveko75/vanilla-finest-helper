# Changelog

## 1.0.1

- **Screenshot folder without Screenshot Gallery (all versions):** the setup screen's Screenshots row also works
  when Screenshot Gallery is not installed. The folder is kept in the helper's own settings (`folder.screenshots`)
  and the game saves new screenshots there. On 26.3 Essential's Screenshot Manager also shows that folder (after a
  restart; Essential edition). The Home folders module sets it to the shared Minecraft folder like the others.
  The Essential part now really switches on: Essential's loader adds the mod "essential" only after the mixin
  check had run, so the hook was skipped; Essential's container mod is checked instead.
- **Minecraft 26.4:** new jar `vanilla-finest-helper-*+mc26.4.jar` with everything of the 26.3 jar. What 26.4
  changed: screens draw with the `GuiGraphicsExtractor` only (the mouse position comes from it), the GUI draw calls
  take a `GuiPipeline`, a widget's `visible` field is protected (`isVisible()` / `setVisible()`), the in-world
  separators are private, and `DynamicTexture` is gone (the Look page pictures are uploaded the way the game's own
  server icons are). The shared code reads and sets visibility through `Compat` now, on every version.

## 1.0.0

First version as the players' side of the Vanilla Finest modpacks. The earlier helper builds (never
published) also held the fixes for the packs' mods; those moved to Vanilla Finest Fixes.

- **Setup screen (all versions):** one screen for everything the player sets, in five steps, drawn like
  Options from the title screen (panorama, blur, the Minecraft logo) with Minecraft's own widgets, font and
  tooltips. It opens on the first start, from a settings icon on the title and pause screens, and from Mod
  Menu's Configure button. When the screen has room, the window grows so that the pages fit without
  scrolling; every page has the same height, so the ◀ ▶ buttons stay in place. Page names in yellow bold; the
  last page's ✔ button is green.
  - **Welcome to Vanilla Finest!:** the modpack's welcome text (Markdown with the current key names), the
    pack's links as a line of text links at its end, and the **Languages…** button with the chosen languages
    next to it: the menu language, the other languages inventory search uses, and "stone" in each of them as
    the example ("Menus and texts use English, the language on top of the list. Inventory search also in
    Hungarian ("Stone", "Kő")."). A line of the welcome text that starts with `{mod:id}` (also after "- " or
    "> ") is shown only when that mod is loaded; `{mod:a|b}` shows it when one of them is.
  - **Basic Settings,** fits without scrolling (each box's title in yellow starts its text): "Controls" (a short
    text about the keyboard map, Mouse Sensitivity, Keyboard Map… with Keycaps or Key Bindings… without it) and
    "Graphics", which takes the rest of the page (the text first, then graphics API, Voxy on/off, GUI scale and
    render distance). The text and the render distance tooltip take both distances from the settings: Voxy's
    from Voxy's own (120 chunks in the packs), the game's from its render distance. With Voxy on, the render
    distance is shown greyed out; switching Voxy on here sets it to 16, with Voxy already on it stays as it is. Under them "Better picture when playing without shaders": **Smooth Gradients** (cbbg on
    or off) and **Smooth Edges** (FXAA of the Vanilla Finest builds of Salt's Anti Aliasing on or off), each
    shown only when that mod is installed, applied with ✔ and listed on the last page. GUI Scale hint: "drag it to the far left for Automatic, otherwise it is set to a fixed size".
  - **Home Folders:** Modpack / Minecraft / Desktop / Documents, or one folder at a time, written into each
    mod's own setting. The preset tooltips name the files that go there, only for the installed mods
    ("Screenshots, Litematica schematics, Flashback replays and Axiom blueprints are saved in…"), and say
    whether they stay when the modpack is removed. "Good to know" is a bulleted list: why the Minecraft,
    Desktop or Documents folder is the safer choice, that each folder can be set below, and (with One World
    Folder) how to keep worlds in the launcher's folder. "Files already saved are not moved" is the Change…
    button's tooltip.
  - **Visual Style and Shaders:** the Packed Packs profile and the shader pack, with their descriptions as
    tooltips, and a preview picture for the chosen style and shader from
    `config/vanilla-finest-helper/setup/previews.zip` (made with Helper Preview Maker; the pack downloads it).
    Shaders are matched by name without version numbers, so the pictures still fit after a shader update; the
    picture is scaled to the screen's real pixels with a smooth filter. Without the zip, or for a style or
    shader that has no picture, a placeholder is shown. Every shader pack is listed, "None" first, as the
    pack's list goes from light to demanding.
  - **Ready to play:** the choices at a glance, applied with ✔.

  Texts in `config/vanilla-finest-helper/setup/` (English and Hungarian labels in the jar). The welcome text
  (`welcome.md`) and its links (`welcome.links`) are the modpack's own, kept there; the jar has neither, and
  without a text the Welcome page says which file to create. Key names in the texts follow the player's
  bindings, a combination written once and short with Multi Key Bindings ("Ctrl + F12"); `{a:<key binding
  id>}` gives the Hungarian article for the key's name ("a Home", "az Insert", "az F7").
  On 26.2, 26.1.2, 1.21.11 and 1.21.1 the folder picker is LWJGL's tinyfd; before 26.2 there is no graphics
  API to choose (a greyed-out "Graphics API: OpenGL" button) and Vulkan is never reported. On 1.21.11 (Voxy
  0.2.16) Voxy is switched off through its older renderer interface; 1.21.1 has no Voxy, and Screenshot
  Gallery 1.2 there has no folder setting, so that row is not shown.
- **Languages on the first start (with Language Reload):** the second language is the language of the
  computer's keyboard: the first layout that is not English, read from Windows' layout list, macOS's input
  sources or the Linux XKB layout. Without one it is the computer's own language. Menus stay in the first
  language (English in the packs). The Welcome page says why the language was added.
- **Shortcut in the modpack's folder:** when a folder is moved out of the modpack, a shortcut to the new
  place is left in the mod's own folder in the modpack ("Screenshots (opens the folder)"; .url on Windows,
  .webloc on macOS, .desktop on Linux). It is a file, not a folder link, so removing the modpack never
  deletes anything at the new place. It is kept up to date at start-up, when the setup screen applies its
  folders and when a folder mod's settings screen closes; it is replaced or removed when the folder changes
  again.
- **Icon row fitted to the menu** (title and pause screens): with eight icons the row is stretched between
  the left and right edges of the buttons above and below it, four icons over each half-width button, so
  the middle gap is the gap between those buttons. With any other number the row is centred and every gap
  is the gap between the half-width buttons (4 pixels on the title screen, 8 on the pause screen). While
  Flashback is recording, its pause button stays where Flashback puts it: only buttons standing side by side
  with the row count as part of it.
- **Shader Folder tooltips (all versions):** Iris Shader Folder's one-language tooltip texts are shown in
  the game's language from `"shader.tooltips"` in the helper's `<lang>.json` (English text → translation),
  in Iris's shader list and on the setup screen. A pack with a tooltip rule shows only that tooltip, without
  the pack's own description above it (packs without a rule keep theirs).
  A written `\n` in a tooltip rule is a line break, and untranslated texts are translated line by line.
- **Packed Packs profile descriptions (all versions):** resource and data pack profile descriptions are
  shown in the game's language, line by line, from `"profile.descriptions"` in the helper's `<lang>.json`
  (in Packed Packs' profile list and on the setup screen). The profile files keep the English text.
- **GUI scale (all versions):** an automatic GUI scale from the window's width (`guiscale.rules`,
  `guiscale.mode` in `config/vanilla-finest-helper.properties`; 640×360 GUI pixels on 16:9 screens). Off
  while GUI Scaler is installed; the setup screen's slider then switches GUI Scaler's own setting.
- **Folders (all versions):** where Flashback saves and lists replays (without Flashback Settings; the
  helper redirects `Flashback.getReplayFolder`) and where Axiom keeps blueprints (Axiom's own
  `blueprint.customPath` setting in `config/axiom/axiom.json`, which the helper writes). Empty means the
  mod's own folder in the instance. No settings screen of its own and no Mod Menu or Cloth Config
  dependency: the setup screen's Home Folders page sets these folders.
- **Home folders (all versions), off by default:** with `homefolders.enabled=true` in
  `config/vanilla-finest-helper.properties`, the first start of an instance points Screenshot Gallery
  (2.x), Litematica, Flashback (Flashback Settings, or the Folders setting) and Axiom at the shared
  Minecraft folder (`.minecraft`, found like One World Folder finds it). It runs once per instance and
  keeps a folder the player already chose.
- **Flashback 0.50.0** (26.3): checked and accepted by the Flashback module (replay folder).
- **Axiom 6.2:** recognised by the Folders module, so its blueprint folder shows up on the setup screen (the
  setting it writes is unchanged in 6.2.0).
- **Data packs of other pack versions (all versions):** a world made with another version of the modpack opens even
  when it holds a data pack that only that version has and that does not load here. The files listed in
  `config/vanilla-finest-helper/retired-datapacks.txt` are moved out of the world's `datapacks` folder into
  `datapacks-moved-by-vanilla-finest` before the world loads.
- **Settings icon on the older title screens** (Accessibility next to Quit Game, as in the 26.1.2 and 1.21.11
  packs): the icon stands above the Accessibility icon, beside the button over that row (in the packs: next to
  Gallery), so it does not collide with Skin Shuffle's button. When that place is taken, it goes right of
  Accessibility.
- **Packed Packs 2.4.x and 2.5.x:** profile descriptions are translated; profiles that Packed Packs 2.5 marks as
  archived are not offered on the Look page.
