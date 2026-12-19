# Vellum — Embedded WebView Design Spec (`DESIGN_WEBVIEW.md`)

> Scope: The offline HTML/CSS/JS library browser pane hosted at `https://vellum.local/` (`app/src/main/assets/vellum_browser/`).
> Companion file: `DESIGN_APP.md` covers the native Jetpack Compose shell, Quick Tools strip, sidebar, Settings, launch overlay, and popovers.
> This spec is aligned 1:1 with the canonical Vellum **AMOLED Smoked-Glass** and **Light Milky-White Frosted** 3D folders and **Rounded-Squircle Vellum Sheet** file cards.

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
| `--sage` / `--sage-active` | `#5B7E6C` / `#7EB396` | `#5B7E6C` / `#2C4D3E` |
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

## 3. Page Layout & Responsive Grids (Exact Canonical Spacing)

- **Scroll Pane (`.vellum-pane`)**:
  - `padding: clamp(20px, 2.5vw, 24px)`
  - `gap: 28px` between Folders and Files sections (generous aesthetic breathing room)
  - `overflow-y: auto`, `overscroll-behavior: none`, `6px` subtle scrollbar (`rgba(255,255,255,0.14)` Dark / `rgba(15,23,42,0.16)` Light).
- **Section Container (`.section-block`)**: `max-width: 980px`, `gap: 16px`.
- **Optional Banners**:
  - **Tag Filter Bar** (`#tag-filter-bar`): Label + removable `#tag ×` sage pill.
  - **Trash Banner** (`#trash-banner`): Rounded `18px` 3D card with red icon box, item count subtitle, and `Empty Trash` button.
  - **Active Folder Banner** (`#active-folder-banner`): Shown inside a folder with no child folders; includes icon, title, file count, Edit button (opens floating options popover anchored to button), and `Up` button.
- **Unified Fluid Grid (`.vellum-grid` for both Folders & Files)**:
  - **Desktop / Tablet Landscape (`> 520px`)**: `grid-template-columns: repeat(auto-fill, minmax(196px, 1fr))`, `gap: 32px`, `align-items: start`.
  - **Portrait / Compact (`<= 520px`)**: `grid-template-columns: repeat(auto-fill, minmax(156px, 1fr))`, `gap: 16px`.
- **Folders Section Header**: Collapsible via chevron + `"Folders"` heading (`16px` SemiBold `Commissioner`, chevron rotates `-90deg` when collapsed) + subtle count badge.
- **Files Section Header**: Heading (`"Files"` / `"Unfiled"` / `"Trashed Files"`) + right-side controls:
  - Sort pill (`Spline Sans Mono`, `10.5px`, `32px` height, cycles `Modified → Name → Pages`).
  - View toggle well (recessed `3px` padding, `Grid` / `List` buttons `28×26px` with 3D active cap).
  - **List mode (`.vellum-files-list`)**: Vertical stack, `gap: 10px`, hides cover canvas & stacked sheets, horizontal `12px 16px` card (`16px` radius).

---

## 4. Folder Cards — Exact 3D Glass & Motion Spec

### 4.1 Geometry & Layering
- **Container (`.folder-3d`)**: `width: 100%; max-width: 204px; aspect-ratio: 204 / 174`, `transform-style: preserve-3d`, `perspective(680px) rotateX(var(--tilt-x, 0deg)) rotateY(var(--tilt-y, 0deg))`, `transition: transform 200ms cubic-bezier(0.22, 1, 0.36, 1)`.
  - Hover lift: `translateY(-3px)`.
- **Layer 1 — SVG Tabbed Backplate (`.folder-tab-backplate`)**:
  - `inset: 6px; z-index: 1; pointer-events: none;`
  - `viewBox="0 0 192 162"`, `preserveAspectRatio="none"`
  - Path: `M 16 2 H 68 C 82 2, 88 18, 104 18 H 176 C 185 18, 190 24, 190 32 V 146 C 190 154, 185 160, 176 160 H 16 C 7 160, 2 154, 2 146 V 16 C 2 8, 7 2, 16 2 Z`
