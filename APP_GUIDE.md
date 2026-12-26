# Vellum App Guide

This guide explains what every file in the project does, in a simple order:
**MAIN -> SUB-MAIN**, and lists the problems found in the app (fixed and still known).

---

## 1. MAIN (App Entry, Build, Android Setup)

| File | What it does |
|---|---|
| `settings.gradle.kts` | Gradle settings: project name and module inclusion (`:app`). |
| `build.gradle.kts` | Top-level Gradle build file; declares plugins for all modules. |
| `gradle.properties` | Gradle JVM and Android build settings. |
| `gradlew` | Gradle wrapper script used to run builds on Linux/macOS. |
| `gradle/wrapper/gradle-wrapper.properties` | Gradle wrapper version/config. |
| `gradle/wrapper/gradle-wrapper.jar` | Gradle wrapper executable JAR. |
| `gradle/libs.versions.toml` | Central dependency and plugin version catalog. |
| `.env.example` | Example environment configuration template. |
| `.gitignore` | Git ignore rules for the project root. |
| `metadata.json` | Project/app metadata. |
| `DESIGN_APP.md` | Design notes for the Android app. |
| `DESIGN_WEBVIEW.md` | Design notes for the in-app browser/library WebView. |
| `.github/actions/setup-android-env/action.yml` | GitHub Action that prepares the Android build environment. |
| `.github/workflows/android-ci.yml` | CI workflow for Android checks/builds. |
| `.github/workflows/release.yml` | Release workflow. |
| `app/build.gradle.kts` | App module config: Android SDK, Compose, dependencies, build types. |
| `app/proguard-rules.pro` | ProGuard/R8 keep rules for release builds. |
| `app/.gitignore` | App-module ignore rules. |
| `app/src/main/AndroidManifest.xml` | Android manifest: app entry activity, permissions, providers. |
| `app/src/main/java/com/example/MainActivity.kt` | Main Android activity and app navigation. Creates database, repository, view models, and settings; handles Workspace, Editor, and Settings screens; handles sharing/importing/backups and voice permissions; switches between landscape and portrait layouts. |

---

## 2. SUB-MAIN A: Core (Data, Settings, VLM/3D Packaging)

### 2.1 Core Database (`core/database`)
Room database: folders, documents, pages, custom templates, and JSON/type conversion.

| File | What it does |
|---|---|
| `CustomTemplateEntity.kt` | Room entity for saved custom page templates. |
| `CustomTemplateDao.kt` | Database queries for custom templates. |
| `DocumentEntity.kt` | Room entity for notebook documents (title, folder, metadata, etc.). |
| `DocumentDao.kt` | Queries and updates for documents. |
| `FolderEntity.kt` | Room entity for folders. |
| `FolderDao.kt` | Queries and updates for folders. |
| `PageEntity.kt` | Room entity for individual notebook pages and stored page data. |
| `PageDao.kt` | Queries and updates for pages. |
| `VellumDatabase.kt` | Main Room database class, tables, migrations, and singleton setup. |
| `VellumTypeConverters.kt` | Converts complex values (enums/lists/etc.) to and from Room-compatible types. |

### 2.2 Core Settings (`core/settings`)

| File | What it does |
|---|---|
| `VellumSettings.kt` | App-level preferences (theme, layout, toolbar config, per-tool settings storage). |
| `ToolSettings.kt` | Tool and pen definitions: `TipShape` (round/chisel/tapered), `PerToolSettings` (size, opacity, stabilization, pressure sensitivity, nib angle, tip shape, color presets), `ToolbarToolId`, toolbar order/visibility, and encode/decode of saved settings. |

### 2.3 Core VLM / 3D (`core/vlm`)
Vellum package (VLM) models, page serialization, and 3D GLB assets/thumbnails.

| File | What it does |
|---|---|
| `VlmModels.kt` | Data models for VLM pages and strokes: pen styles (fountain, ballpoint, brush, pencil, calligraphy, magic, highlighter, marker, dashed, dotted), `VlmStroke`, `VlmStrokePoint`, and page/document JSON models. |
| `VlmPackageManager.kt` | Reads/writes VLM package/page files; serializes and parses strokes including points, pressure/tilt, color, width, pen style, nib angle, opacity, tip shape, groups, and audio refs. |
| `GlbMeshLoader.kt` | Loads and parses GLB 3D mesh data for 3D sticker/object content. |
| `VlmThumbnailRenderer.kt` | Renders notebook/page thumbnails using the ink engine into 480x552 bitmaps. |

