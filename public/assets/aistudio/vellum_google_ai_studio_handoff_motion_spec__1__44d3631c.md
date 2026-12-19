# Vellum — Google AI Studio Handoff (AMOLED & Light Folders + Files)

This document contains the complete **code**, **theme properties**, and **animations** for both **AMOLED** and **Light** frosted-glass 3D folders, ready to paste into Google AI Studio alongside the downloadable PNG references on the canvas.

---

## 1. Downloadable Reference Images on Canvas
Select any of these image nodes and press **Download** (`Shift+D`) in the canvas toolbar:
- **AMOLED Folders**: `Vellum Folders (AMOLED)`
- **Light Folders**: `Vellum Folders (Light)`
- **AMOLED Files**: `Vellum Files (AMOLED)`
- **Light Files**: `Vellum Files (Light)`

You can also inspect or export the full live code directly from `Vellum — WebView Browser Pane (AMOLED & Light)` and `Vellum — WebView Browser Pane (Light)` using **View Code** (`Shift+C`) or **Export → Google AI Studio** (`Cmd/Ctrl+Shift+E`).

---

## 2. Complete Folder HTML Structure

```html
<div class="folder-cell">
  <div class="glow-sage"></div>
  <div class="folder-3d" data-folder="onboarding" role="button" tabindex="0" aria-label="Onboarding folder, 4 Files">
    <!-- Layer 1: SVG Tabbed Backplate -->
    <div class="folder-tab-backplate">
      <svg viewBox="0 0 192 162" fill="none" xmlns="http://www.w3.org/2000/svg" preserveAspectRatio="none">
        <path class="folder-tab-fill" d="M 16 2 H 68 C 82 2, 88 18, 104 18 H 176 C 185 18, 190 24, 190 32 V 146 C 190 154, 185 160, 176 160 H 16 C 7 160, 2 154, 2 146 V 16 C 2 8, 7 2, 16 2 Z"/>
      </svg>
    </div>

    <!-- Layer 2: Peeking File Cards (empty when 0 Files) -->
    <div class="folder-files-layer"></div>

    <!-- Layer 3: Frosted-Glass Front Flap -->
    <div class="folder-front-glass">
      <span class="folder-title">Onboarding</span>
      <span class="folder-count">4 Files</span>
    </div>
  </div>
</div>
```

---

## 3. Complete Folder CSS (AMOLED + Light Properties & Transitions)

