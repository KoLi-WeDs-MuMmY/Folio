# Vellum — Native Android App Design Spec (`DESIGN_APP.md`)

> Scope: All native Jetpack Compose screens, floating 3D islands, Quick Tools strip, filter chips, sidebar tree, launch overlay, popovers, bottom sheets, and Settings pages.
> Companion file: `DESIGN_WEBVIEW.md` covers the embedded offline WebView folder & file browser pane (`https://vellum.local/`).
> **Makeover Goal**: Unify the native Kotlin Compose shell with the tactile **AMOLED Smoked-Glass** and **Light Milky-White Frosted** 3D folders and **Rounded-Squircle Vellum Sheet** file cards—using crisp specular top catch-lights, soft ambient accent glows, generous `14.dp` island spacing, and distraction-free Quick Tools.

---

## 1. Design Philosophy & Shell Architecture

- **Sole Workspace Entry**: No bottom navigation dock and no navigation rail. The Library workspace is the single home screen (`AppRoute.Workspace`).
- **Routes**:
  - `AppRoute.Workspace` — Top Bar Island + collapsible Sidebar Island (landscape) / slide-over Drawer (portrait) + Main Library Island (Quick Tools strip + Filter Chips + `VellumLibraryWebViewPane`).
  - `AppRoute.Editor(documentId)` — Full-screen Note Canvas (`NoteCanvasScreen` + `GlbCanvasRenderer`).
  - `AppRoute.Settings` — Full-screen 3-level drill-down preferences experience (`Hub → Category → Detail`).
- **Floating 3D Islands**: Detached rounded containers (`26.dp` radius) sitting over a pure backdrop (`#000000` in AMOLED, `#EEF1F5` in Light) with theme-specific vertical gradients, `1.25.dp` specular top catch-lights, `1.dp` inset glass-edge rings, and multi-layer elevation shadows.
- **No `AlertDialog`**:
  - Long-press actions on folders/files open a **side-anchored floating popover** (`FloatingItemOptionsPopover`).
  - Creation (`+ New Note / Folder`) and destructive confirmation (`Empty Trash`) use **bottom-anchored `ModalBottomSheet`s** (`VellumSheets.kt`).
- **Distraction-Free Rule**: Never add promotional/upgrade banners, paywall cards, or floating chatbot bubbles anywhere in the workspace.
- **Accessibility & Touch Targets**: Minimum `48.dp × 48.dp` touch target on all interactive controls, meaningful `contentDescription` strings, and `testTag` attributes on primary interactive elements.

---

## 2. Color Tokens (`ui/theme/Color.kt` & `Theme.kt`)

### 2.1 Core Surfaces — AMOLED Dark (Default)
| Token | Hex / Value | Usage |
| :--- | :--- | :--- |
| `rootBackdrop` / `AmoledPureBlack` | `#000000` | Root window background behind all islands |
| `islandTop` | `#161920` | Upper gradient stop & top highlight for detached islands |
| `islandMid` | `#111318` | Mid-body glass stop for quick-tool pills & cards |
| `islandBottom` | `#0B0C10` | Lower gradient stop for detached islands |
| `bottomSheetSurface` / `StitchSurfaceDark` | `#0F1115` | `ModalBottomSheet` container |
| `cardSurface` / `DarkCardSurface` | `#1A1D24` | Action rows, cards, setting blocks |
| `recessedWell` / `DarkInputSurface` | `#090B0E` | Search bar well, segmented control track, storage bar track |
| `cardBorder` / `DarkCardBorder` | `#22262E` | Subtle hairline borders & sidebar tree connectors |
| `selectedRowSurface` / `DarkSelectedRow` | `#1A1D24` | Active folder/bucket row in sidebar, active choice tiles |
| `primaryInk` | `#F5F5F7` | Primary headings, labels, active text |
| `secondaryInk` | `#9A9FA8` | Subtitles, inactive icons, secondary labels |
| `mutedInk` | `#646973` | Placeholders, subtle counts, breadcrumbs |
| `errorRed` | `#DE3730` | Trash icons, destructive actions |
| `shadowColor` | `Black @ 92%–96%` | Island ambient/spot shadow |
| `specularTop` / `specularBottom` | `White @ 22%` / `White @ 3%` | 3D top lip and bottom edge falloff |