---

## 3. SUB-MAIN B: Editor (Ink Engine, ViewModel, Editor UI)

### 3.1 Editor Engine (`feature/editor/engine`)

| File | What it does |
|---|---|
| `InkEngine.kt` | The drawing engine. Contains: input smoothing/stabilization (`AdaptiveStrokeFilter`, one-euro filter), tip prediction, smooth sample building, variable-width and calligraphy/chisel ribbon paths, bristle streak paths, textured paper/pencil/brush caches, and realistic rendering for each pen style (`drawStrokeToAndroidCanvas`). Also contains stroke bounds, shape recognition/presets, snapping, lasso helpers, and styled page template drawing. |
| `SpatialInkCache.kt` | Page tile bitmap cache (`PageZoneCache`) for fast redraw of many strokes, plus `LiveInkController` for the active draft stroke, predicted tip, lasso, tape, magic strokes, and draft style/color/width/opacity/nib angle/tip shape.

### 3.2 Editor ViewModel (`feature/editor/viewmodel`)

| File | What it does |
|---|---|
| `NoteEditorViewModel.kt` | Editor state and actions: active tool, active pen style, per-style settings, stroke begin/move/end, pressure filtering, shape recognition, lasso/tape/magic/eraser actions, page/layer management, text/image/audio actions, undo/redo, and saving. |

### 3.3 Editor UI (`feature/editor/ui`)

| File | What it does |
|---|---|
| `NoteCanvasScreen.kt` | Main note editor screen: page canvas, toolbar rack, gesture handling (draw, pinch, pan, long press, palm rejection), pen selection, layers, and editor chrome. |
| `NotePageSheetContent.kt` | Draws the page surface: cached strokes, live draft preview using `LiveInkController`, predicted tip, magic fade, tape, lasso and selection overlays. |
| `EditorIconsAndPens.kt` | Custom illustrated tool/pen icons and labels for fountain, ballpoint, brush, pencil, calligraphy, magic, highlighter, marker, dashed, dotted, eraser; toolbar customization dialog. |
| `ToolSettingsPopover.kt` | Pen/tool settings popover with a live preview drawn by the real ink engine; sliders for size, opacity, stabilization, pressure feel, nib angle, tip shape chips, and color presets. |
| `EditorSheets.kt` | Editor modal sheets/dialogs (page templates, layers, export/options, etc.). |
| `ColorGradientPickerPopover.kt` | Color gradient picker popover for choosing ink colors. |
| `RulerOverlay.kt` | On-canvas ruler overlay and ruler drawing/snapping helper UI. |
| `ImageCropDialog.kt` | Dialog for cropping/positioning inserted images. |
| `GlbCanvasRenderer.kt` | Renders 3D GLB objects placed on the canvas. |
| `InAppBrowserOverlay.kt` | In-app browser overlay UI for web links. |
| `InlineAudioCard.kt` | Inline audio recording/playback card attached to notes. |

---

## 4. SUB-MAIN C: Library (Folders, Files, Browser WebView)

| File | What it does |
|---|---|
| `feature/library/data/LibraryRepository.kt` | Repository over Room + local storage: folders, documents, pages, import/export, thumbnails, and saving notes. |
| `feature/library/data/LibraryWebCacheManager.kt` | Caches WebView/library browser HTML and assets and handles cache invalidation. |
| `feature/library/model/LibraryUiState.kt` | UI state models for the library (folders, files, selection, dialogs, etc.). |
| `feature/library/viewmodel/LibraryViewModel.kt` | Library state and actions: load folders/files, create/rename/move/delete, sort, search, open notes, and browser payload updates. |

---

## 5. SUB-MAIN D: Shared UI (Components, Screens, Theme)

### 5.1 Components (`ui/components`)