- **Layer 2 — Peeking Sheets (`.folder-files-layer`)**:
  - `top: 0; left: 12px; right: 12px; bottom: 8px; z-index: 2;`
  - Each `.folder-file-card`: `width: 81%; height: 82%; border-radius: 12px; transform-origin: bottom center;`
  - Up to 4 peeking sheets; **completely empty** when `0 Files`.
- **Layer 3 — Frosted Front Flap (`.folder-front-glass`)**:
  - `width: 96%; height: 64.4%; z-index: 3; padding: 16px; border-radius: 18px 18px 22px 22px; transform-origin: bottom center;`
  - Rest: `perspective(360px) rotateX(-10deg)`
  - Hover: `perspective(360px) rotateX(-14deg) translateY(2px)`
  - Open / Armed: `perspective(360px) rotateX(-21deg) translateY(4px)`
  - Includes `::before` radial vignette + `::after` top `1.5px` horizontal specular catch-light bar (`left: 12px; right: 12px`).
- **Title & Count**: `13px` SemiBold (`#F5F5F7` Dark / `#111318` Light); count `10.5px` tabular nums (`#9A9FA8` Dark / `#1E242E` Light).
- **Contact Glow Pool**: Bottom blurred ellipse (`height: 22px; filter: blur(12px)`) tinted per folder variant (`opacity: 0.72` Dark / `0.45` Light).

### 4.2 Frosted Glass & Dynamic Blur
Blur updates automatically per folder (no user slider):
- `0 files` → `10px`
- `1 file` → `18px`
- `2–3 files` → `21px`
- `4 files` → `24px`
- `open / armed` → `14px`

### 4.3 Copy-Ready Folder CSS (`styles.css`)
```css
/* AMOLED Front Glass */
.folder-front-glass {
  position: relative;
  width: 96%;
  height: 64.4%;
  z-index: 3;
  padding: 16px;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  border-radius: 18px 18px 22px 22px;
  transform: perspective(360px) rotateX(-10deg);
  transform-origin: bottom center;
  overflow: hidden;
  backdrop-filter: blur(var(--glass-blur, 20px)) saturate(1.15) brightness(0.76);
  -webkit-backdrop-filter: blur(var(--glass-blur, 20px)) saturate(1.15) brightness(0.76);
  background: linear-gradient(180deg, rgba(255,255,255,0.05) 0%, rgba(8,10,13,0.42) 44%, rgba(6,8,11,0.86) 100%);
  border: 1px solid var(--border-tint, rgba(255,255,255,0.14));
  border-top: 1.5px solid rgba(255,255,255,0.38);
  box-shadow:
    inset 0 1px 1px rgba(255,255,255,0.42),
    inset 2px 0 6px var(--edge-tint, rgba(255,255,255,0.05)),
    inset -2px 0 6px var(--edge-tint, rgba(255,255,255,0.05)),
    inset 0 -3px 8px var(--bottom-caustic, rgba(255,255,255,0.04)),
    0 10px 22px -4px rgba(0,0,0,0.92);
  transition: transform 300ms cubic-bezier(0.22, 1, 0.36, 1), backdrop-filter 260ms ease;
}

/* Light Mode Milky White Front Glass */
.vellum-light .folder-tab-backplate { filter: drop-shadow(0 8px 16px rgba(15,23,42,0.12)); }
.vellum-light .folder-tab-fill { fill: rgba(220,226,234,0.92); stroke: rgba(255,255,255,0.95); }
.vellum-light .folder-front-glass {
  backdrop-filter: blur(var(--glass-blur, 22px)) saturate(1.65);
  -webkit-backdrop-filter: blur(var(--glass-blur, 22px)) saturate(1.65);
  background: linear-gradient(180deg, rgba(255,255,255,0.38) 0%, rgba(248,250,252,0.28) 46%, rgba(255,255,255,0.78) 100%);
  border: 1px solid rgba(255,255,255,0.75);
  border-top: 1.5px solid rgba(255,255,255,0.98);
  box-shadow:
    inset 0 1.5px 1.5px rgba(255,255,255,0.95),
    inset 4px 0 10px rgba(255,255,255,0.55),
    inset -4px 0 10px rgba(255,255,255,0.55),
    inset 0 -8px 16px rgba(255,255,255,0.65),
    0 18px 30px -8px rgba(15,23,42,0.22),
    0 6px 12px -4px rgba(15,23,42,0.12);
}
```

