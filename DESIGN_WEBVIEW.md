# Vellum — Embedded WebView Design Spec (`DESIGN_WEBVIEW.md`)

> Scope: The offline HTML/CSS/JS library browser pane hosted at `https://vellum.local/` (`app/src/main/assets/vellum_browser/`).
> Companion file: `DESIGN_APP.md` covers the native Jetpack Compose shell, sidebar, Settings, launch overlay, and popovers.
> Edit any section below and send it back to update the WebView UI/UX.

---

## 1. Architecture & Runtime

- **Files**: `index.html`, `styles.css`, `app.js` in `app/src/main/assets/vellum_browser/`.
- **Offline Virtual Origin**: Served via `WebViewClient.shouldInterceptRequest` from `https://vellum.local/`:
  - `/assets/*` → bundled HTML/CSS/JS
  - `/fonts/*` → `res/font/` (`crimson_pro.ttf`, `commissioner.ttf`, `spline_sans_mono.ttf`)
  - `/cache/*` → direct-access `filesDir/vellum_web_cache/` (`snapshot.json` and cover PNGs)
- **Theme Sync**: Host calls `window.setTheme('amoled' | 'light')`, toggling `.dark` vs `.vellum-light` on `<html>` and `<body>`.
- **Snapshot Rendering**: Host calls `window.renderVellumSnapshot(json)` with hash deduplication (`snapshotHash`) so untouched views skip full DOM rebuilds.

---

## 2. Color Tokens (`styles.css`)

### 2.1 Base UI Tokens
| CSS Variable | AMOLED (`.dark`) | Light (`.vellum-light`) |
| :--- | :--- | :--- |
| `--bg-backdrop` | `#000000` | `#EEF1F5` |
| `--surface` | `#0E1015` | `#FFFFFF` |
| `--surface-elevated` | `#181B22` | `#FFFFFF` |
| `--surface-well` | `#090B0E` | `#E6ECF3` |
| `--on-surface` | `#F5F5F7` | `#111318` |
| `--on-surface-secondary` | `#9A9FA8` | `#4B5563` |
| `--on-surface-muted` | `#646973` | `#6B7280` |
| `--outline-subtle` | `rgba(255,255,255,0.08)` | `rgba(15,23,42,0.08)` |
| `--outline-top` | `rgba(255,255,255,0.16)` | `rgba(255,255,255,0.96)` |
| `--sage` / `--sage-active` | `#5B7E6C` / `#7EB396` | `#5B7E6C` / `#4C6B5B` |
| `--sage-chip-bg` | `rgba(44,77,62,0.52)` | `#E2EFE8` |
| `--sage-border` | `rgba(126,179,150,0.42)` | `rgba(91,126,108,0.34)` |
| `--danger` / `--danger-bg` | `#E0524B` / `rgba(222,55,48,0.14)` | `#C82822` / `rgba(200,40,34,0.10)` |

### 2.2 Folder Tokens — AMOLED (`data-folder`)
| Variant | Backplate Fill | Backplate Stroke | Edge Tint | Bottom Caustic | Border Tint |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `onboarding` (Sage) | `#243D30` | `rgba(167,224,194,0.22)` | `rgba(158,224,190,0.05)` | `rgba(130,212,170,0.04)` | `rgba(167,224,194,0.14)` |
| `integrations` (Slate) | `#213447` | `rgba(142,198,248,0.22)` | `rgba(128,190,245,0.05)` | `rgba(93,164,232,0.04)` | `rgba(142,198,248,0.14)` |
| `documents` (Amber) | `#45301C` | `rgba(248,196,128,0.22)` | `rgba(245,184,108,0.05)` | `rgba(235,148,72,0.04)` | `rgba(248,196,128,0.14)` |
| `terracotta` (Clay) | `#3B231E` | `rgba(235,160,142,0.22)` | `rgba(224,148,130,0.05)` | `rgba(204,124,106,0.04)` | `rgba(235,160,142,0.14)` |
| `xyz` (Neutral) | `#232730` | `rgba(255,255,255,0.16)` | `rgba(255,255,255,0.04)` | `rgba(255,255,255,0.03)` | `rgba(255,255,255,0.12)` |