| File | What it does |
|---|---|
| `DocumentPageArtwork.kt` | Draws document/page cover artwork and page previews. |
| `FilesTableCard.kt` | Card/table layout for file entries. |
| `FloatingIslandSurface.kt` | Floating island-style surface container. |
| `FloatingItemOptionsPopover.kt` | Popover menu for item options (rename, move, delete, etc.). |
| `FluidVoiceWaveform.kt` | Animated voice/audio waveform. |
| `FrostedFloatingWindow.kt` | Frosted-glass style floating panel. |
| `KnowledgeBaseSidebar.kt` | Sidebar for knowledge base / navigation. |
| `LargeFileCoverCard.kt` | Large cover card for a file/notebook. |
| `LayeredFolderCard.kt` | Stacked/layered folder card UI. |
| `VellumBrandAndBadges.kt` | Brand mark and badge components. |
| `VellumLaunchOverlay.kt` | Launch/splash overlay animation. |
| `VellumLibraryWebViewPane.kt` | Hosts the WebView for the library browser and manages bridge/cache. |
| `VellumMotionText.kt` | Animated/motion text component. |
| `VellumSheets.kt` | Shared modal sheets/bottom sheets. |
| `VoiceNoteSheets.kt` | Voice recording and voice note sheets. |
| `WorkspaceChromeControls.kt` | Workspace top/bottom chrome controls. |
| `WorkspaceMainCanvas.kt` | Main workspace composition: folders/files/library canvas and interactions. |

### 5.2 Screens (`ui/screens`)

| File | What it does |
|---|---|
| `Portrait9x16Screen.kt` | Portrait phone layout for the workspace/library. |
| `Landscape16x9Screen.kt` | Landscape tablet/phone layout. |
| `SettingsScreen.kt` | Settings UI: appearance, toolbar customization, defaults, backups/about. |

### 5.3 Theme (`ui/theme`)

| File | What it does |
|---|---|
| `Color.kt` | Color palette values. |
| `Theme.kt` | Compose theme, light/dark handling. |
| `Type.kt` | Typography/font definitions. |

---

## 6. Web Library Browser Assets (`app/src/main/assets/vellum_browser`)

| File | What it does |
|---|---|
| `index.html` | DOM structure for the WebView library browser (folders, files, banners, popovers). |
| `app.js` | Browser interaction logic: rendering snapshots, touch/drag/long-press, folder/note actions, drag/drop, bridge calls. |
| `styles.css` | Browser styling: fonts, light/AMOLED themes, cards, layout, animations. |

---

## 7. Resources (`app/src/main/res`)

| File / Group | What it does |
|---|---|
| `drawable/ic_launcher_background.xml` | Adaptive launcher background. |
| `drawable/ic_launcher_foreground.xml` | Adaptive launcher foreground. |
| `drawable/vellum_launcher_icon_1797564434387.jpg` | Legacy launcher icon image. |
| `font/commissioner.ttf` | Commissioner font family. |
| `font/crimson_pro.ttf` | Crimson Pro serif font. |
| `font/fraunces.ttf` | Fraunces display serif font. |
| `font/jetbrains_mono.ttf` | JetBrains Mono font. |
| `font/playfair_display.ttf` | Playfair Display font. |
| `font/plus_jakarta_sans.ttf` | Plus Jakarta Sans font. |
| `font/spline_sans_mono.ttf` | Spline Sans Mono font. |
| `mipmap-anydpi-v26/ic_launcher.xml` | Adaptive launcher icon definition. |
| `mipmap-anydpi-v26/ic_launcher_round.xml` | Round adaptive launcher icon definition. |
| `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png` | Launcher icon bitmaps for each screen density. |
| `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_round.png` | Round launcher icon bitmaps for each screen density. |
| `values/colors.xml` | Color resource values. |
| `values/strings.xml` | App name and string resources. |
| `values/themes.xml` | Android XML theme (window/splash base). |
| `xml/backup_rules.xml` | Android backup rules for older API levels. |
| `xml/data_extraction_rules.xml` | Android 12+ backup/data extraction rules. |
| `xml/file_paths.xml` | FileProvider paths for sharing/exporting files. |

---

## 8. Tests

| File | What it does |
|---|---|
| `app/src/test/java/com/example/ExampleUnitTest.kt` | Basic JVM unit test. |
| `app/src/test/java/com/example/ExampleRobolectricTest.kt` | Basic Robolectric test. |
| `app/src/test/java/com/example/LibraryWebCacheManagerTest.kt` | Unit tests for the library WebView cache manager. |
| `app/src/test/resources/robolectric.properties` | Robolectric configuration. |
| `app/src/androidTest/java/com/example/ExampleInstrumentedTest.kt` | Basic on-device instrumented test. |