### 4.4 Peeking Sheet Fan Transforms (`320ms cubic-bezier(0.22, 1, 0.36, 1)`)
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

### 4.5 Pen / Mouse 3D Tilt
- Tracks normalized pointer position inside `.folder-3d` for `pointerType === 'pen' | 'mouse'`:
  - `--tilt-y`: `±5°` (`nx * 10deg`)
  - `--tilt-x`: `±4°` (`-ny * 8deg`)
- Resets to `0deg` on `pointerleave`.

---

## 5. File Cover Cards — Cute Rounded-Squircle Vellum Sheets (`196×222`)

- **Container Geometry**:
  - `.cute-file-wrap`: `padding: 4px 8px 12px 4px` (room for fanned backing sheets)
  - `.cute-file-card`: `width: 100%; max-width: 196px; aspect-ratio: 196 / 222`
  - Resting slight organic rotation (`--rest-rot`): `-1deg`, `0.8deg`, `-0.6deg`, `1.2deg`
  - `.cute-sheet`: `border-radius: 26px; padding: 16px 16px 14px;`
- **Thickness Tiers (`data-thickness`)**:
  - `zero` (`1 pg`, e.g. *Spatial Scratchpad*): No backing stack cards (`opacity: 0`).
  - `thin` (`2–9 pgs`): 1 backing card (`.cute-stack-1`: `border-radius: 26px; transform: translate(3.5px, 3.5px) rotate(1.6deg)`).
  - `thick` (`10+ pgs`): 2 backing cards (`.cute-stack-1` + `.cute-stack-2`: `border-radius: 26px; transform: translate(7px, 7px) rotate(3.2deg)`).
- **Hover / Armed Animation (`260ms cubic-bezier(0.22, 1, 0.36, 1)`)**:
  - Top card straightens & lifts: `perspective(700px) rotateX(var(--tilt-x, 2deg)) rotateY(var(--tilt-y, -2deg)) rotate(0deg) translateY(-5px)`.
  - `.cute-stack-1` fans to `translate(4.5px, 4px) rotate(2.1deg)`.
  - `.cute-stack-2` fans to `translate(9px, 8px) rotate(4.2deg)`.
- **Card Anatomy**:
  - **Top row (`.cute-sheet-top`)**: Type pill (`PDF` / `DOCX` / `NOTE`, `Spline Sans Mono`, `9.5px`, `padding: 2px 8px`, `border-radius: 999px`) + page label (`p. 1`, `Spline Sans Mono`, `9.5px`).
  - **Cover canvas (`.cute-sheet-canvas`)**: `margin: 10px 0 8px; border-radius: 14px; padding: 10px;`. Displays live cached front-page PNG (`object-fit: cover`) OR ruled lines / dotted rows / SVG flow / flower doodle fallback.
  - **Footer (`.cute-sheet-footer`)**: 2-line clamped title (`13px` SemiBold), subtitle (`10.5px`, e.g. `Cached cover` / `Single sheet` / timestamp), page count badge (`14 pgs`, `Spline Sans Mono`, `9.5px`).
- **Surface Gradients**:
  - **AMOLED**: Sheet `#181C24 → #101319` (`border: 1px solid rgba(255,255,255,0.12)`, top `rgba(255,255,255,0.22)`), Stack 1 `#191D26 → #11141B`, Stack 2 `#13161D → #0D0F14`.
  - **Light**: Sheet `#FFFFFF → #FAFBFD` (`border: 1px solid rgba(15,23,42,0.08)`, soft slate shadow `0 14px 28px -8px rgba(15,23,42,0.10)`), Stack 1 `#F8FAFC → #F1F5F9`, Stack 2 `#F1F5F9 → #E8EEF5`.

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
