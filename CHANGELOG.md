# Changelog

## Unreleased

- **Welcome page:** one more pixel between paragraphs and between list items. The setup window also grows for
  the welcome text when the screen has room, like for the other pages.
- **Home Folders, English:** the preset tooltips showed "{Files}" instead of the list of files (the check only
  looked for the lower-case placeholder).
- **Welcome text:** a line that starts with `{mod:id}` (also after "- " or "> ") is shown only when that mod is
  loaded, e.g. `- {mod:picturemode} Picture Mode doesn't work…` only in the edition that has Picture Mode.
  `{mod:a|b}` shows it when one of them is loaded.
- **Look page: preview pictures.** The picture for the chosen style and shader is shown from
  `config/vanilla-finest-helper/setup/previews.zip` (made with Helper Preview Maker; the pack downloads it). Shaders
  are matched by name without version numbers, so the pictures still fit after a shader update. The picture is
  scaled to the screen's real pixels with a smooth filter. Without the zip, or for a style or shader that has no
  picture, the placeholder stays.

## 1.0.4

- **Home Folders page:** "Good to know" is a bulleted list, like the news box on the welcome page. The folder
  path under the preset buttons is gone (each folder's path is shown in its row below).

## 1.0.3

- **Welcome page:** the text next to the Languages button (the menu language and the languages inventory search
  uses) shows again; the page drew only the welcome text.
- **Key names in the setup texts** with Multi Key Bindings: a combination is written once and short ("Ctrl + F12";
  it showed "Left Control + Left Control + F12").
- **Setup window size:** when the screen has room, the window grows so that the Basic Settings, Home Folders
  and Ready pages fit without scrolling. Every page gets the same height, so the ◀ ▶ buttons stay in place.
- **Basic Settings texts:** shorter. "You can open it any time in the game with Home" moved from the keyboard
  map text to the Keyboard Map button's tooltip, and the Graphics text is shorter.
- **Home Folders texts:** the preset tooltips name the files that go there, only for the installed mods
  ("Screenshots, Litematica schematics, Flashback replays and Axiom blueprints are saved in…"). "Good to know"
  is shorter; "files already saved are not moved" is now the Change… button's tooltip.

## 1.0.2

- **Setup screen:** page names in yellow bold ("Welcome to Vanilla Finest!", "Basic Settings", "Home
  Folders", "Visual Style and Shaders", "Ready to play"); the last page's ✔ button is green.
- **Folders page:** clearer texts. The preset tooltips say where the files go and whether they stay when
  the modpack is removed; "Good to know" explains why the Minecraft, Desktop or Documents folder is the
  safer choice, that each folder can be set below, and (with One World Folder) how to keep worlds in the
  launcher's folder.
- **Shortcut in the modpack's folder:** when a folder is moved out of the modpack, a shortcut to the new
  place is left in the mod's own folder in the modpack ("Screenshots (opens the folder)"; .url on Windows,
  .webloc on macOS, .desktop on Linux). It is a file, not a folder link, so removing the modpack never
  deletes anything at the new place. It is replaced or removed when the folder changes again.
- **Settings page:** "Sound & Controls": Master Volume | Music & Sounds… (Minecraft's full sound screen),
  then a short text about the keyboard map (every key binding of the game and the mods, and the key that
  opens it in game), then Mouse Sensitivity | Keyboard Map… (without Keycaps: Key Bindings…). In
  "Graphics" the hint comes before the buttons. Rows are 4 pixels apart as in Minecraft's menus, and each
  box's content is centred in it (before, extra height was shared out between the rows). GUI Scale hint:
  "drag it to the far left for Automatic, otherwise it is set to a fixed size". New text placeholder
  {a:<key binding id>}: the Hungarian article for the key's name ("a Home", "az Insert", "az F7").
- **Welcome page, Languages:** the text next to the button is the one the Settings page had: the menu
  language, the other languages inventory search uses, and "stone" in each of them as the example
  ("Menus and texts use English, the language on top of the list. Inventory search also in Hungarian
  ("Stone", "Kő")."). The sentence about a language added from the keyboard or the computer's language
  now comes after it.
- **Icon row fitted to the menu** (title and pause screens): with eight icons the row is stretched between
  the left and right edges of the buttons above and below it, four icons over each half-width button, so
  the middle gap is the gap between those buttons. With any other number the row is centred and every gap
  is the gap between the half-width buttons (4 pixels on the title screen, 8 on the pause screen): an even
  number of icons lines up with the inner edges of those buttons, an odd number has one icon in the middle.
- **Settings icon and Flashback:** while Flashback is recording, its pause button stands beside the pause
  menu at the height of the icon row. The helper took it for part of that row when it put its own icon in
  and centred the row, which pushed the row to the left and moved Flashback's button. Only buttons standing
  side by side with the row count as the row now.

## 1.0.1

- **Second language from the keyboard:** on an instance's first start (with Language Reload) the second
  language is the language of the computer's keyboard: the first layout that is not English, read from
  Windows' layout list, macOS's input sources or the Linux XKB layout. Without one it is the computer's own
  language, as before. Menus stay in the first language (English in the packs).
- **Welcome page:** the pack's links are a line of text links at the end of the welcome text (they were
  buttons under it). The **Languages…** button is at the bottom of this page now, with the chosen languages
  next to it and how to switch the menus: move a language to the top of the list. When a language was added
  on the first start, it says why (keyboard or computer language).
- **Settings page:** a **Master Volume** slider (Minecraft's own) in place of the Languages button; the
  section is "Sound & Controls".

## 1.0.0

First version as the players' side of the Vanilla Finest modpacks. The earlier helper builds (never
published) also held the fixes for the packs' mods; those moved to Vanilla Finest Fixes.

- **Setup screen (all versions):** one screen for everything the player sets, in five steps: Welcome
  (Markdown text with the current key names, links), Settings (languages with Language Reload, mouse
  sensitivity, key bindings and the Multi Key Bindings profile, Keyboard Map with Keycaps, graphics API,
  Voxy on/off, GUI scale, render distance), Folders (Modpack / Minecraft / Desktop / Documents, or one
  folder at a time, written into each mod's own setting), Look (Packed Packs profile and shaders, with
  their descriptions as tooltips; preview pictures later) and Ready to play. Drawn like Options from the
  title screen (panorama, blur, the Minecraft logo, a fixed 430×262 panel) with Minecraft's own widgets,
  font and tooltips. Opens on the first start, from a settings icon on the title and pause screens, and
  from Mod Menu's Configure button. Texts in `config/vanilla-finest-helper/setup/` (English and
  Hungarian labels in the jar). The welcome text (`welcome.md`) and its link buttons (`welcome.links`) are the
  modpack's own, kept there; the jar has neither, and without a text the Welcome page says which file to
  create. The computer's language is added as a second language on the first start.
  The Look page lists every shader pack (it showed only the active one: Shader Folder's filter answer was
  read the wrong way round), with "None" first, as the pack's list goes from light to demanding.
  When a folder is kept outside the instance, a shortcut to it (and a `.txt` with the path) is written where
  the files would normally be, kept up to date at start-up, when the setup screen applies its folders and
  when a folder mod's settings screen closes.
  On 26.2, 26.1.2, 1.21.11 and 1.21.1 the folder picker is LWJGL's tinyfd; before 26.2 there is no graphics
  API to choose (a greyed-out "Graphics API: OpenGL" button) and Vulkan is never reported. On 1.21.11 (Voxy
  0.2.16) Voxy is switched off through its older renderer interface; 1.21.1 has no Voxy, and Screenshot
  Gallery 1.2 there has no folder setting, so that row is not shown.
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
  dependency: the setup screen (not built yet) will set these folders, and Mod Menu's Configure button
  will open it.
- **Home folders (all versions), off by default:** with `homefolders.enabled=true` in
  `config/vanilla-finest-helper.properties`, the first start of an instance points Screenshot Gallery
  (2.x), Litematica, Flashback (Flashback Settings, or the Folders setting) and Axiom at the shared
  Minecraft folder (`.minecraft`, found like One World Folder finds it). It runs once per instance and
  keeps a folder the player already chose.
- **Flashback 0.50.0** (26.3): checked and accepted by the Flashback module (replay folder).
