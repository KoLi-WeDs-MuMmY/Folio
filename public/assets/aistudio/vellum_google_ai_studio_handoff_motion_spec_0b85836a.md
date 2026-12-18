# Vellum — Google AI Studio Handoff & Motion Spec

This package gives you the exact **AMOLED** and **Light** visual references, fluid WebView code, and every animation, movement, and transition curve needed to build the Vellum Folders & Files browser pane in Google AI Studio.

---

## 1. Visual Assets & Code Sources on Canvas

- **Live Fluid WebView Pane (AMOLED + Light)**: `Vellum — WebView Browser Pane (AMOLED & Light)` — use **View Code** (`Shift+C`) or **Export → Google AI Studio** (`Cmd/Ctrl+Shift+E`) in the canvas toolbar to grab the full HTML/CSS/JS.
- **4 Isolated PNG References** (use **Download** `Shift+D` on each image node):
  1. `Vellum Folders (AMOLED)`
  2. `Vellum Folders (Light)`
  3. `Vellum Files (AMOLED)`
  4. `Vellum Files (Light)`

---

## 2. Frosted-Glass 3D Folders — Animations, Movements & Transitions

### Geometry & Aspect Ratio
- Folder container: `aspect-ratio: 1.42 / 1`, zero outer square border, three stacked layers:
  1. **Backplate (`z-index: 1`)**: SVG tabbed silhouette (`fill: var(--backplate-fill)`, `stroke: var(--backplate-stroke)`).
  2. **Peeking File Cards (`z-index: 2`)**: Hidden/empty when `0 Files` (`xyz` folder).
  3. **Front Frosted Flap (`z-index: 3`)**: `height: 70%`, `border-radius: 16px 16px 20px 20px`, `backdrop-filter: blur(var(--glass-blur))`.

### Motion & Transition Curves
- **Spring Ease**: `cubic-bezier(0.22, 1, 0.36, 1)` across all 3D transforms.
- **Container 3D Hover Lift**:
  - Rest: `transform: perspective(680px) rotateX(var(--tilt-x, 0deg)) rotateY(var(--tilt-y, 0deg))` (`transition: transform 200ms cubic-bezier(0.22, 1, 0.36, 1)`).
  - Hover: adds `translateY(-3px)`.
- **Pen & Mouse Pointer Tilt (`pointermove`)**:
  - Active only when `pointerType === 'pen' || pointerType === 'mouse'`.
  - Normalized cursor offset `nx, ny ∈ [-0.5, 0.5]` drives `--tilt-y: (nx * 10)deg` and `--tilt-x: (-ny * 8)deg`.
  - Resets smoothly to `0deg` on `pointerleave`.
- **Front Glass Flap Tilt & Blur Transition**:
  - Rest: `transform: perspective(360px) rotateX(-10deg)` (`transition: transform 280ms cubic-bezier(0.22, 1, 0.36, 1), backdrop-filter 240ms ease`).
  - Hover: `rotateX(-14deg) translateY(2px)`.
  - Open (`is-open` on click/tap): `rotateX(-21deg) translateY(4px)`, and `--glass-blur` drops from `18px` (multi-file) / `14px` (single-file) down to `12px` so peeking sheets sharpen as the pocket opens.
- **Peeking Sheet Fanning (Closed → Open)**:
  - `transition: transform 300ms cubic-bezier(0.22, 1, 0.36, 1), box-shadow 180ms ease`, `transform-origin: bottom center`.
  - **1-file folder**:
    - Closed: `translateX(-50%) translateY(-2px) scale(1)`
    - Open: `translateX(-50%) translateY(-14px) scale(1.03)`
  - **4-file folder**:
    - Closed: `[translateX(-50%) translateY(-2px) scale(1), translateX(-56%) translateY(-5px) rotate(-5deg) scale(0.95), translateX(-44%) translateY(-4px) rotate(4.5deg) scale(0.95), translateX(-51%) translateY(-8px) rotate(-1.5deg) scale(0.92)]`
    - Open: `[translateX(-50%) translateY(-10px) scale(1.02), translateX(-66%) translateY(-18px) rotate(-9deg) scale(0.97), translateX(-34%) translateY(-16px) rotate(8.5deg) scale(0.97), translateX(-52%) translateY(-22px) rotate(-3deg) scale(0.94)]`
  - **Card Cycling**: Tapping a background peeking sheet (`i > 0`) rotates `offset` to bring that sheet to the front; tapping the front sheet (`i === 0`) or folder body toggles `open`.

---

## 3. Tall Portrait File Cover Cards — Animations, Movements & Transitions

### Geometry & Thickness Variants
- Aspect ratio: `3 / 3.65`, `border-radius: 22px`, resting organic tilt `--rest-rot` (`-1deg`, `0.8deg`, `-0.6deg`, `1.2deg`).
- **3 Thickness States** (`data-thickness`):
  - `thick` (`10+ pgs`): both `.cute-stack-1` (`translate(3px, 3px) rotate(1.5deg)`) and `.cute-stack-2` (`translate(6px, 6px) rotate(3deg)`) visible.
  - `thin` (`<5 pgs`): `.cute-stack-1` visible, `.cute-stack-2` hidden (`opacity: 0`).
  - `zero` (`1 pg` single sheet): both stack layers hidden (`opacity: 0`).

### Motion & Transition Curves
- **Card Hover Lift & Straighten**:
  - Rest: `perspective(700px) rotateX(var(--tilt-x, 0deg)) rotateY(var(--tilt-y, 0deg)) rotate(var(--rest-rot, 0deg))` (`transition: transform 240ms cubic-bezier(0.22, 1, 0.36, 1)`).
  - Hover: straightens `rotate(0deg)` and lifts `translateY(-4px)`.
  - Pen & Mouse Tilt: `--tilt-x: (-y * 8)deg`, `--tilt-y: (x * 10)deg`.
- **Fanned Paper Stack Spread on Hover**:
  - `transition: transform 240ms cubic-bezier(0.22, 1, 0.36, 1), opacity 200ms ease`.
  - `.cute-stack-1`: `translate(3px, 3px) rotate(1.5deg)` → `translate(4px, 3.5px) rotate(2deg)`.
  - `.cute-stack-2`: `translate(6px, 6px) rotate(3deg)` → `translate(8px, 7px) rotate(4deg)`.

---

## 4. Responsive WebView & Theme Switching

- **Fluid Grid**: `grid-template-columns: repeat(auto-fill, minmax(175px, 1fr))` (`minmax(156px, 1fr)` under `480px`), `gap: 20px 18px` (`16px` under `480px`).
- **Native WebView Polish**: `user-select: none`, `-webkit-tap-highlight-color: transparent`, `overscroll-behavior: none`.
- **Kotlin Theme Bridge**: Call `webView.evaluateJavascript("window.setTheme('light')", null)` or `window.setTheme('amoled')` to switch between Pure AMOLED Black (`#000000`) and Light (`#EEF1F5`) dynamically.