### 2.3 File Type Accent Tokens (`data-accent`)
| Type | Dark Accent / Pill Bg / Pill Text / Glow | Light Accent / Pill Bg / Pill Text / Glow |
| :--- | :--- | :--- |
| `pdf` | `#E57373` / `rgba(229,115,115,0.16)` / `#FCA5A5` / `rgba(229,115,115,0.14)` | `#C82822` / `#FDECEC` / `#991B1B` / `rgba(200,68,58,0.14)` |
| `docx` | `#7BA6D4` / `rgba(123,166,212,0.16)` / `#BAE6FD` / `rgba(123,166,212,0.14)` | `#36526D` / `#EAF1F8` / `#1E3A5F` / `rgba(74,107,138,0.15)` |
| `note` | `#7EB396` / `rgba(126,179,150,0.18)` / `#D3FAE4` / `rgba(126,179,150,0.14)` | `#2C4D3E` / `#E2EFE8` / `#1C382B` / `rgba(91,126,108,0.15)` |
| `neutral` | `#9A9FA8` / `rgba(255,255,255,0.08)` / `#D1D5DB` / `rgba(154,159,168,0.10)` | `#4B5563` / `#F1F5F9` / `#334155` / `rgba(100,116,139,0.12)` |

---

## 3. Page Layout & Responsive Grids

- **Scroll Pane (`.vellum-pane`)**: `padding: clamp(14px, 2vw, 22px)`, `gap: 22px`, `overflow-y: auto`, `overscroll-behavior: none`, subtle `5px` scrollbar.
- **Section Container (`.section-block`)**: `max-width: 980px`, `gap: 14px`.
- **Optional Banners**:
  - **Tag Filter Bar** (`#tag-filter-bar`): Label + removable `#tag ×` sage pill.
  - **Trash Banner** (`#trash-banner`): Rounded `18px` 3D card with red icon box, item count subtitle, and `Empty Trash` button.
  - **Active Folder Banner** (`#active-folder-banner`): Shown inside a folder with no child folders; includes icon, title, file count, Edit button (opens floating options popover anchored to button), and `Up` button.
- **Folders Section**: Collapsible via chevron + `"Folders"` heading (`16px` SemiBold `Commissioner`, chevron rotates `-90deg` when collapsed).
  - Grid (`> 520px`): `repeat(auto-fill, minmax(144px, 168px))`, `gap: 18px 20px`, `align-items: end`.
  - Grid (`<= 520px`): `repeat(2, minmax(0, 1fr))`, `gap: 14px`.
- **Files Section**: Heading (`"Files"` / `"Unfiled"` / `"Trashed Files"`) + right-side controls:
  - Sort pill (`Spline Sans Mono`, `10.5px`, `32px` height, cycles `Modified → Name → Pages`).
  - View toggle well (recessed `3px` padding, `Grid` / `List` buttons `28×26px` with 3D active cap).
  - Grid (`> 520px`): `repeat(auto-fill, minmax(138px, 158px))`, `gap: 18px 20px`, `min-height: 160px`.
  - Grid (`<= 520px`): `repeat(2, minmax(0, 1fr))`, `gap: 14px`.
  - List mode (`.vellum-files-list`): Vertical stack, `gap: 9px`, `min-height: 120px`, hides cover canvas & stacked sheets, horizontal `11px 14px` card (`15px` radius).

---

## 4. Folder Cards — Exact 3D Glass & Motion Spec

### 4.1 Geometry
- **Container (`.folder-3d`)**: `max-width: 204px`, `aspect-ratio: 204 / 174`, `perspective(680px) rotateX(var(--tilt-x)) rotateY(var(--tilt-y))`, `transition: 200ms cubic-bezier(0.22, 1, 0.36, 1)`.
- **SVG Backplate**: `viewBox="0 0 192 162"`, inset `6px`, rounded tab silhouette (`d="M 16 2 H 68 C 82 2, 88 18, 104 18 H 176 C 185 18, 190 24, 190 32 V 146 C 190 154, 185 160, 176 160 H 16 C 7 160, 2 154, 2 146 V 16 C 2 8, 7 2, 16 2 Z"`).
- **Peeking Sheets Layer**: `top: 0; left: 12px; right: 12px; bottom: 8px;`; each sheet `81% × 82%`, `border-radius: 12px`, `transform-origin: bottom center`, up to 4 sheets.
- **Front Frosted Flap**: `width: 96%; height: 64.4%`, `padding: 13px 14px`, `border-radius: 18px 18px 22px 22px`, `transform-origin: bottom center`:
  - Rest: `perspective(360px) rotateX(-10deg)`
  - Hover: `perspective(360px) rotateX(-14deg) translateY(2px)`
  - Open / Armed: `perspective(360px) rotateX(-21deg) translateY(4px)`
