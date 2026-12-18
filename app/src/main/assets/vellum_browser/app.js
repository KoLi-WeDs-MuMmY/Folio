(() => {
  const LONG_PRESS_MS = 480;
  const MOVE_CANCEL_PX = 12;

  const folderInteractionState = {};
  let currentSnapshot = null;
  let lastRenderedHash = null;
  let foldersCollapsed = false;

  function bridge() {
    return window.VellumBridge || null;
  }

  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function attachLongPressAndTap(el, onTap, onLongPress, onPressStart, onPressEnd) {
    let timerId = null;
    let startX = 0;
    let startY = 0;
    let longPressTriggered = false;
    let activePointerId = null;

    function clearTimer() {
      if (timerId !== null) {
        clearTimeout(timerId);
        timerId = null;
      }
      if (onPressEnd) onPressEnd();
    }

    el.addEventListener('pointerdown', (e) => {
      if (e.button !== 0 && e.pointerType === 'mouse') return;
      activePointerId = e.pointerId;
      startX = e.clientX;
      startY = e.clientY;
      longPressTriggered = false;
      if (onPressStart) onPressStart();

      timerId = setTimeout(() => {
        longPressTriggered = true;
        timerId = null;
        if (onPressEnd) onPressEnd();
        if (onLongPress) onLongPress(e);
      }, LONG_PRESS_MS);
    });

    el.addEventListener('pointermove', (e) => {
      if (activePointerId !== e.pointerId || timerId === null) return;
      const dx = e.clientX - startX;
      const dy = e.clientY - startY;
      if (Math.hypot(dx, dy) > MOVE_CANCEL_PX) {
        clearTimer();
      }
    });

    el.addEventListener('pointerup', (e) => {
      if (activePointerId === e.pointerId) {
        activePointerId = null;
      }
      clearTimer();
    });

    el.addEventListener('pointercancel', () => {
      activePointerId = null;
      clearTimer();
    });

    el.addEventListener('contextmenu', (e) => {
      e.preventDefault();
    });

    el.addEventListener('click', (e) => {
      if (longPressTriggered) {
        e.preventDefault();
        e.stopPropagation();
        longPressTriggered = false;
        return;
      }
      if (onTap) onTap(e);
    });

    el.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        if (onTap) onTap(e);
      }
    });
  }

  function buildPeekingFallbackHtml(sheet, folderVariant) {
    const title = escapeHtml(sheet.title || 'Untitled');
    const pill = escapeHtml(sheet.typePill || 'NOTE');
    const preset = Number(sheet.presetIndex || 0) % 4;

    if (folderVariant === 'onboarding') {
      if (preset === 0) {
        return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#6fa388 0%,#355746 58%,#17261f 100%);padding:10px;position:relative;">
          <div style="font-size:10px;font-weight:600;color:#07100c;margin-bottom:4px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</div>
          <svg viewBox="0 0 120 44" style="width:100%;height:38px;" fill="none">
            <rect x="2" y="2" width="40" height="22" rx="4" stroke="#07100c" stroke-width="1.6"/>
            <path d="M52 14 Q80 2 112 20" stroke="#d3fae4" stroke-width="1.8" stroke-linecap="round"/>
            <circle cx="96" cy="24" r="8" fill="rgba(211,250,228,0.35)" stroke="#07100c" stroke-width="1.4"/>
          </svg>
        </div>`;
      }
      if (preset === 1) {
        return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#e9ecef 0%,#aeb8c2 100%);padding:10px;position:relative;">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
            <div style="width:48px;height:5px;border-radius:99px;background:#2c4d3e;"></div>
            <span style="font-size:8px;font-weight:700;padding:2px 6px;border-radius:99px;background:#de3730;color:#fff;">${pill}</span>
          </div>
          <div style="width:88%;height:4px;border-radius:99px;background:rgba(0,0,0,0.22);margin-bottom:4px;"></div>
          <div style="width:72%;height:4px;border-radius:99px;background:rgba(0,0,0,0.16);"></div>
        </div>`;
      }
      if (preset === 2) {
        return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#1f352b 0%,#0f1a15 100%);padding:10px;">
          <div style="width:36px;height:4px;border-radius:99px;background:#5b7e6c;margin-bottom:8px;"></div>
          <div style="width:80%;height:5px;border-radius:99px;background:rgba(255,255,255,0.25);margin-bottom:5px;"></div>
          <div style="width:65%;height:5px;border-radius:99px;background:rgba(255,255,255,0.15);"></div>
        </div>`;
      }
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#d3fae4 0%,#5b7e6c 100%);padding:10px;">
        <div style="width:52px;height:5px;border-radius:99px;background:#14241c;margin-bottom:6px;"></div>
      </div>`;
    }

    if (folderVariant === 'integrations') {
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#254463 0%,#1d344d 58%,#0f1c29 100%);padding:10px;display:flex;flex-direction:column;align-items:center;">
        <div style="width:100%;display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;gap:4px;">
          <span style="font-size:9px;font-weight:600;color:#f5f5f7;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</span>
          <span style="font-size:8px;font-weight:700;padding:1px 5px;border-radius:99px;background:#0e1b29;color:#f5f5f7;flex-shrink:0;">${pill}</span>
        </div>
        <svg viewBox="0 0 110 52" style="width:96px;height:46px;" fill="none">
          <rect x="31" y="2" width="48" height="14" rx="5" stroke="#f5f5f7" stroke-width="1.6"/>
          <line x1="55" y1="16" x2="55" y2="27" stroke="#f5f5f7" stroke-width="1.5"/>
          <polygon points="55,27 70,38 55,49 40,38" stroke="#d3fae4" stroke-width="1.5" fill="rgba(211,250,228,0.18)"/>
        </svg>
      </div>`;
    }

    if (folderVariant === 'terracotta') {
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#c87b69 0%,#8c4f41 58%,#331b16 100%);padding:10px;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;gap:4px;">
          <span style="font-size:10px;font-weight:600;color:#140907;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</span>
          <span style="font-size:8px;font-weight:700;padding:1px 5px;border-radius:99px;background:#140907;color:#fce7e2;flex-shrink:0;">${pill}</span>
        </div>
        <div style="width:85%;height:4px;border-radius:99px;background:rgba(255,240,235,0.45);margin-bottom:4px;"></div>
        <div style="width:65%;height:4px;border-radius:99px;background:rgba(255,240,235,0.30);"></div>
      </div>`;
    }

    // Default / documents (warm amber)
    if (preset === 0) {
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#d99b52 0%,#8c6b43 55%,#3b2a17 100%);padding:10px;position:relative;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;gap:4px;">
          <span style="font-size:10px;font-weight:600;color:#140e07;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</span>
          <span style="font-size:8px;font-weight:700;padding:1px 5px;border-radius:99px;background:#140e07;color:#f5e6d3;flex-shrink:0;">${pill}</span>
        </div>
        <div style="height:2px;background:rgba(20,14,7,0.25);margin-bottom:6px;"></div>
        <div style="width:85%;height:4px;border-radius:99px;background:rgba(255,245,230,0.45);margin-bottom:4px;"></div>
        <div style="width:68%;height:4px;border-radius:99px;background:rgba(255,245,230,0.32);"></div>
      </div>`;
    }
    if (preset === 1) {
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#f5efe6 0%,#d8cbb8 100%);padding:10px;position:relative;">
        <div style="position:absolute;left:18px;top:0;bottom:0;width:1px;background:rgba(222,55,48,0.4);"></div>
        <div style="margin-left:14px;width:72%;height:4px;border-radius:99px;background:rgba(0,0,0,0.2);margin-bottom:6px;"></div>
        <div style="margin-left:14px;width:60%;height:4px;border-radius:99px;background:rgba(0,0,0,0.14);"></div>
      </div>`;
    }
    return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#4a3623 0%,#1f160e 100%);padding:10px;">
      <div style="width:42px;height:5px;border-radius:99px;background:#d99b52;margin-bottom:6px;"></div>
      <div style="width:80%;height:4px;border-radius:99px;background:rgba(255,255,255,0.22);"></div>
    </div>`;
  }

  function buildPeekingSheetHtml(sheet, folderVariant) {
    if (!sheet.coverUrl) {
      return buildPeekingFallbackHtml(sheet, folderVariant);
    }
    const headerColors = {
      onboarding: { bg: '#63947A', fg: '#07100c', pillBg: '#17261f', pillFg: '#d3fae4' },
      integrations: { bg: '#254463', fg: '#f5f5f7', pillBg: '#0e1b29', pillFg: '#f5f5f7' },
      documents: { bg: '#d99b52', fg: '#140e07', pillBg: '#140e07', pillFg: '#f5e6d3' },
      terracotta: { bg: '#c87b69', fg: '#140907', pillBg: '#140907', pillFg: '#fce7e2' },
      xyz: { bg: '#3A3D45', fg: '#F5F5F7', pillBg: '#1A1D24', pillFg: '#F5F5F7' }
    }[folderVariant] || { bg: '#63947A', fg: '#07100c', pillBg: '#17261f', pillFg: '#d3fae4' };

    const title = escapeHtml(sheet.title || 'Untitled');
    const pill = escapeHtml(sheet.typePill || 'NOTE');
    const coverUrl = escapeHtml(sheet.coverUrl);

    return `<div style="width:100%;height:100%;display:flex;flex-direction:column;background:${headerColors.bg};">
      <div style="padding:7px 9px 6px;display:flex;justify-content:space-between;align-items:center;gap:4px;flex-shrink:0;">
        <span style="font-size:9.5px;font-weight:600;color:${headerColors.fg};white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</span>
        <span style="font-size:7.5px;font-weight:700;padding:1.5px 5px;border-radius:99px;background:${headerColors.pillBg};color:${headerColors.pillFg};flex-shrink:0;">${pill}</span>
      </div>
      <div style="flex:1;min-height:0;overflow:hidden;background:#F7F1E5;">
        <img src="${coverUrl}" alt="" style="width:100%;height:100%;object-fit:cover;display:block;" loading="eager" decoding="async">
      </div>
    </div>`;
  }

  function renderFolderPeekingSheets(folderEl, folder, frostedIntensity, frostedBlurEnabled) {
    const sheets = folder.peekingSheets || [];
    const state = folderInteractionState[folder.id] || { open: false, offset: 0 };
    folderInteractionState[folder.id] = state;

    const filesLayer = folderEl.querySelector('.folder-files-layer');
    const frontGlass = folderEl.querySelector('.folder-front-glass');
    if (!filesLayer || !frontGlass) return;

    folderEl.classList.toggle('is-open', state.open && sheets.length > 0);
    filesLayer.innerHTML = '';

    const intensityScale = frostedBlurEnabled
      ? Math.max(0.35, Math.min(1.4, Number(frostedIntensity || 0.72) / 0.72))
      : 0.25;

    if (sheets.length === 0) {
      frontGlass.style.setProperty('--glass-blur', `${Math.max(3, Math.round(10 * intensityScale))}px`);
      return;
    }

    const baseBlur = state.open ? 14 : sheets.length === 1 ? 18 : 24;
    frontGlass.style.setProperty('--glass-blur', `${Math.max(4, Math.round(baseBlur * intensityScale))}px`);

    const closedTransforms = {
      1: ['translateX(-50%) translateY(-2px) scale(1)'],
      2: [
        'translateX(-50%) translateY(-2px) scale(1)',
        'translateX(-56%) translateY(-5px) rotate(-5deg) scale(0.95)'
      ],
      3: [
        'translateX(-50%) translateY(-2px) scale(1)',
        'translateX(-56%) translateY(-5px) rotate(-5deg) scale(0.95)',
        'translateX(-44%) translateY(-4px) rotate(4.5deg) scale(0.95)'
      ],
      4: [
        'translateX(-50%) translateY(-2px) scale(1)',
        'translateX(-56%) translateY(-5px) rotate(-5deg) scale(0.95)',
        'translateX(-44%) translateY(-4px) rotate(4.5deg) scale(0.95)',
        'translateX(-51%) translateY(-8px) rotate(-1.5deg) scale(0.92)'
      ]
    };

    const openTransforms = {
      1: ['translateX(-50%) translateY(-16px) scale(1.03)'],
      2: [
        'translateX(-50%) translateY(-12px) scale(1.02)',
        'translateX(-64%) translateY(-20px) rotate(-8.5deg) scale(0.97)'
      ],
      3: [
        'translateX(-50%) translateY(-12px) scale(1.02)',
        'translateX(-66%) translateY(-20px) rotate(-9deg) scale(0.97)',
        'translateX(-34%) translateY(-18px) rotate(8.5deg) scale(0.97)'
      ],
      4: [
        'translateX(-50%) translateY(-12px) scale(1.02)',
        'translateX(-66%) translateY(-20px) rotate(-9deg) scale(0.97)',
        'translateX(-34%) translateY(-18px) rotate(8.5deg) scale(0.97)',
        'translateX(-52%) translateY(-26px) rotate(-3deg) scale(0.94)'
      ]
    };

    const countKey = Math.min(4, Math.max(1, sheets.length));
    const transforms = (state.open ? openTransforms : closedTransforms)[countKey];

    for (let i = Math.min(3, sheets.length - 1); i >= 0; i--) {
      const idx = (i + state.offset) % sheets.length;
      const sheet = sheets[idx];
      const card = document.createElement('div');
      card.className = 'folder-file-card';
      card.style.transform = transforms[i] || transforms[0];
      card.style.zIndex = String(10 - i);
      card.innerHTML = buildPeekingSheetHtml(sheet, folder.variant);
      card.addEventListener('click', (e) => {
        e.stopPropagation();
        if (i === 0) {
          if (bridge()) bridge().onOpenFolder(folder.id);
        } else {
          state.offset = idx;
          state.open = true;
          state.openLocked = true;
          renderFolderPeekingSheets(folderEl, folder, frostedIntensity, frostedBlurEnabled);
        }
      });
      filesLayer.appendChild(card);
    }
  }

  function createFolderCell(folder, frostedIntensity, frostedBlurEnabled) {
    const glowClassMap = {
      onboarding: 'glow-sage',
      integrations: 'glow-slate',
      documents: 'glow-amber',
      terracotta: 'glow-terracotta',
      xyz: 'glow-neutral'
    };
    const glassClassMap = {
      onboarding: 'folder-glass-sage',
      integrations: 'folder-glass-slate',
      documents: 'folder-glass-amber',
      terracotta: 'folder-glass-terracotta',
      xyz: 'folder-glass-neutral'
    };

    const variant = folder.variant || 'xyz';
    const glowClass = glowClassMap[variant] || 'glow-neutral';
    const glassClass = glassClassMap[variant] || 'folder-glass-neutral';
    const fileLabel = folder.fileCount === 1 ? '1 File' : `${folder.fileCount} Files`;

    const cell = document.createElement('div');
    cell.className = 'folder-cell';

    const glow = document.createElement('div');
    glow.className = `folder-glow-pool ${glowClass}`;
    cell.appendChild(glow);

    const folder3d = document.createElement('div');
    folder3d.className = 'folder-3d';
    folder3d.dataset.folder = variant;
    folder3d.setAttribute('role', 'button');
    folder3d.setAttribute('tabindex', '0');
    folder3d.setAttribute('aria-label', `${folder.name} folder, ${fileLabel}`);

    folder3d.innerHTML = `
      <div class="folder-tab-backplate">
        <svg viewBox="0 0 192 162" fill="none" xmlns="http://www.w3.org/2000/svg" preserveAspectRatio="none">
          <path class="folder-tab-fill" d="M 16 2 H 68 C 82 2, 88 18, 104 18 H 176 C 185 18, 190 24, 190 32 V 146 C 190 154, 185 160, 176 160 H 16 C 7 160, 2 154, 2 146 V 16 C 2 8, 7 2, 16 2 Z"></path>
        </svg>
      </div>
      <div class="folder-files-layer"></div>
      <div class="folder-front-glass ${glassClass}">
        <span class="folder-title">${escapeHtml(folder.name)}</span>
        <span class="folder-count">${escapeHtml(fileLabel)}</span>
      </div>
    `;

    renderFolderPeekingSheets(folder3d, folder, frostedIntensity, frostedBlurEnabled);

    attachLongPressAndTap(
      folder3d,
      () => {
        if (bridge()) bridge().onOpenFolder(folder.id);
      },
      () => {
        if (bridge()) bridge().onFolderLongPress(folder.id);
      },
      () => {
        if (folder.fileCount > 0) {
          const prev = folderInteractionState[folder.id] || { offset: 0, open: false, openLocked: false };
          prev.open = true;
          folderInteractionState[folder.id] = prev;
          renderFolderPeekingSheets(folder3d, folder, frostedIntensity, frostedBlurEnabled);
        }
      },
      () => {
        const st = folderInteractionState[folder.id];
        if (folder.fileCount > 0 && st && !st.openLocked) {
          st.open = false;
          renderFolderPeekingSheets(folder3d, folder, frostedIntensity, frostedBlurEnabled);
        }
      }
    );

    folder3d.addEventListener('pointermove', (e) => {
      if (e.pointerType !== 'pen' && e.pointerType !== 'mouse') return;
      const rect = folder3d.getBoundingClientRect();
      const nx = (e.clientX - rect.left) / rect.width - 0.5;
      const ny = (e.clientY - rect.top) / rect.height - 0.5;
      folder3d.style.setProperty('--tilt-y', `${(nx * 10).toFixed(2)}deg`);
      folder3d.style.setProperty('--tilt-x', `${(-ny * 8).toFixed(2)}deg`);
    });

    folder3d.addEventListener('pointerleave', () => {
      folder3d.style.setProperty('--tilt-y', '0deg');
      folder3d.style.setProperty('--tilt-x', '0deg');
      const st = folderInteractionState[folder.id];
      if (st && st.openLocked) {
        st.openLocked = false;
        st.open = false;
        renderFolderPeekingSheets(folder3d, folder, frostedIntensity, frostedBlurEnabled);
      }
    });

    cell.appendChild(folder3d);
    return cell;
  }

  function buildFileCanvasInnerHtml(doc) {
    if (doc.coverUrl) {
      return `<img class="cute-cover-img" src="${escapeHtml(doc.coverUrl)}" alt="" loading="eager" decoding="async" onerror="this.parentElement.classList.remove('has-cover'); this.parentElement.classList.add('cute-ruled'); this.parentElement.innerHTML='<div class=\\'cute-lines-col\\'><div class=\\'cute-line\\' style=\\'width:48%;background:var(--cute-accent);opacity:0.75;\\'></div><div class=\\'cute-line\\' style=\\'width:86%;\\'></div><div class=\\'cute-line\\' style=\\'width:72%;\\'></div><div class=\\'cute-line\\' style=\\'width:80%;\\'></div></div>';">`;
    }

    if (doc.doodleKind === 'ruled_dots') {
      return `<div class="cute-dots-col">
        <div class="cute-dot-row"><span class="cute-dot"></span><div class="cute-line" style="width: 74%;"></div></div>
        <div class="cute-dot-row"><span class="cute-dot" style="opacity: 0.7;"></span><div class="cute-line" style="width: 62%;"></div></div>
        <div class="cute-dot-row"><span class="cute-dot" style="opacity: 0.45;"></span><div class="cute-line" style="width: 80%;"></div></div>
      </div>`;
    }

    if (doc.doodleKind === 'flow') {
      return `<svg class="cute-svg-flow" viewBox="0 0 120 96" fill="none">
        <path class="cute-doodle-stroke" d="M22 70 C 16 48, 52 50, 48 30 C 44 12, 84 14, 94 34 C 102 50, 74 62, 86 78" stroke="#7E8594" stroke-width="2" stroke-linecap="round"></path>
        <circle class="cute-doodle-accent" cx="48" cy="30" r="6" stroke="#7EB396" stroke-width="2" fill="rgba(126,179,150,0.18)"></circle>
        <circle class="cute-doodle-accent" cx="86" cy="78" r="5" stroke="#7EB396" stroke-width="2" fill="rgba(126,179,150,0.18)"></circle>
        <circle class="cute-doodle-stroke" cx="22" cy="70" r="4" stroke="#7E8594" stroke-width="1.8"></circle>
      </svg>`;
    }

    if (doc.doodleKind === 'flower') {
      return `<svg class="cute-svg-flower" viewBox="0 0 100 100" fill="none">
        <circle class="cute-doodle-stroke" cx="50" cy="38" r="6" stroke="#9A9FA8" stroke-width="1.8"></circle>
        <path class="cute-doodle-stroke" d="M50 32 C44 16, 56 16, 50 32 Z" stroke="#9A9FA8" stroke-width="1.7" stroke-linejoin="round"></path>
        <path class="cute-doodle-stroke" d="M56 36 C72 26, 74 38, 56 40 Z" stroke="#9A9FA8" stroke-width="1.7" stroke-linejoin="round"></path>
        <path class="cute-doodle-stroke" d="M54 43 C68 54, 58 62, 49 44 Z" stroke="#9A9FA8" stroke-width="1.7" stroke-linejoin="round"></path>
        <path class="cute-doodle-stroke" d="M46 43 C34 56, 28 46, 44 40 Z" stroke="#9A9FA8" stroke-width="1.7" stroke-linejoin="round"></path>
        <path class="cute-doodle-stroke" d="M44 36 C28 28, 34 18, 47 33 Z" stroke="#9A9FA8" stroke-width="1.7" stroke-linejoin="round"></path>
        <path class="cute-doodle-stroke" d="M50 44 Q49 66 50 84" stroke="#9A9FA8" stroke-width="1.8" stroke-linecap="round"></path>
        <path class="cute-doodle-stroke" d="M50 74 C36 74, 30 64, 42 64 C47 64, 49 70, 50 74 Z" stroke="#9A9FA8" stroke-width="1.7" stroke-linejoin="round"></path>
        <path class="cute-doodle-stroke" d="M50 74 C64 74, 70 64, 58 64 C53 64, 51 70, 50 74 Z" stroke="#9A9FA8" stroke-width="1.7" stroke-linejoin="round"></path>
      </svg>`;
    }

    return `<div class="cute-lines-col">
      <div class="cute-line" style="width: 48%; background: var(--cute-accent); opacity: 0.75;"></div>
      <div class="cute-line" style="width: 86%;"></div>
      <div class="cute-line" style="width: 72%;"></div>
      <div class="cute-line" style="width: 80%;"></div>
      <div class="cute-line" style="width: 58%;"></div>
    </div>`;
  }

  function createFileCard(doc) {
    const wrap = document.createElement('div');
    wrap.className = 'cute-file-wrap';

    const card = document.createElement('div');
    card.className = 'cute-file-card';
    card.dataset.accent = doc.accent || 'note';
    card.dataset.thickness = doc.thickness || 'zero';
    card.style.setProperty('--rest-rot', doc.restRot || '0deg');
    card.setAttribute('role', 'button');
    card.setAttribute('tabindex', '0');
    card.setAttribute('aria-label', `${doc.title}, ${doc.typePill}, ${doc.pagesBadge}`);

    const canvasClasses = ['cute-sheet-canvas'];
    if (doc.coverUrl) {
      canvasClasses.push('has-cover');
    } else if (doc.doodleKind === 'flow' || doc.doodleKind === 'flower') {
      canvasClasses.push('center-svg');
    } else {
      canvasClasses.push('cute-ruled');
    }

    card.innerHTML = `
      <div class="cute-file-glow"></div>
      <div class="cute-stack-2"></div>
      <div class="cute-stack-1"></div>
      <div class="cute-sheet">
        <div class="cute-sheet-top">
          <span class="cute-type-pill">${escapeHtml(doc.typePill || 'NOTE')}</span>
          <span class="cute-page-label">${escapeHtml(doc.pageLabel || 'p. 1')}</span>
        </div>
        <div class="${canvasClasses.join(' ')}">
          ${buildFileCanvasInnerHtml(doc)}
        </div>
        <div class="cute-sheet-footer">
          <div class="cute-file-title">${escapeHtml(doc.title || 'Untitled Note')}</div>
          <div class="cute-file-sub">
            <span>${escapeHtml(doc.subtitle || 'Cached cover')}</span>
            <span class="cute-pgs-badge">${escapeHtml(doc.pagesBadge || '1 pg')}</span>
          </div>
        </div>
      </div>
    `;

    attachLongPressAndTap(
      card,
      () => {
        if (bridge()) bridge().onOpenDocument(doc.id);
      },
      () => {
        if (bridge()) bridge().onDocumentLongPress(doc.id);
      }
    );

    card.addEventListener('pointermove', (e) => {
      if (e.pointerType !== 'pen' && e.pointerType !== 'mouse') return;
      const rect = card.getBoundingClientRect();
      const x = (e.clientX - rect.left) / rect.width - 0.5;
      const y = (e.clientY - rect.top) / rect.height - 0.5;
      card.style.setProperty('--tilt-x', `${(-y * 8).toFixed(2)}deg`);
      card.style.setProperty('--tilt-y', `${(x * 10).toFixed(2)}deg`);
    });

    card.addEventListener('pointerleave', () => {
      card.style.setProperty('--tilt-x', '0deg');
      card.style.setProperty('--tilt-y', '0deg');
    });

    wrap.appendChild(card);
    return wrap;
  }

  function applyFilesViewMode(mode) {
    const container = document.getElementById('files-container');
    const gridBtn = document.getElementById('btn-grid-view');
    const listBtn = document.getElementById('btn-list-view');
    if (!container || !gridBtn || !listBtn) return;

    const isList = mode === 'list';
    container.className = isList ? 'vellum-files-list' : 'vellum-grid';
    gridBtn.classList.toggle('is-active', !isList);
    listBtn.classList.toggle('is-active', isList);
    gridBtn.setAttribute('aria-pressed', String(!isList));
    listBtn.setAttribute('aria-pressed', String(isList));
  }

  function renderSnapshot(snapshot) {
    if (!snapshot) return;
    if (snapshot.snapshotHash && snapshot.snapshotHash === lastRenderedHash) {
      window.setTheme(snapshot.themeMode || 'amoled');
      return;
    }
    lastRenderedHash = snapshot.snapshotHash || null;
    currentSnapshot = snapshot;

    window.setTheme(snapshot.themeMode || 'amoled');

    // Tag filter bar
    const tagBar = document.getElementById('tag-filter-bar');
    const tagChip = document.getElementById('tag-filter-chip');
    if (snapshot.selectedTag) {
      tagBar.hidden = false;
      tagChip.textContent = `#${snapshot.selectedTag} ×`;
    } else {
      tagBar.hidden = true;
    }

    // Active subfolder banner (shown when inside a folder with no child folders)
    const banner = document.getElementById('active-folder-banner');
    if (snapshot.showActiveFolderBanner && snapshot.activeFolder) {
      banner.hidden = false;
      document.getElementById('banner-folder-title').textContent = snapshot.activeFolder.name;
      const count = Number(snapshot.activeFolder.fileCount || 0);
      document.getElementById('banner-folder-sub').textContent =
        count === 1 ? '1 file in this folio' : `${count} files in this folio`;
    } else {
      banner.hidden = true;
    }

    // Folders section
    const foldersSection = document.getElementById('folders-section');
    const foldersGrid = document.getElementById('folders-grid');
    const folders = snapshot.folders || [];
    if (folders.length === 0) {
      foldersSection.hidden = true;
      foldersGrid.innerHTML = '';
    } else {
      foldersSection.hidden = false;
      foldersGrid.innerHTML = '';
      folders.forEach((folder) => {
        foldersGrid.appendChild(
          createFolderCell(folder, snapshot.frostedGlassIntensity, snapshot.frostedBlurEnabled)
        );
      });
    }

    // Files section header & view mode
    const filesHeading = document.getElementById('files-heading');
    filesHeading.textContent = snapshot.isUnfiledSelected ? 'Unfiled' : 'Files';
    document.getElementById('sort-order-label').textContent = snapshot.sortOrderLabel || 'Modified';
    applyFilesViewMode(snapshot.viewMode || 'grid');

    const filesContainer = document.getElementById('files-container');
    const emptyCard = document.getElementById('files-empty');
    const files = snapshot.files || [];
    filesContainer.innerHTML = '';
    if (files.length === 0) {
      emptyCard.hidden = false;
    } else {
      emptyCard.hidden = true;
      files.forEach((doc) => {
        filesContainer.appendChild(createFileCard(doc));
      });
    }
  }

  // Wire static header controls
  document.getElementById('folders-toggle-btn').addEventListener('click', () => {
    const grid = document.getElementById('folders-grid');
    const chevron = document.getElementById('folders-chevron-icon');
    const btn = document.getElementById('folders-toggle-btn');
    foldersCollapsed = !foldersCollapsed;
    grid.hidden = foldersCollapsed;
    btn.setAttribute('aria-expanded', String(!foldersCollapsed));
    chevron.style.transform = foldersCollapsed ? 'rotate(-90deg)' : 'rotate(0deg)';
  });

  document.getElementById('btn-grid-view').addEventListener('click', () => {
    applyFilesViewMode('grid');
    if (bridge()) bridge().onSetViewMode('grid');
  });

  document.getElementById('btn-list-view').addEventListener('click', () => {
    applyFilesViewMode('list');
    if (bridge()) bridge().onSetViewMode('list');
  });

  document.getElementById('btn-sort-order').addEventListener('click', () => {
    if (bridge()) bridge().onCycleSortOrder();
  });

  document.getElementById('tag-filter-chip').addEventListener('click', () => {
    if (bridge()) bridge().onClearTag();
  });

  document.getElementById('banner-up-btn').addEventListener('click', () => {
    if (!currentSnapshot || !currentSnapshot.activeFolder) return;
    const parentId = currentSnapshot.activeFolder.parentId || '';
    if (bridge()) bridge().onOpenFolder(parentId);
  });

  document.getElementById('banner-edit-btn').addEventListener('click', () => {
    if (!currentSnapshot || !currentSnapshot.activeFolder) return;
    if (bridge()) bridge().onFolderLongPress(currentSnapshot.activeFolder.id);
  });

  /* Native Kotlin WebView theme bridge: setTheme('amoled' | 'light') */
  window.setTheme = function setTheme(mode) {
    const isLight = mode === 'light';
    document.documentElement.classList.toggle('vellum-light', isLight);
    document.documentElement.classList.toggle('dark', !isLight);
    document.body.classList.toggle('vellum-light', isLight);
  };

  /* Direct snapshot renderer pushed from Kotlin when snapshot changes */
  window.renderVellumSnapshot = function renderVellumSnapshot(payload) {
    const parsed = typeof payload === 'string' ? JSON.parse(payload) : payload;
    renderSnapshot(parsed);
  };

  /* Direct-access cached snapshot bootstrap on initial load (no JS-bridge calls!) */
  async function loadCachedSnapshot() {
    if (window.__VELLUM_BOOTSTRAP__) {
      renderSnapshot(window.__VELLUM_BOOTSTRAP__);
      return;
    }
    try {
      const resp = await fetch('/cache/snapshot.json', { cache: 'no-store' });
      if (resp.ok) {
        const snapshot = await resp.json();
        renderSnapshot(snapshot);
      }
    } catch (_) {
      // Snapshot will arrive via renderVellumSnapshot once seeded
    }
  }

  loadCachedSnapshot();
})();
