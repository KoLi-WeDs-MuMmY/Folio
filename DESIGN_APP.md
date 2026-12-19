# Vellum — Native Android App Design Spec (`DESIGN_APP.md`)

> Scope: All native Jetpack Compose screens, floating islands, sidebar tree, launch overlay, popovers, bottom sheets, and Settings pages.
> Companion file: `DESIGN_WEBVIEW.md` covers the embedded offline WebView folder & file browser pane.
> Edit any section below and send it back to update the app UI/UX.

---

## 1. Design Philosophy & Shell Architecture

- **Sole Workspace Entry**: No bottom navigation dock and no navigation rail. The Library workspace is the single home screen (`AppRoute.Workspace`).
- **Routes**:
  - `AppRoute.Workspace` — Top Bar Island + collapsible Sidebar Island (landscape) / slide-over Drawer (portrait) + Main Library Island (hosting the WebView).
  - `AppRoute.Editor(documentId)` — Full-screen Note Canvas (`NoteCanvasScreen` + `GlbCanvasRenderer`).
  - `AppRoute.Settings` — Full-screen 3-level drill-down preferences experience (`Hub → Category → Detail`).
- **Floating 3D Islands**: Detached rounded containers sitting over a pure backdrop (`#000000` in AMOLED, `#EEF1F5` in Light) with theme-specific vertical gradients, specular top highlight bars, inner edge rings, and multi-layer elevation shadows.
- **No `AlertDialog`**:
  - Long-press actions on folders/files open a **side-anchored floating popover** (`FloatingItemOptionsPopover`).
  - Creation (`+ New Note / Folder`) and destructive confirmation (`Empty Trash`) use **bottom-anchored `ModalBottomSheet`s** (`VellumSheets.kt`).
- **Accessibility & Touch Targets**: Minimum `48.dp × 48.dp` touch target on all interactive controls, meaningful `contentDescription` strings, and `testTag` attributes on primary interactive elements.

---

## 2. Color Tokens (`ui/theme/Color.kt` & `Theme.kt`)

### 2.1 Core Surfaces — AMOLED Dark (Default)
| Token | Hex / Value | Usage |
| :--- | :--- | :--- |
| `rootBackdrop` / `AmoledPureBlack` | `#000000` | Root window background behind all islands |
| `islandTop` | `#14161B` (top highlight `#161920`) | Upper gradient stop for detached islands |
| `islandBottom` | `#0B0C0F` | Lower gradient stop for detached islands |
| `bottomSheetSurface` / `StitchSurfaceDark` | `#0F1115` | `ModalBottomSheet` container |
| `cardSurface` / `DarkCardSurface` | `#1A1D24` | Action rows, cards, setting blocks |
| `recessedWell` / `DarkInputSurface` | `#111318` | Search bar well, segmented control track, storage bar track |
| `cardBorder` / `DarkCardBorder` | `#22262E` | Subtle hairline borders & sidebar tree connectors |
| `selectedRowSurface` / `DarkSelectedRow` | `#1A1D24` | Active folder/bucket row in sidebar, active choice tiles |
| `primaryInk` | `#F5F5F7` | Primary headings, labels, active text |
| `secondaryInk` | `#9A9FA8` | Subtitles, inactive icons, secondary labels |
| `mutedInk` | `#646973` | Placeholders, subtle counts, breadcrumbs |
| `errorRed` | `#DE3730` | Trash icons, destructive actions |
| `shadowColor` | `Black @ 90%–96%` | Island ambient/spot shadow |
| `specularTop` / `specularBottom` | `White @ 16%` / `White @ 3%` | 3D top lip and bottom edge falloff |