---

## 9. Design / Handoff Assets (`public/assets/aistudio`)

This folder holds reference/design material, not runtime app code:

| File / Group | What it does |
|---|---|
| `design_app_*.md`, `design_webview_*.md` | Design handoff copies for the app and WebView. |
| `vellum_google_ai_studio_handoff_motion_spec_*.md` | Motion specification handoff documents. |
| `app_*.js`, `styles_*.css` | Design reference versions of browser assets. |
| `drawing-engine-studio_*.html` | Drawing-engine design/reference demo. |
| `vellum_webview_browser_pane_*.html` | WebView browser pane mockups (light/AMOLED). |
| `vellum_files_*.png`, `vellum_folders_*.png`, `original-*.png`, `still-*.png`, `*_d947e425.png`, `*_a29877ac.png` | UI mockups and reference images. |
| `Screenshot_*.jpg` | Reference screenshots (Chrome/Brave/Freenote/Vellum). |

---

## 10. Problems Found in the App

### Fixed

1. **Brushes felt synthetic and not like real pens**
   - The pen renderer was very basic: ballpoint was a plain line, marker was a flat line, brush was a simple translucent overlay, and pressure/velocity behavior was minimal.
   - Reworked the ink engine so each tool has distinct behavior:
     - **Fountain**: variable pressure/velocity ribbon, tapered entry/exit, inner feed/core stroke.
     - **Calligraphy**: proper chisel/nib-angle ribbon, plus rounded/tapered variants.
     - **Brush**: feathered outer edge, body wash, core, multiple bristle streaks, pressure/velocity behavior.
     - **Ballpoint**: smoother precise line with subtle pressure/taper.
     - **Pencil**: textured grain dabs, variable core, tip/velocity fade and tilt shading when tilt data exists.
     - **Highlighter / Marker**: flat-opacity composite passes with proper nib/tip geometry.
     - **Dashed / Dotted**: kept and made selectable.
     - **Magic**: multi-pass glow effect.
2. **Tip shape setting was ignored**
   - `TipShape` (round/chisel/tapered) was saved in settings but not stored on strokes or used by the renderer.
   - Added `tipShape` to `VlmStroke`, VLM JSON serialization/parsing, live draft state, and editor stroke creation. The engine now uses it for nib/taper shapes.
3. **Pen settings preview did not match the real pen**
   - Replaced the simple oval/line preview with a real engine-rendered S-curve using the current tool settings.
4. **Dashed and dotted pens were hidden**
   - They existed in models/rendering but not in the selectable toolbar IDs/icons.
   - Added toolbar entries and illustrated icons and mapped them in the editor.
5. **Live predicted tip caused a width jump**
   - Tip prediction hardcoded pressure `0.8`.
   - Now uses the last smoothed pressure, so the live stroke width stays stable.
6. **Drawing/thumbnail thread-safety issues**
   - Shared Android `Paint` objects, paper/pencil caches, and the scratch bitmap/canvas could be used from both UI and thumbnail rendering threads.
   - Made caches synchronized and moved paints/scratch buffers to per-thread storage.
7. **Coalesced pointer pressure bug (partially addressed)**
   - The first fix tried to use each historical sample's pressure/type, but Compose UI 1.7's `HistoricalChange` only exposes `uptimeMillis` and `position`.
   - Kept compatible behavior with a clear comment. Historical samples currently reuse the enclosing event's pressure/type.

### Known Limitations

1. **Keyboard shortcuts are advertised but not wired**
   - Pen tooltips show shortcut hints (F, B, R, P, C, M, H, K), but there is no keyboard shortcut handler in the editor yet.
2. **Stylus tilt is not supplied by Compose pointer events**
   - The ink engine and stroke model support `tiltX`/`tiltY` (and pencil tilt shading uses them), but `NoteCanvasScreen` passes no tilt values, so tilt stays at 0 on device. Pencil shading therefore mostly shows flat/default behavior until tilt input is bridged.
3. **Historical pointer samples lack pressure/type in current Compose version**
   - Coalesced move events reuse the current event pressure and stylus type. Fast strokes may show less pressure variation between reported samples.
4. **No local build/test verification possible in this environment**
   - This workspace has no Android SDK/Gradle build toolchain, so changes were verified by manual code review and `git diff --check` only. Run an Android build/test before release.