- **Title & Count**: `13px` SemiBold (`#F5F5F7` Dark / `#161A22` Light); count `10.5px` tabular nums (`rgba(208,214,224,0.72)` Dark / `#475569` Light).
- **Contact Glow Pool**: Bottom blurred ellipse (`height: 22px; filter: blur(12px)`) tinted per folder variant (`opacity: 0.72` Dark / `0.45` Light).

### 4.2 Frosted Glass & Dynamic Blur
Blur updates automatically per folder (no user slider):
- `0 files` → `10px`
- `1 file` → `18px`
- `2–3 files` → `21px`
- `4 files` → `24px`
- `open / armed` → `14px`

**AMOLED Front Glass**:
- `backdrop-filter: blur(var(--glass-blur, 20px)) saturate(1.15) brightness(0.76)`
- `background: linear-gradient(180deg, rgba(255,255,255,0.05) 0%, rgba(8,10,13,0.42) 44%, rgba(6,8,11,0.86) 100%)`
- Top border rim: `1.5px solid rgba(255,255,255,0.38)` + inner top specular `inset 0 1px 1px rgba(255,255,255,0.42)` + colored edge tints & bottom caustic.

**Light Front Glass (Milky White)**:
- Backplate fill: `rgba(220,226,234,0.92)`, stroke: `rgba(255,255,255,0.95)`.
- `backdrop-filter: blur(var(--glass-blur, 22px)) saturate(1.65)`
- `background: linear-gradient(180deg, rgba(255,255,255,0.38) 0%, rgba(248,250,252,0.28) 46%, rgba(255,255,255,0.78) 100%)`
- Borders: `1px solid rgba(255,255,255,0.75)` / `border-top: 1.5px solid rgba(255,255,255,0.98)` + deep inner white glow and soft slate drop shadows.

### 4.3 Peeking Sheet Fan Transforms (`320ms cubic-bezier(0.22, 1, 0.36, 1)`)
- **Closed** (`1` to `4` sheets):
  1. `translateX(-50%) translateY(-2px) scale(1)`
  2. `translateX(-56%) translateY(-5px) rotate(-5deg) scale(0.95)`
  3. `translateX(-44%) translateY(-4px) rotate(4.5deg) scale(0.95)`
  4. `translateX(-51%) translateY(-8px) rotate(-1.5deg) scale(0.92)`
- **Open / Armed**:
  - 1 sheet: `translateX(-50%) translateY(-16px) scale(1.03)`
  - 2–4 sheets:
    1. `translateX(-50%) translateY(-12px) scale(1.02)`
    2. `translateX(-66%) translateY(-20px) rotate(-9deg) scale(0.97)`
    3. `translateX(-34%) translateY(-18px) rotate(8.5deg) scale(0.97)`
    4. `translateX(-52%) translateY(-26px) rotate(-3deg) scale(0.94)`

### 4.4 Pen / Mouse 3D Tilt
- Tracks normalized pointer position inside `.folder-3d` for `pointerType === 'pen' | 'mouse'`:
  - `--tilt-y`: `±5°` (`nx * 10deg`)
  - `--tilt-x`: `±4°` (`-ny * 8deg`)
- Resets to `0deg` on `pointerleave`.

---

## 5. File Cover Cards — Thickness & Fan Spec

- **Geometry**: `max-width: 158px`, `aspect-ratio: 154 / 176`, `border-radius: 20px`, resting slight organic rotation (`--rest-rot`: `-1deg`, `0.8deg`, `-0.6deg`, `1.2deg`).
- **Thickness Tiers (`data-thickness`)**:
  - `zero` (`1 pg`): No backing stack cards.
  - `thin` (`2–9 pgs`): 1 backing card (`cute-stack-1`: `translate(3.5px, 3.5px) rotate(1.6deg)`).
  - `thick` (`10+ pgs`): 2 backing cards (`cute-stack-1` + `cute-stack-2`: `translate(7px, 7px) rotate(3.2deg)`).