### 2.2 Core Surfaces — Cool Slate Light (`#EEF1F5`)
| Token | Hex / Value | Usage |
| :--- | :--- | :--- |
| `rootBackdrop` / `LightPureBackdrop` | `#EEF1F5` | Root window background behind islands |
| `islandTop` / `LightIslandTop` | `#FFFFFF` | Upper gradient stop for islands |
| `islandBottom` / `LightIslandBottom` | `#F6F8FB` | Lower gradient stop for islands |
| `bottomSheetSurface` / `cardSurface` | `#FFFFFF` | Bottom sheets, cards, action rows |
| `recessedWell` / `LightInputSurface` | `#E5EAF1` | Search bar well, segmented control track |
| `cardBorder` / `LightCardBorder` | `#DCE2EA` | Hairline borders |
| `selectedRowSurface` / `LightSelectedRow` | `#E8EEF5` | Active row/tile highlight |
| `treeConnector` | `#D2DAE4` | Sidebar hierarchy rail & curve connectors |
| `primaryInk` | `#111318` | Primary text & headings |
| `secondaryInk` | `#4B5563` | Secondary text & icons |
| `mutedInk` | `#6B7280` | Hints, metadata, inactive counters |
| `errorRed` | `#C82822` | Trash & destructive actions |
| `shadowColor` | `#0F172A @ 14%–22%` | Soft ambient slate elevation shadows |
| `specularTop` / `specularBottom` | `White @ 96%` / `#0F172A @ 9%` | White top bevel & soft bottom lip |

### 2.3 Editorial Accent Presets (`AccentPreset`)
| Preset | Primary Hex | Dark Active | Dark Chip Bg | Light Chip Bg | On-Chip (Dark / Light) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Sage** (default) | `#5B7E6C` | `#7EB396` | `#2C4D3E @ 55%` | `#E2EFE8` | `#D3FAE4` / `#1C382B` |
| **Slate Blue** | `#4A6B8A` (`#4C6478` preset hex) | `#7BA6D4` | `#213447 @ 65%` | `#EAF1F8` | `#BAE6FD` / `#1E3A5F` |
| **Warm Ochre** | `#8C6B43` (`#A68449` preset hex) | `#D99B52` | `#45301C @ 65%` | `#F3E9DC` | `#F5E6D3` / `#543B1B` |
| **Terracotta** | `#B06756` | `#C87B69` | `#2D1E1A @ 72%` | `#F2E0DC` | `#FCA5A5` / `#7F1D1D` |

---

## 3. Typography (`ui/theme/Type.kt`)

All fonts are bundled locally in `app/src/main/res/font/`:
- **Display / Editorial Serif**: `Crimson Pro` (`EditorialSerifFamily`) — Sheet titles, Settings headers, Popover headers, brand name.
- **UI Sans**: `Commissioner` (`VellumSansFamily`) — Headings, body copy, labels, sidebar rows.
- **Monospace**: `Spline Sans Mono` (`VellumMonoFamily`) — Counters, breadcrumbs, version pills, size/storage labels.
- **Launch Wordmark Only**: `Fraunces` (`LaunchWordmarkFamily`) — SemiBold, `40.sp`, `-0.5.sp` tracking during the launch animation.

| Style | Family | Weight | Size / Line Height | Tracking |
| :--- | :--- | :--- | :--- | :--- |
| `displayLarge` | Crimson Pro | SemiBold | `36.sp / 42.sp` | `-0.5.sp` |
| `displaySmall` | Crimson Pro | SemiBold | `28.sp / 34.sp` | `-0.25.sp` |
| `headlineLarge` | Commissioner | SemiBold | `24.sp / 30.sp` | `-0.2.sp` |
| `headlineSmall` | Crimson Pro | SemiBold | `20.sp / 26.sp` | `-0.2.sp` |
| `headlineMedium` | Commissioner | SemiBold | `18.sp / 24.sp` | `-0.1.sp` |
| `titleLarge` | Commissioner | SemiBold | `17.sp / 22.sp` | `-0.1.sp` |
| `titleMedium` | Commissioner | SemiBold | `15.sp / 20.sp` | `0.sp` |
| `titleSmall` | Commissioner | SemiBold | `13.5.sp / 18.sp` | `0.sp` |
| `bodyLarge` | Commissioner | Normal | `15.sp / 22.sp` | `0.1.sp` |
| `bodyMedium` | Commissioner | Normal | `14.sp / 20.sp` | `0.1.sp` |
| `bodySmall` | Commissioner | Normal | `12.sp / 16.sp` | `0.2.sp` |
| `labelLarge` | Commissioner | SemiBold | `13.sp / 18.sp` | `0.1.sp` |
| `labelMedium` | Spline Sans Mono | Medium | `12.sp / 16.sp` | `0.2.sp` |
| `labelSmall` | Spline Sans Mono | Medium | `11.sp / 14.sp` | `0.4.sp` |