### 2.2 Core Surfaces — Cool Slate Light (`#EEF1F5`)
| Token | Hex / Value | Usage |
| :--- | :--- | :--- |
| `rootBackdrop` / `LightPureBackdrop` | `#EEF1F5` | Root window background behind islands |
| `islandTop` / `LightIslandTop` | `#FFFFFF` | Upper gradient stop for islands |
| `islandBottom` / `LightIslandBottom` | `#FAFBFD` | Lower gradient stop for islands |
| `bottomSheetSurface` / `cardSurface` | `#FFFFFF` | Bottom sheets, cards, action rows |
| `recessedWell` / `LightInputSurface` | `#E6ECF3` | Search bar well, segmented control track |
| `cardBorder` / `LightCardBorder` | `#DCE2EA` | Hairline borders |
| `selectedRowSurface` / `LightSelectedRow` | `#E8EEF5` | Active row/tile highlight |
| `treeConnector` | `#D2DAE4` | Sidebar hierarchy rail & curve connectors |
| `primaryInk` | `#111318` | Primary text & headings |
| `secondaryInk` | `#4B5563` | Secondary text & icons |
| `mutedInk` | `#6B7280` | Hints, metadata, inactive counters |
| `errorRed` | `#C82822` | Trash & destructive actions |
| `shadowColor` | `#0F172A @ 12%–20%` | Soft ambient slate elevation shadows |
| `specularTop` / `specularBottom` | `White @ 98%` / `#0F172A @ 8%` | Milky white top bevel & soft bottom lip |

### 2.3 Editorial Accent Presets (`AccentPreset`)
Matches the 4 folder glass tints in `DESIGN_WEBVIEW.md`:
| Preset | Primary Hex | Dark Active | Dark Chip Bg | Light Chip Bg | On-Chip (Dark / Light) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Sage** (default) | `#5B7E6C` | `#7EB396` | `#2C4D3E @ 55%` | `#E2EFE8` | `#D3FAE4` / `#1C382B` |
| **Slate Blue** | `#4A6B8A` | `#7BA6D4` | `#213447 @ 65%` | `#EAF1F8` | `#BAE6FD` / `#1E3A5F` |
| **Warm Ochre** | `#8C6B43` | `#D99B52` | `#45301C @ 65%` | `#F3E9DC` | `#F5E6D3` / `#543B1B` |
| **Terracotta** | `#B06756` | `#C87B69` | `#2D1E1A @ 72%` | `#F2E0DC` | `#FCA5A5` / `#7F1D1D` |

---

## 3. Typography (`ui/theme/Type.kt`)

All fonts are bundled locally in `app/src/main/res/font/`:
- **Display / Editorial Serif**: `Crimson Pro` (`EditorialSerifFamily`) — Sheet titles, Settings headers, Popover headers, brand name.
- **UI Sans**: `Commissioner` (`VellumSansFamily`) — Headings, body copy, labels, sidebar rows, Quick Tools pills.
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

- **Corner Radius**: `26.dp` on Top Bar, Sidebar, & Main Library islands; `24.dp` on `FloatingItemOptionsPopover`; `22.dp` on Settings hub cards; `20.dp` on Settings sub-option cards; `14.dp` on Quick Tools pills & recessed wells.
- **Elevation**: AMOLED `18–20.dp` (Top Bar `18.dp`, Sidebar `18.dp`, Main Canvas `20.dp`); Light adds `+2.dp` for softer daylight lift.
- **Compose Surface & Glass-Edge Spec**:
```kotlin
// Vertical surface fill
val surfaceBrush = Brush.verticalGradient(
  colors = if (isDark) listOf(Color(0xFF161920), Color(0xFF0B0C10))
           else listOf(Color(0xFFFFFFFF), Color(0xFFFAFBFD))
)

// Outer 1.dp glass-edge border
val borderBrush = Brush.verticalGradient(
  colors = if (isDark) listOf(Color.White.copy(0.22f), Color.White.copy(0.06f), Color.White.copy(0.02f))
           else listOf(Color.White, Color(0xFFD5DCE6).copy(0.65f), Color(0xFFCBD5E1).copy(0.92f))
)
```
- **Inner Edge Ring**: `1.dp` inset stroke simulating panel thickness (AMOLED top `White @ 8%`, bottom `Black @ 35%`; Light top `White @ 95%`, bottom `#0F172A @ 5%`).
- **Top Specular Catch-Light**: `1.25.dp` horizontal gradient line at `y = 1.25.dp` (`Transparent → White @ 24% (Dark) / 96% (Light) → Transparent`).
- **Ambient Accent Under-Glow (Optional on Active Cards)**: Subtle `RadialGradient` (`accentColor @ 10% → Transparent`) beneath hero cards or active folder banners.