```css
/* =========================================================
   FOLDER CONTAINER & 3D TILT ANIMATION
   ========================================================= */
.folder-cell {
  position: relative;
  width: 100%;
  display: flex;
  justify-content: center;
}

.folder-3d {
  position: relative;
  width: 100%;
  max-width: 204px;
  aspect-ratio: 204 / 174;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  cursor: pointer;
  user-select: none;
  transform-style: preserve-3d;
  transform: perspective(680px) rotateX(var(--tilt-x, 0deg)) rotateY(var(--tilt-y, 0deg));
  transition: transform 200ms cubic-bezier(0.22, 1, 0.36, 1);
}

.folder-3d:hover {
  transform: perspective(680px) rotateX(var(--tilt-x, 0deg)) rotateY(var(--tilt-y, 0deg)) translateY(-3px);
}

/* =========================================================
   AMOLED COLOR TOKENS PER FOLDER
   ========================================================= */
.folder-3d[data-folder="onboarding"] {
  --backplate-fill: #243D30;
  --backplate-stroke: rgba(167, 224, 194, 0.22);
  --edge-tint: rgba(158, 224, 190, 0.05);
  --bottom-caustic: rgba(130, 212, 170, 0.04);
  --border-tint: rgba(167, 224, 194, 0.14);
  --vignette-mid: rgba(140, 210, 175, 0.0);
  --vignette-edge: rgba(180, 238, 208, 0.04);
}
.folder-3d[data-folder="integrations"] {
  --backplate-fill: #213447;
  --backplate-stroke: rgba(142, 198, 248, 0.22);
  --edge-tint: rgba(128, 190, 245, 0.05);
  --bottom-caustic: rgba(93, 164, 232, 0.04);
  --border-tint: rgba(142, 198, 248, 0.14);
  --vignette-mid: rgba(128, 190, 245, 0.0);
  --vignette-edge: rgba(176, 218, 252, 0.04);
}
.folder-3d[data-folder="documents"] {
  --backplate-fill: #45301C;
  --backplate-stroke: rgba(248, 196, 128, 0.22);
  --edge-tint: rgba(245, 184, 108, 0.05);
  --bottom-caustic: rgba(235, 148, 72, 0.04);
  --border-tint: rgba(248, 196, 128, 0.14);
  --vignette-mid: rgba(245, 184, 108, 0.0);
  --vignette-edge: rgba(252, 214, 160, 0.04);
}
.folder-3d[data-folder="xyz"] {
  --backplate-fill: #232730;
  --backplate-stroke: rgba(255, 255, 255, 0.16);
  --edge-tint: rgba(255, 255, 255, 0.04);
  --bottom-caustic: rgba(255, 255, 255, 0.03);
  --border-tint: rgba(255, 255, 255, 0.12);
  --vignette-mid: rgba(255, 255, 255, 0.0);
  --vignette-edge: rgba(255, 255, 255, 0.04);
}

/* =========================================================
   BACKPLATE, PEEKING CARDS & FROSTED FRONT FLAP (AMOLED)
   ========================================================= */
.folder-tab-backplate {
  position: absolute;
  inset: 6px;
  z-index: 1;
  pointer-events: none;
  filter: drop-shadow(0 8px 18px rgba(0, 0, 0, 0.9));
}
.folder-tab-backplate svg { width: 100%; height: 100%; display: block; }
.folder-tab-fill {
  fill: var(--backplate-fill, #121418);
  stroke: var(--backplate-stroke, rgba(255, 255, 255, 0.20));
  stroke-width: 1.25;
  transition: fill 260ms ease, stroke 260ms ease;
}

.folder-files-layer {
  position: absolute;
  top: 0; left: 12px; right: 12px; bottom: 8px;
  z-index: 2;
  pointer-events: none;
}
.folder-file-card {
  position: absolute;
  left: 50%; bottom: 0;
  width: 81%; height: 82%;
  border-radius: 12px;
  overflow: hidden;
  transform-origin: bottom center;
  box-shadow:
    inset 0 1.5px 0 rgba(255, 255, 255, 0.55),
    0 -4px 12px rgba(0, 0, 0, 0.65),
    0 6px 16px rgba(0, 0, 0, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.32);
  transition: transform 320ms cubic-bezier(0.22, 1, 0.36, 1), box-shadow 200ms ease;
  pointer-events: auto;
  cursor: pointer;
}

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
  background: linear-gradient(
    180deg,
    rgba(255, 255, 255, 0.05) 0%,
    rgba(8, 10, 13, 0.42) 44%,
    rgba(6, 8, 11, 0.86) 100%
  );
  border: 1px solid var(--border-tint, rgba(255, 255, 255, 0.14));
  border-top: 1.5px solid rgba(255, 255, 255, 0.38);
  box-shadow:
    inset 0 1px 1px rgba(255, 255, 255, 0.42),
    inset 2px 0 6px var(--edge-tint, rgba(255, 255, 255, 0.05)),
    inset -2px 0 6px var(--edge-tint, rgba(255, 255, 255, 0.05)),
    inset 0 -3px 8px var(--bottom-caustic, rgba(255, 255, 255, 0.04)),
    0 10px 22px -4px rgba(0, 0, 0, 0.92);
  transition: transform 300ms cubic-bezier(0.22, 1, 0.36, 1), backdrop-filter 260ms ease;
}
.folder-3d:hover .folder-front-glass {
  transform: perspective(360px) rotateX(-14deg) translateY(2px);
}
.folder-3d.is-open .folder-front-glass {
  transform: perspective(360px) rotateX(-21deg) translateY(4px);
}

/* =========================================================
   LIGHT THEME OVERRIDES (MILKY WHITE FROSTED GLASS)
   ========================================================= */
.vellum-light .folder-tab-backplate {
  filter: drop-shadow(0 8px 16px rgba(15, 23, 42, 0.12));
}
.vellum-light .folder-tab-fill {
  fill: rgba(220, 226, 234, 0.92);
  stroke: rgba(255, 255, 255, 0.95);
}
.vellum-light .folder-file-card {
  box-shadow:
    0 -2px 10px rgba(15, 23, 42, 0.14),
    0 4px 12px rgba(15, 23, 42, 0.18);
  border-color: rgba(255, 255, 255, 0.72);
}
.vellum-light .folder-front-glass {
  backdrop-filter: blur(var(--glass-blur, 22px)) saturate(1.65);
  -webkit-backdrop-filter: blur(var(--glass-blur, 22px)) saturate(1.65);
  background: linear-gradient(
    180deg,
    rgba(255, 255, 255, 0.38) 0%,
    rgba(248, 250, 252, 0.28) 46%,
    rgba(255, 255, 255, 0.78) 100%
  );
  border: 1px solid rgba(255, 255, 255, 0.75);
  border-top: 1.5px solid rgba(255, 255, 255, 0.98);
  box-shadow:
    inset 0 1.5px 1.5px rgba(255, 255, 255, 0.95),
    inset 4px 0 10px rgba(255, 255, 255, 0.55),
    inset -4px 0 10px rgba(255, 255, 255, 0.55),
    inset 0 -8px 16px rgba(255, 255, 255, 0.65),
    0 18px 30px -8px rgba(15, 23, 42, 0.22),
    0 6px 12px -4px rgba(15, 23, 42, 0.12);
}
```