- **Hover / Armed State (`260ms cubic-bezier(0.22, 1, 0.36, 1)`)**:
  - Top sheet straightens & lifts: `rotate(0deg) translateY(-5px)`.
  - `cute-stack-1` fans to `translate(4.5px, 4px) rotate(2.1deg)`.
  - `cute-stack-2` fans to `translate(9px, 8px) rotate(4.2deg)`.
- **Card Anatomy**:
  - Top row: Type pill (`PDF`/`DOCX`/`NOTE`, `Spline Sans Mono`, `8.5px`) + page label (`p. 1`).
  - Cover canvas: Live cached front-page PNG (`object-fit: cover`) OR ruled lines / dotted rows / SVG flow / flower doodle fallback.
  - Footer: 2-line clamped title (`11.5px` SemiBold), subtitle (`Cached cover` / `Single sheet` / timestamp), page count badge (`14 pgs`).
- **Surface Gradients**:
  - AMOLED: Sheet `#181C24 → #101319`, Stack 1 `#191D26 → #11141B`, Stack 2 `#13161D → #0D0F14`.
  - Light: Sheet `#FFFFFF → #FAFBFD`, Stack 1 `#F8FAFC → #F1F5F9`, Stack 2 `#F1F5F9 → #E8EEF5`.

---

## 6. Touch Gestures & Drag-and-Drop (`app.js`)

### 6.1 Exact 4-Rule Touch Spec (No Sound on Folder Open)
| Gesture | Timing / Condition | Result |
| :--- | :--- | :--- |
| **Quick Tap** | Release `< 200ms` (no drag) | **Open** folder or document (Trash items open Restore/Delete options) |
| **Arm Hold** | Hold reaches `200ms` | Light haptic + **start open/fan animation** + arm drag |
| **Release After Hold** | Release `>= 200ms` and `< 700ms` (no drag) | **Do NOT open** + **stop animation** |
| **Long Hold** | Stationary hold reaches `700ms` | Medium haptic + **stop animation** + emit `DOMRect` to open native side-anchored floating options window |

### 6.2 Drag-and-Drop Rules
- Starts once armed (`>= 200ms`) and pointer moves `> 10px` (`MOVE_SLOP_PX`).
- Window-level `pointermove`/`pointerup`/`pointercancel` listeners + non-passive `touchmove` `preventDefault()` + `body.is-vellum-dragging { touch-action: none; }`.
- Dragged source dims to `opacity: 0.25` / `scale(0.94–0.95)`. Floating clone ghost tracks pointer at `scale(0.92)` with `#drag-hint-pill` (`"Drop onto a folder to move"`).
- **Valid Drop Targets**: Only **visible folders** inside the WebView (highlighted with green ring glow) and **sidebar tree rows / Unfiled / Trash** (via proportional CSS→root coordinate projection). No bottom drop bar.
- **Viewport-Exit Safeguard**: If Android WebView emits `pointercancel` after dragging past the viewport edge (e.g. negative X over the sidebar), the drop still commits cleanly so the last remaining file in a folder always transfers reliably.

---

## 7. JS Bridge Contract (`window.VellumBridge`)

- Navigation & Actions: `onOpenFolder(id)`, `onOpenDocument(id)`, `onSetViewMode(mode)`, `onCycleSortOrder()`, `onClearTag()`, `onEmptyTrash()`.
- Options Popover Anchoring: `onFolderLongPressRect(id, l, t, r, b, vw, vh)`, `onDocumentLongPressRect(id, l, t, r, b, vw, vh)` (with non-rect fallbacks).
- Drag & Drop: `onDropItemOnFolder(type, id, targetFolderId)`, `onDragMove(type, id, x, y, vw, vh)`, `onDragEnd(type, id, x, y, vw, vh)`, `onDragCancel()`.
- Feedback & Lifecycle: `onHapticTick('light' | 'medium')`, `onWebReady()`.

---

## 8. Your WebView Design Changes (Edit / Paste Below)
- _Describe any changes you want to folder glow, blur levels, light/AMOLED styling, card sizing, grid spacing, typography, peeking sheets, file cards, or touch/drag behavior._