---

## 4. Floating 3D Island Component (`FloatingIslandSurface.kt`)

- **Corner Radius**: Default `24.dp` (`26.dp` on workspace top bar, sidebar & main library islands; `22.dp` on Settings cards & floating options popover; `20.dp` on Settings sub-option cards).
- **Elevation**: AMOLED `16–20.dp` (Top Bar `18.dp`, Sidebar `18.dp`, Main Canvas `20.dp`); Light adds `+2.dp` for softer daylight lift.
- **Border Brush**: Vertical gradient `1.dp`:
  - AMOLED: `White@22% → White@6% → White@2%`
  - Light: `White@100% → #D5DCE6@65% → #CBD5E1@92%`
- **Inner Edge Ring**: `1.dp` inset stroke simulating panel thickness (AMOLED top `White@8%`, bottom `Black@35%`; Light top `White@90%`, bottom `#0F172A@5%`).
- **Top Specular Catch-Light**: `1.25.dp` horizontal gradient line at `y = 1.25.dp` (`Transparent → White@22% (Dark) / 95% (Light) → Transparent`).

---

## 5. Responsive Workspace Layouts

### 5.1 Landscape (`maxWidth >= 600.dp && maxWidth > maxHeight`)
- Outer padding & gap between islands: `14.dp`, respecting `WindowInsets.safeDrawing`.
- **Top Bar Island**: `fillMaxWidth`, height `60.dp`, corner `26.dp`.
  - Left: Sidebar toggle icon (`48.dp` target) + `FolderBreadcrumbDropdown` (`16.5.sp` SemiBold + chevron).
  - Right: Theme toggle icon (Light/Dark) + primary `+ New Note` pill (`RoundedCornerShape(14.dp)`, `sageAccent` fill, `#F5F5F7` ink).
- **Body Row**:
  - Collapsible **Sidebar Island**: width `278.dp`, `fillMaxHeight`, animated slot width spring (`NoBouncy`, `StiffnessMediumLow`).
  - **Main Library Island**: `weight(1f)`, `fillMaxHeight`, hosts `WorkspaceMainCanvas` → `VellumLibraryWebViewPane`.

### 5.2 Portrait (`maxWidth < 600.dp` or `height >= width`)
- Outer padding: `12.dp` horizontal & vertical, respecting `statusBars` and `navigationBars`.
- **Top Bar Island**: `60.dp` height, corner `26.dp` (same controls as landscape, tighter padding).
- **Main Library Island**: `weight(1f)`, `fillMaxWidth`, corner `26.dp` — zero bottom dock.
- **Navigation Drawer**: `ModalNavigationDrawer` with `308.dp` wide `ModalDrawerSheet` (`topEnd = 28.dp`, `bottomEnd = 28.dp`), scrim `Black @ 78%` (Dark) / `44%` (Light), hosting `KnowledgeBaseSidebar`.

---

## 6. Sidebar Tree & Footer (`KnowledgeBaseSidebar.kt`)