---

## 4. Folder Animations & Pointer Tilt JS

```javascript
const closedTransforms = {
  1: ['translateX(-50%) translateY(-2px) scale(1)'],
  4: [
    'translateX(-50%) translateY(-2px) scale(1)',
    'translateX(-56%) translateY(-5px) rotate(-5deg) scale(0.95)',
    'translateX(-44%) translateY(-4px) rotate(4.5deg) scale(0.95)',
    'translateX(-51%) translateY(-8px) rotate(-1.5deg) scale(0.92)'
  ]
};

const openTransforms = {
  1: ['translateX(-50%) translateY(-16px) scale(1.03)'],
  4: [
    'translateX(-50%) translateY(-12px) scale(1.02)',
    'translateX(-66%) translateY(-20px) rotate(-9deg) scale(0.97)',
    'translateX(-34%) translateY(-18px) rotate(8.5deg) scale(0.97)',
    'translateX(-52%) translateY(-26px) rotate(-3deg) scale(0.94)'
  ]
};

// Dynamic blur on open/close:
// 0 files -> 10px | 1 file -> 18px | 4 files -> 24px | open -> 14px
frontGlass.style.setProperty('--glass-blur', state.open ? '14px' : files.length === 1 ? '18px' : '24px');

// Pen & mouse 3D tilt:
el.addEventListener('pointermove', (e) => {
  if (e.pointerType !== 'pen' && e.pointerType !== 'mouse') return;
  const rect = el.getBoundingClientRect();
  const nx = (e.clientX - rect.left) / rect.width - 0.5;
  const ny = (e.clientY - rect.top) / rect.height - 0.5;
  el.style.setProperty('--tilt-y', `${(nx * 10).toFixed(2)}deg`);
  el.style.setProperty('--tilt-x', `${(-ny * 8).toFixed(2)}deg`);
});

el.addEventListener('pointerleave', () => {
  el.style.setProperty('--tilt-y', '0deg');
  el.style.setProperty('--tilt-x', '0deg');
});
```

---

## 5. File Cover Cards — Thickness & Hover Animations

- **3 Thickness States** (`data-thickness`):
  - `thick` (`10+ pgs`): `.cute-stack-1` (`translate(3.5px, 3.5px) rotate(1.6deg)`) + `.cute-stack-2` (`translate(7px, 7px) rotate(3.2deg)`)
  - `thin` (`<5 pgs`): `.cute-stack-1` only
  - `zero` (`1 pg` single sheet): no stack layers
- **Hover Animation**:
  - Card straightens from `--rest-rot` (`-1deg` / `0.8deg` / `-0.6deg` / `1.2deg`) to `0deg` and lifts `translateY(-5px)` over `260ms cubic-bezier(0.22, 1, 0.36, 1)`.
  - Stack layers fan outward: `.cute-stack-1` → `translate(4.5px, 4px) rotate(2.1deg)`, `.cute-stack-2` → `translate(9px, 8px) rotate(4.2deg)`.