---

## 5. Responsive Workspace Layouts

### 5.1 Landscape (`maxWidth >= 600.dp && maxWidth > maxHeight`)
- Outer padding & gap between islands: `14.dp`, respecting `WindowInsets.safeDrawing`.
- **Top Bar Island**: `fillMaxWidth`, height `62.dp`, corner `26.dp`, horizontal padding `12.dp`.
  - **Left**: Sidebar toggle icon (`48.dp` target) + `FolderBreadcrumbDropdown` tactile pill (`RoundedCornerShape(14.dp)`, recessed well background, `8.dp` colored folder dot + `15.sp` SemiBold folder name + chevron).
  - **Right**: Compact **AMOLED / Light segmented pill** (`36.dp` height, `RoundedCornerShape(12.dp)`, moon/sun icons with spring thumb) + primary **`+ New Note` pill** (`38.dp` height, `RoundedCornerShape(14.dp)`, vertical sage gradient `#668C78 → #517261`, `1.dp` top specular `White @ 24%`, `#F5F5F7` ink).
- **Body Row**:
  - Collapsible **Sidebar Island**: width `284.dp`, `fillMaxHeight`, animated slot width spring (`Spring.DampingRatioNoBouncy`, `Spring.StiffnessMediumLow`).
  - **Main Library Island**: `weight(1f)`, `fillMaxHeight`, hosts the **Native Workspace Sub-Header** (Quick Tools Strip + Filter Chips) directly above `VellumLibraryWebViewPane`.

### 5.2 Portrait (`maxWidth < 600.dp` or `height >= width`)
- Outer padding: `12.dp` horizontal & vertical, respecting `statusBars` and `navigationBars`.
- **Top Bar Island**: `60.dp` height, corner `26.dp` (same controls as landscape, compact `+ Note` label).
- **Main Library Island**: `weight(1f)`, `fillMaxWidth`, corner `26.dp` — zero bottom dock.
- **Navigation Drawer**: `ModalNavigationDrawer` with `312.dp` wide `ModalDrawerSheet` (`topEnd = 28.dp`, `bottomEnd = 28.dp`), scrim `Black @ 78%` (Dark) / `44%` (Light), hosting `KnowledgeBaseSidebar`.

---

## 6. Quick Tools Strip & Filter Chips (Inside Main Library Island)

Placed cleanly at the top of `WorkspaceMainCanvas` above the WebView (`padding = 16.dp horizontal, 12.dp top`), separated by zero full-bleed divider lines:

1. **Quick Tools Strip**: Horizontal `LazyRow` (`spacedBy(10.dp)`) of 4 compact floating glass pills (`38.dp` height, `RoundedCornerShape(14.dp)`, `#14161B` Dark / `#F8FAFC` Light, `1.dp` specular border):
   - **`Quick Note`**: Edit/pen icon + label (`primaryInk`) → creates instant 1-page scratchpad.
   - **`Voice Note`**: Mic icon + label (`primaryInk`) → starts audio note capture.
   - **`Import PDF / .vlm`**: Upload/file icon + label (`primaryInk`) → opens system document picker.
   - **`Ask AI`**: Sparkle icon (`#7EB396` Dark / `#2C4D3E` Light) + label (`#D3FAE4` Dark / `#1C382B` Light, tinted `#2C4D3E @ 28%` Dark / `#E2EFE8` Light) → opens inline AI assistant sheet (never a floating bubble).
2. **Filter Chips Row**: `Row(spacedBy(8.dp))` directly `10.dp` below Quick Tools:
   - Segmented pills (`32.dp` height, `RoundedCornerShape(999.dp)`): **`All`** (active), **`Notes`**, **`PDFs`**, **`Voice`**.
   - Active chip uses `primaryContainer` fill + `sageBorder` (`1.dp`) + `onPrimaryContainer` ink; inactive chips sit flush on `recessedWell` with `secondaryInk`.

---

## 7. Sidebar Tree & Footer (`KnowledgeBaseSidebar.kt`)