- **Header Row** (`52.dp`): `"Library"` title (tap resets to root) + `+` button (`48.dp` target).
- **Search Field** (`44.dp`, `RoundedCornerShape(14.dp)`): Recessed well with search icon, `BasicTextField`, clear button when non-empty.
- **Segmented Toggle** (`48.dp`, `RoundedCornerShape(14.dp)`): Sliding spring thumb (`DampingRatioLowBouncy`) switching between `Folders` and `Tags`.
- **Top Buckets** (`48.dp` rows, `RoundedCornerShape(12.dp)`):
  - `Unfiled` (inbox icon + circular mono count pill; valid drag-drop target highlighted with `sageActive`).
  - `Trash` (delete icon + circular mono count pill; long-press opens Empty Trash sheet; valid drag-drop target highlighted with `errorRed`).
- **Collapsible Folder Tree**:
  - Depth `0`: chevron (`22.dp` visual, `48.dp` touch target) + filled/outlined folder icon + name + mono count.
  - Depth `1`: `26.dp` indent, straight vertical connector rail (`1.2.dp`), `8.5.dp` colored dot.
  - Depth `>= 2`: `26 + (depth - 1) * 18.dp` indent, curved L-shaped rounded rail connector, `7.dp` colored dot.
  - **Interactions**: Tap opens folder; chevron toggles expand/collapse (`Spring.StiffnessMediumLow` + `90°` chevron rotation); long-press opens `FloatingItemOptionsPopover` anchored to row's `boundsInRoot()` (in portrait drawer, drawer closes first and popover centers cleanly).
  - **Drop Highlight**: `1.5.dp` border + tinted background (`folderAccent @ 24%` Dark / `16%` Light).
- **Tags Mode**: `48.dp` rows with `#tag` in `Spline Sans Mono` + circular count pill.
- **Bottom-Left Brand Footer**: Hairline divider + **Settings gear icon button** (`48.dp` target) + `VellumFolioLogo` (`24.dp`) + `"Vellum"` wordmark (`Crimson Pro`) + total document count (`Spline Sans Mono`).

---

## 7. Floating Side-Anchored Options Window (`FloatingItemOptionsPopover.kt`)

- Replaces bottom sheets for **all** folder and file long-press actions.
- **Dimensions & Surface**: Width `286.dp` (capped to `maxWidth - 24.dp`), max height = safe area minus margins, corner `22.dp`, gradient `islandTop → islandBottom`, `26.dp` (Dark) / `20.dp` (Light) shadow, top specular catch-light line.
- **Scrim**: Full-screen `Black @ 34%` (Dark) / `14%` (Light); tap outside or press Back to dismiss.
- **Dynamic Positioning**:
  - Prefers placing **to the right** of the anchor rect (`anchor.right + 12.dp`).
  - Flips **to the left** (`anchor.left - width - 12.dp`) if right side overflows safe width.
  - Clamps horizontally & vertically inside `WindowInsets.safeDrawing` + `12.dp` margin.
  - Centers if `anchorRect == null`.
- **Animation**: Spring scale `0.90 → 1.0` + fade from the edge facing the anchor (`TransformOrigin(0.08, 0.15)` when placed right, `(0.92, 0.15)` when placed left).
- **Folder Actions**: Header (name + file count) → 4 circular tint swatch buttons (`Sage`, `Slate`, `Ochre`, `Clay` — immediate save) → inline `Rename Folder` toggle/input + `Save` → `Subfolder` & `Copy` tiles → expandable `Move to Folder` target list (excludes self & descendants) → destructive `Move to Trash` row (or `Restore` + `Delete Permanently` when `isTrashed`).
- **Document Actions**: Header (title + page count/date) → primary `Open Note` button → inline `Rename Note` toggle/input + `Save` → `Copy` & `Export .vlm` tiles → expandable `Move to Folder` list (incl. `Unfiled`) → destructive `Move to Trash` row (or `Restore` + `Delete Permanently` when `isTrashed`).

---

## 8. Bottom Sheets (`VellumSheets.kt`)

Used only for:
1. **`CreateItemBottomSheet`**: Header, `Quick Scratchpad` + `Open .vlm` buttons, `New Note` / `New Folder` chips, title/name input, paper template picker (`Ruled`, `Grid`, `Dotted`, `Blank`) or tint swatch picker, primary confirm button.
2. **`TrashConfirmBottomSheet`**: Header showing count of trashed items, `Cancel` outlined button + destructive red `Empty` button.
- Visual shell: `topStart/topEnd = 28.dp`, `36.dp × 4.dp` centered pill handle, `1.2.dp` top specular highlight line.