- **Header Row** (`52.dp`): `"Library"` title in `Crimson Pro` `22.sp` SemiBold (tap resets to root) + `+` button (`48.dp` target).
- **Search Field** (`44.dp`, `RoundedCornerShape(14.dp)`): Recessed well (`#090B0E` Dark / `#E6ECF3` Light) with search icon, `BasicTextField`, clear button when non-empty.
- **Segmented Toggle** (`44.dp`, `RoundedCornerShape(14.dp)`): Sliding spring thumb (`DampingRatioLowBouncy`) switching between `Folders` and `Tags`.
- **Top Utility Buckets** (`48.dp` rows, `RoundedCornerShape(12.dp)`):
  - `Unfiled` (inbox icon + circular mono count pill; valid drag-drop target highlighted with `sageActive` ring).
  - `Trash` (delete icon + circular mono count pill; long-press opens Empty Trash sheet; valid drag-drop target highlighted with `errorRed` ring).
- **Collapsible Folder Tree**:
  - Depth `0`: chevron (`22.dp` visual, `48.dp` touch target) + `10.dp` colored folder-tint dot (`Sage #7EB396`, `Slate #7BA6D4`, `Ochre #D99B52`, `Terracotta #C87B69`) + name + mono count pill.
  - Depth `1`: `26.dp` indent, straight vertical connector rail (`1.2.dp`), `8.5.dp` colored dot.
  - Depth `>= 2`: `26 + (depth - 1) * 18.dp` indent, curved L-shaped rounded rail connector, `7.dp` colored dot.
  - **Interactions**: Tap opens folder; chevron toggles expand/collapse (`Spring.StiffnessMediumLow` + `90°` chevron rotation); long-press opens `FloatingItemOptionsPopover` anchored to row's `boundsInRoot()` (in portrait drawer, drawer closes first and popover centers cleanly).
  - **Drop Highlight**: `1.5.dp` border + tinted background (`folderAccent @ 24%` Dark / `16%` Light).
- **Tags Mode**: `48.dp` rows with `#tag` in `Spline Sans Mono` + circular count pill.
- **Bottom-Left Brand Footer**: Soft `1.dp` hairline (`White @ 6%` Dark / `#0F172A @ 6%` Light) + **Settings gear icon button** (`48.dp` target) + `VellumFolioLogo` (`24.dp`) + `"Vellum"` wordmark (`Crimson Pro` `18.sp`) + total document count (`Spline Sans Mono`).

---

## 8. Floating Side-Anchored Options Window (`FloatingItemOptionsPopover.kt`)

- Replaces bottom sheets for **all** folder and file long-press actions.
- **Dimensions & Surface**: Width `292.dp` (capped to `maxWidth - 24.dp`), max height = safe area minus margins, corner `24.dp`, gradient `islandTop → islandBottom`, `26.dp` (Dark) / `20.dp` (Light) shadow, `1.25.dp` top specular catch-light line.
- **Scrim**: Full-screen `Black @ 36%` (Dark) / `14%` (Light); tap outside or press Back to dismiss.
- **Dynamic Positioning**:
  - Prefers placing **to the right** of the anchor rect (`anchor.right + 12.dp`).
  - Flips **to the left** (`anchor.left - width - 12.dp`) if right side overflows safe width.
  - Clamps horizontally & vertically inside `WindowInsets.safeDrawing` + `12.dp` margin.
  - Centers if `anchorRect == null`.
- **Animation**: Spring scale `0.90 → 1.0` (`DampingRatioNoBouncy`, `StiffnessMedium`) + fade from the edge facing the anchor (`TransformOrigin(0.08, 0.15)` when placed right, `(0.92, 0.15)` when placed left).
- **Folder Actions**: Header (name + file count) → 4 circular tint swatch buttons (`Sage`, `Slate`, `Ochre`, `Clay` with active outer ring — immediate save) → inline `Rename Folder` toggle/input + `Save` → `Subfolder` & `Copy` tiles → expandable `Move to Folder` target list (excludes self & descendants) → destructive `Move to Trash` row (or `Restore` + `Delete Permanently` when `isTrashed`).
- **Document Actions**: Header (title + page count/date) → primary `Open Note` button → inline `Rename Note` toggle/input + `Save` → `Copy` & `Export .vlm` tiles → expandable `Move to Folder` list (incl. `Unfiled`) → destructive `Move to Trash` row (or `Restore` + `Delete Permanently` when `isTrashed`).

---