---

## 9. Settings Experience (`SettingsScreen.kt`)

- **Structure**: 3-level drill-down navigation stack on **all screen sizes** (`maxWidth = 760.dp`, centered):
  - **Level 0 — Hub**: 5 large 3D option cards (`Appearance`, `Canvas & Stylus`, `Library & Folders`, `Sync & Backup`, `Storage & About`) with icon badge (`44.dp`), title, subtitle, mono value pill, and chevron.
  - **Level 1 — Category Page**: Category intro card + clickable sub-option cards (each shows current value badge + chevron).
  - **Level 2 — Dedicated Sub-Setting Page**: Focused control page for that single option.
- **Navigation & Transitions**: Top bar shows Back arrow + parent breadcrumb trail (e.g. `Settings › Appearance`) + page title + `v2.4` badge. Hardware `BackHandler` pops one level at a time (`Detail → Category → Hub → Library`). Horizontal slide + fade `AnimatedContent` (`220ms` enter / `180ms` exit).
- **Pages Inventory** (Note: **no** frosted blur toggle and **no** intensity slider exist anywhere in Settings):
  - **Appearance**: `Surface Theme` (AMOLED Black / Cool Slate tiles), `Accent Palette` (4 swatches), `Launch Sound` (toggle; media volume).
  - **Canvas & Stylus**: `Palm Rejection` (toggle), `Pressure Curve` (Soft / Balanced / Firm), `Default Paper Template` (Ruled / Grid / Dotted / Blank), `Toolbar Behavior` (Auto-Collapse toggle).
  - **Library & Folders**: `Default Files View` (Large Grid / Compact List), `Default Sort Order` (Modified / Name / Pages), `Live Folder Previews` (toggle).
  - **Sync & Backup**: `Cloud Sync Cadence` (status card + Real-time / Wi-Fi Only / Manual), `Backup & Export` (`Share .vlm` / `Save Archive`).
  - **Storage & About**: `Storage Breakdown` (stacked bar `.vlm` / Media / Cache + `Clear Thumbnail Cache` button), `About Vellum` (logo + version + description).

---

## 10. Borderless Launch Animation & Audio (`VellumLaunchOverlay.kt`)

- **Visuals**: Full-screen overlay on `palette.rootBackdrop` with **no card or border**.
  1. Soft radial ambient glow behind the mark (`sageActive @ 14%` Dark / `sageAccent @ 10%` Light).
  2. Calligraphic `V` stroke draw (`0..560ms`, `CubicBezier(0.22, 1, 0.36, 1)`) + sage bookmark ribbon flourish (`360ms`).
  3. Emblem glides left and scales `1.24 → 0.90` as `"Vellum"` letters stagger upward in `Fraunces` SemiBold `40.sp` (`+580ms`).
  4. Smooth `420ms` fade-out once both minimum beat completes AND WebView signals `onWebReady()` (hard safety timeout `3000ms`).
- **Audio**: Offline synthesized 16-bit mono 44.1 kHz PCM (`AudioTrack.MODE_STATIC`), routed to **`USAGE_MEDIA` / `CONTENT_TYPE_MUSIC`** (`volume = 0.92f`), no ringer-mode gate:
  - Velvet paper nib sweep (`0.02s–0.50s`, gain `0.30`).
  - Harmonic two-note chime: `E5` bloom (`0.42s`, gain `0.34`) + `B5` shimmer (`0.58s`, gain `0.24`).
  - Controlled solely by `Launch Sound` toggle in Settings.

---

## 11. Your App Design Changes (Edit / Paste Below)
- _Describe any changes you want to colors, spacing, typography, sidebar layout, Settings structure, popover layout, launch animation, or sounds._