## 9. Bottom Sheets (`VellumSheets.kt`)

Used only for:
1. **`CreateItemBottomSheet`**: Header (`Crimson Pro` `22.sp`), `Quick Scratchpad` + `Open .vlm` buttons, `New Note` / `New Folder` chips, title/name input, visual **mini vellum sheet template cards** (`Ruled`, `Grid`, `Dotted`, `Blank` matching `.cute-sheet` `14.dp` radius) or tint swatch picker, primary confirm button.
2. **`TrashConfirmBottomSheet`**: Header showing count of trashed items, `Cancel` outlined button + destructive red `Empty` button.
- Visual shell: `topStart/topEnd = 28.dp`, `36.dp × 4.dp` centered pill handle, `1.25.dp` top specular highlight line.

---

## 10. Settings Experience (`SettingsScreen.kt`)

- **Structure**: 3-level drill-down navigation stack on **all screen sizes** (`maxWidth = 760.dp`, centered):
  - **Level 0 — Hub**: 5 large 3D option cards (`22.dp` radius, `1.dp` glass-edge border, `1.25.dp` top specular line): `Appearance`, `Canvas & Stylus`, `Library & Folders`, `Sync & Backup`, `Storage & About`, each with a `44.dp` tinted icon badge, title, subtitle, mono value pill, and chevron.
  - **Level 1 — Category Page**: Category intro card + clickable sub-option cards (`20.dp` radius, each shows current value badge + chevron).
  - **Level 2 — Dedicated Sub-Setting Page**: Focused control page for that single option.
- **Navigation & Transitions**: Top bar shows Back arrow + parent breadcrumb trail (e.g. `Settings › Appearance`) + page title + `v2.4` mono badge. Hardware `BackHandler` pops one level at a time (`Detail → Category → Hub → Library`). Horizontal slide + fade `AnimatedContent` (`220ms` enter / `180ms` exit).
- **Pages Inventory** (**no** frosted blur toggle and **no** intensity slider exist anywhere in Settings):
  - **Appearance**: `Surface Theme` (AMOLED Black / Cool Slate visual tiles), `Accent Palette` (4 swatches), `Launch Sound` (toggle; media volume).
  - **Canvas & Stylus**: `Palm Rejection` (toggle), `Pressure Curve` (Soft / Balanced / Firm), `Default Paper Template` (Ruled / Grid / Dotted / Blank), `Toolbar Behavior` (Auto-Collapse toggle).
  - **Library & Folders**: `Default Files View` (Large Grid / Compact List), `Default Sort Order` (Modified / Name / Pages), `Live Folder Previews` (toggle).
  - **Sync & Backup**: `Cloud Sync Cadence` (status card + Real-time / Wi-Fi Only / Manual), `Backup & Export` (`Share .vlm` / `Save Archive`).
  - **Storage & About**: `Storage Breakdown` (stacked bar `.vlm` / Media / Cache + `Clear Thumbnail Cache` button), `About Vellum` (logo + version + description).

---

## 11. Borderless Launch Animation & Audio (`VellumLaunchOverlay.kt`)

- **Visuals**: Full-screen overlay on `palette.rootBackdrop` with **no card or border**.
  1. Soft radial ambient glow behind the mark (`sageActive @ 14%` Dark / `sageAccent @ 10%` Light).
  2. Calligraphic `V` stroke draw (`0..560ms`, `CubicBezier(0.22, 1, 0.36, 1)`) + sage bookmark ribbon flourish (`360ms`).
  3. Emblem glides left and scales `1.24 → 0.90` as `"Vellum"` letters stagger upward in `Fraunces` SemiBold `40.sp` (`+580ms`).
  4. Smooth `420ms` fade-out once both minimum beat completes AND WebView signals `onWebReady()` (hard safety timeout `3000ms`).
- **Audio**: Offline synthesized 16-bit mono 44.1 kHz PCM (`AudioTrack.MODE_STATIC`), routed to **`USAGE_MEDIA` / `CONTENT_TYPE_MUSIC`** (`volume = 0.92f`), no ringer-mode gate:
  - Velvet paper nib sweep (`0.02s–0.50s`, gain `0.30`).
  - Harmonic two-note chime: `E5` bloom (`0.42s`, gain `0.34`) + `B5` shimmer (`0.58s`, gain `0.24`).
  - Controlled solely by `Launch Sound` toggle in Settings.
