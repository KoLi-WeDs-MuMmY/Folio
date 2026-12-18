(() => {
  // Confirmed user timings: 260ms anim/drag arm, 700ms stationary options sheet
  const ANIM_DRAG_ARM_MS = 260;
  const LONG_OPTIONS_MS = 700;
  const MOVE_SLOP_PX = 10;

  const folderInteractionState = {};
  let currentSnapshot = null;
  let lastRenderedHash = null;
  let foldersCollapsed = false;
  let hasSignaledReady = false;

  // Global active drag session
  let activeDrag = null;

  function bridge() {
    return window.VellumBridge || null;
  }

  function haptic(kind) {
    try {
      if (bridge() && bridge().onHapticTick) {
        bridge().onHapticTick(kind || 'light');
      }
    } catch (_) {}
  }

  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function clearAllDropHighlights() {
    document.querySelectorAll('.folder-3d.is-drop-target').forEach((node) => {
      node.classList.remove('is-drop-target');
    });
  }

  function findDropFolderAt(clientX, clientY, draggingType, draggingId) {
    const candidates = document.querySelectorAll('.folder-3d[data-folder-id]');
    for (const node of candidates) {
      const targetId = node.dataset.folderId;
      if (draggingType === 'folder' && targetId === draggingId) continue;
      const rect = node.getBoundingClientRect();
      if (
        clientX >= rect.left - 4 &&
        clientX <= rect.right + 4 &&
        clientY >= rect.top - 4 &&
        clientY <= rect.bottom + 4
      ) {
        return node;
      }
    }
    return null;
  }

  function endActiveDrag(commitDrop, clientX, clientY) {
    if (!activeDrag) return;
    const session = activeDrag;
    activeDrag = null;

    if (session.ghost && session.ghost.parentNode) {
      session.ghost.parentNode.removeChild(session.ghost);
    }
    session.sourceEl.classList.remove('is-armed', 'is-dragging-source');
    clearAllDropHighlights();

    const hintPill = document.getElementById('drag-hint-pill');
    if (hintPill) hintPill.hidden = true;

    if (session.onDragCleanup) session.onDragCleanup();

    if (commitDrop) {
      const targetNode = findDropFolderAt(clientX, clientY, session.itemType, session.itemId);
      if (targetNode) {
        const targetFolderId = targetNode.dataset.folderId;
        haptic('medium');
        if (bridge() && bridge().onDropItemOnFolder) {
          bridge().onDropItemOnFolder(session.itemType, session.itemId, targetFolderId);
        }
      } else if (bridge() && bridge().onDragEnd) {
        bridge().onDragEnd(session.itemType, session.itemId, clientX, clientY);
      }
    } else if (bridge() && bridge().onDragCancel) {
      bridge().onDragCancel();
    }
  }

  /**
   * Three-stage pointer handler:
   * - Tap (<260ms): open item (or Trash options when inside Trash)
   * - Small hold (260ms): trigger fan/lift animation + arm drag mode
   * - Small hold + move (>10px): drag floating ghost onto folder cards or sidebar rows
   * - Long hold (700ms stationary): open full options bottom sheet
   */
  function attachThreeStageGesture(el, opts) {
    let armTimer = null;
    let optionsTimer = null;
    let startX = 0;
    let startY = 0;
    let pointerId = null;
    let isArmed = false;
    let isDragging = false;
    let optionsFired = false;

    function clearTimers() {
      if (armTimer !== null) {
        clearTimeout(armTimer);
        armTimer = null;
      }
      if (optionsTimer !== null) {
        clearTimeout(optionsTimer);
        optionsTimer = null;
      }
    }

    function disarm() {
      clearTimers();
      isArmed = false;
      el.classList.remove('is-armed');
      if (opts.onDisarm && !isDragging) opts.onDisarm();
    }

    el.addEventListener('pointerdown', (e) => {
      if (e.button !== 0 && e.pointerType === 'mouse') return;
      if (activeDrag) return;
      pointerId = e.pointerId;
      startX = e.clientX;
      startY = e.clientY;
      isArmed = false;
      isDragging = false;
      optionsFired = false;

      armTimer = setTimeout(() => {
        armTimer = null;
        isArmed = true;
        el.classList.add('is-armed');
        haptic('light');
        if (opts.onArm) opts.onArm();
      }, ANIM_DRAG_ARM_MS);

      optionsTimer = setTimeout(() => {
        optionsTimer = null;
        if (isDragging) return;
        optionsFired = true;
        haptic('medium');
        disarm();
        if (opts.onOptions) opts.onOptions();
      }, LONG_OPTIONS_MS);
    });

    el.addEventListener('pointermove', (e) => {
      if (pointerId !== e.pointerId) return;
      const dist = Math.hypot(e.clientX - startX, e.clientY - startY);

      if (!isArmed && !isDragging) {
        // User scrolled before 260ms — cancel cleanly so list scrolls smoothly
        if (dist > MOVE_SLOP_PX) {
          clearTimers();
          pointerId = null;
        }
        return;
      }

      if (isArmed && !isDragging && dist > MOVE_SLOP_PX && opts.canDrag) {
        // Enter active drag-and-drop mode; cancel the 700ms options timer
        if (optionsTimer !== null) {
          clearTimeout(optionsTimer);
          optionsTimer = null;
        }
        isDragging = true;
        try {
          el.setPointerCapture(e.pointerId);
        } catch (_) {}

        const rect = el.getBoundingClientRect();
        const ghost = el.cloneNode(true);
        ghost.className = `${el.className} vellum-drag-ghost`;
        ghost.classList.remove('is-armed', 'is-drop-target');
        ghost.style.width = `${rect.width}px`;
        ghost.style.height = `${rect.height}px`;
        ghost.style.transform = `translate3d(${e.clientX - rect.width / 2}px, ${e.clientY - rect.height / 2}px, 0) scale(0.92)`;
        document.body.appendChild(ghost);

        el.classList.remove('is-armed');
        el.classList.add('is-dragging-source');

        const hintPill = document.getElementById('drag-hint-pill');
        if (hintPill) hintPill.hidden = false;

        activeDrag = {
          itemType: opts.itemType,
          itemId: opts.itemId,
          sourceEl: el,
          ghost,
          ghostW: rect.width,
          ghostH: rect.height,
          onDragCleanup: opts.onDisarm
        };
      }

      if (isDragging && activeDrag) {
        e.preventDefault();
        const gx = e.clientX - activeDrag.ghostW / 2;
        const gy = e.clientY - activeDrag.ghostH / 2;
        activeDrag.ghost.style.transform = `translate3d(${gx}px, ${gy}px, 0) scale(0.92)`;

        clearAllDropHighlights();
        const targetNode = findDropFolderAt(e.clientX, e.clientY, activeDrag.itemType, activeDrag.itemId);
        if (targetNode) {
          targetNode.classList.add('is-drop-target');
        }
        if (bridge() && bridge().onDragMove) {
          bridge().onDragMove(
            activeDrag.itemType,
            activeDrag.itemId,
            e.clientX,
            e.clientY,
            window.innerWidth,
            window.innerHeight
          );
        }
      }
    });

    el.addEventListener('pointerup', (e) => {
      if (pointerId !== e.pointerId) return;
      pointerId = null;

      if (isDragging) {
        isDragging = false;
        isArmed = false;
        endActiveDrag(true, e.clientX, e.clientY);
        return;
      }

      const wasOptions = optionsFired;
      disarm();
      if (!wasOptions && opts.onTap) {
        opts.onTap();
      }
    });

    el.addEventListener('pointercancel', () => {
      pointerId = null;
      if (isDragging) {
        isDragging = false;
        isArmed = false;
        endActiveDrag(false, 0, 0);
        return;
      }
      disarm();
    });

    el.addEventListener('contextmenu', (e) => {
      e.preventDefault();
    });

    el.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        if (opts.onTap) opts.onTap();
      }
    });
  }

  function buildPeekingFallbackHtml(sheet, folderVariant) {
    const title = escapeHtml(sheet.title || 'Untitled');
    const pill = escapeHtml(sheet.typePill || 'NOTE');
    const preset = Number(sheet.presetIndex || 0) % 4;

    if (folderVariant === 'onboarding') {
      if (preset === 0) {
        return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#6fa388 0%,#3a614e 58%,#17261f 100%);padding:8px;position:relative;">
          <div style="font-size:8.5px;font-weight:600;color:#07100c;margin-bottom:3px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</div>
          <svg viewBox="0 0 120 44" style="width:100%;height:30px;" fill="none">
            <rect x="2" y="2" width="40" height="22" rx="4" stroke="#07100c" stroke-width="1.6"/>
            <path d="M52 14 Q80 2 112 20" stroke="#d3fae4" stroke-width="1.8" stroke-linecap="round"/>
          </svg>
        </div>`;
      }
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#e9ecef 0%,#aeb8c2 100%);padding:8px;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;">
          <div style="width:36px;height:4px;border-radius:99px;background:#2c4d3e;"></div>
          <span style="font-size:7px;font-weight:700;padding:1.5px 4px;border-radius:99px;background:#de3730;color:#fff;">${pill}</span>
        </div>
        <div style="width:82%;height:3px;border-radius:99px;background:rgba(0,0,0,0.2);"></div>
      </div>`;
    }

    if (folderVariant === 'integrations') {
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#264768 0%,#1a3047 62%,#0f1c29 100%);padding:8px;">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:4px;">
          <span style="font-size:8px;font-weight:600;color:#f5f5f7;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</span>
          <span style="font-size:6.5px;font-weight:700;padding:1px 4px;border-radius:99px;background:#0e1b29;color:#f5f5f7;flex-shrink:0;">${pill}</span>
        </div>
      </div>`;
    }

    if (folderVariant === 'terracotta') {
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#c87b69 0%,#8c4f41 60%,#331b16 100%);padding:8px;">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:4px;">
          <span style="font-size:8.5px;font-weight:600;color:#140907;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</span>
          <span style="font-size:6.5px;font-weight:700;padding:1px 4px;border-radius:99px;background:#140907;color:#fce7e2;flex-shrink:0;">${pill}</span>
        </div>
      </div>`;
    }

    return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#d99b52 0%,#8c6b43 60%,#3b2a17 100%);padding:8px;">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:4px;">
        <span style="font-size:8.5px;font-weight:600;color:#140e07;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</span>
        <span style="font-size:6.5px;font-weight:700;padding:1px 4px;border-radius:99px;background:#140e07;color:#f5e6d3;flex-shrink:0;">${pill}</span>
      </div>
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
      <div style="padding:5px 7px 4px;display:flex;justify-content:space-between;align-items:center;gap:4px;flex-shrink:0;">
        <span style="font-size:8px;font-weight:600;color:${headerColors.fg};white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</span>
        <span style="font-size:6.5px;font-weight:700;padding:1px 4px;border-radius:99px;background:${headerColors.pillBg};color:${headerColors.pillFg};flex-shrink:0;">${pill}</span>
      </div>
      <div style="flex:1;min-height:0;overflow:hidden;background:#F7F1E5;">
        <img src="${coverUrl}" alt="" style="width:100%;height:100%;object-fit:cover;display:block;" loading="eager" decoding="async">
      </div>
    </div>`;
  }

  function renderFolderPeekingSheets(folderEl, folder, frostedIntensity, frostedBlurEnabled) {
    const sheets = folder.peekingSheets || [];
    const state = folderInteractionState[folder.id] || { open: false };
    folderInteractionState[folder.id] = state;

    const filesLayer = folderEl.querySelector('.folder-files-layer');
    const frontGlass = folderEl.querySelector('.folder-front-glass');
    if (!filesLayer || !frontGlass) return;

    const isLight = document.documentElement.classList.contains('vellum-light');
    folderEl.classList.toggle('is-open', state.open && sheets.length > 0);
    filesLayer.innerHTML = '';

    const intensityScale = frostedBlurEnabled
      ? Math.max(0.4, Math.min(1.35, Number(frostedIntensity || 0.72) / 0.72))
      : 0.25;

    // Distinct blur calibrated separately for AMOLED (smoked/sharp center glow) vs Light (milky sheet bleed)
    if (sheets.length === 0) {
      const emptyBlur = isLight ? 8 : 6;
      frontGlass.style.setProperty('--glass-blur', `${Math.max(2, Math.round(emptyBlur * intensityScale))}px`);
      return;
    }

    const baseBlur = isLight
      ? (state.open ? 9 : 13)
      : (state.open ? 7 : 10);
    frontGlass.style.setProperty('--glass-blur', `${Math.max(3, Math.round(baseBlur * intensityScale))}px`);

    const closedTransforms = {
      1: ['translateX(-50%) translateY(-2px) scale(1)'],
      2: [
        'translateX(-50%) translateY(-2px) scale(1)',
        'translateX(-55%) translateY(-5px) rotate(-5deg) scale(0.94)'
      ],
      3: [
        'translateX(-50%) translateY(-2px) scale(1)',
        'translateX(-56%) translateY(-5px) rotate(-5deg) scale(0.94)',
        'translateX(-44%) translateY(-4px) rotate(4.5deg) scale(0.94)'
      ],
      4: [
        'translateX(-50%) translateY(-2px) scale(1)',
        'translateX(-56%) translateY(-5px) rotate(-5deg) scale(0.94)',
        'translateX(-44%) translateY(-4px) rotate(4.5deg) scale(0.94)',
        'translateX(-51%) translateY(-8px) rotate(-1.5deg) scale(0.91)'
      ]
    };

    const openTransforms = {
      1: ['translateX(-50%) translateY(-16px) scale(1.04)'],
      2: [
        'translateX(-50%) translateY(-12px) scale(1.03)',
        'translateX(-64%) translateY(-19px) rotate(-9deg) scale(0.97)'
      ],
      3: [
        'translateX(-50%) translateY(-12px) scale(1.03)',
        'translateX(-66%) translateY(-19px) rotate(-9.5deg) scale(0.97)',
        'translateX(-34%) translateY(-17px) rotate(8.5deg) scale(0.97)'
      ],
      4: [
        'translateX(-50%) translateY(-12px) scale(1.03)',
        'translateX(-66%) translateY(-19px) rotate(-9.5deg) scale(0.97)',
        'translateX(-34%) translateY(-17px) rotate(8.5deg) scale(0.97)',
        'translateX(-52%) translateY(-24px) rotate(-3deg) scale(0.94)'
      ]
    };

    const countKey = Math.min(4, Math.max(1, sheets.length));
    const transforms = (state.open ? openTransforms : closedTransforms)[countKey];

    for (let i = Math.min(3, sheets.length - 1); i >= 0; i--) {
      const sheet = sheets[i];
      const card = document.createElement('div');
      card.className = 'folder-file-card';
      card.style.transform = transforms[i] || transforms[0];
      card.style.zIndex = String(10 - i);
      card.innerHTML = buildPeekingSheetHtml(sheet, folder.variant);
      filesLayer.appendChild(card);
    }
  }

  function createFolderCell(folder, frostedIntensity, frostedBlurEnabled, isTrashView) {
    const glowClassMap = {
      onboarding: 'glow-sage',
      integrations: 'glow-slate',
      documents: 'glow-amber',
      terracotta: 'glow-terracotta',
      xyz: 'glow-neutral'
    };
    const variant = folder.variant || 'xyz';
    const glowClass = glowClassMap[variant] || 'glow-neutral';
    const fileLabel = folder.fileCount === 1 ? '1 File' : `${folder.fileCount} Files`;

    const cell = document.createElement('div');
    cell.className = 'folder-cell';

    const glow = document.createElement('div');
    glow.className = `folder-glow-pool ${glowClass}`;
    cell.appendChild(glow);

    const folder3d = document.createElement('div');
    folder3d.className = 'folder-3d';
    folder3d.dataset.folder = variant;
    folder3d.dataset.folderId = folder.id;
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
      <div class="folder-front-glass">
        <span class="folder-title">${escapeHtml(folder.name)}</span>
        <span class="folder-count">${escapeHtml(fileLabel)}</span>
      </div>
    `;

    renderFolderPeekingSheets(folder3d, folder, frostedIntensity, frostedBlurEnabled);

    attachThreeStageGesture(folder3d, {
      itemType: 'folder',
      itemId: folder.id,
      canDrag: !isTrashView,
      onTap: () => {
        if (isTrashView) {
          if (bridge()) bridge().onFolderLongPress(folder.id);
        } else {
          if (bridge()) bridge().onOpenFolder(folder.id);
        }
      },
      onArm: () => {
        if (folder.fileCount > 0) {
          folderInteractionState[folder.id] = { open: true };
          renderFolderPeekingSheets(folder3d, folder, frostedIntensity, frostedBlurEnabled);
        }
      },
      onDisarm: () => {
        if (folder.fileCount > 0) {
          folderInteractionState[folder.id] = { open: false };
          renderFolderPeekingSheets(folder3d, folder, frostedIntensity, frostedBlurEnabled);
        }
      },
      onOptions: () => {
        if (bridge()) bridge().onFolderLongPress(folder.id);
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

  function createFileCard(doc, isTrashView) {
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

    attachThreeStageGesture(card, {
      itemType: 'document',
      itemId: doc.id,
      canDrag: !isTrashView,
      onTap: () => {
        if (isTrashView) {
          if (bridge()) bridge().onDocumentLongPress(doc.id);
        } else {
          if (bridge()) bridge().onOpenDocument(doc.id);
        }
      },
      onOptions: () => {
        if (bridge()) bridge().onDocumentLongPress(doc.id);
      }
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
    container.className = isList ? 'vellum-files-list' : 'vellum-files-grid';
    gridBtn.classList.toggle('is-active', !isList);
    listBtn.classList.toggle('is-active', isList);
    gridBtn.setAttribute('aria-pressed', String(!isList));
    listBtn.setAttribute('aria-pressed', String(isList));
  }

  function signalReadyOnce() {
    if (hasSignaledReady) return;
    hasSignaledReady = true;
    requestAnimationFrame(() => {
      try {
        if (bridge() && bridge().onWebReady) {
          bridge().onWebReady();
        }
      } catch (_) {}
    });
  }

  function renderSnapshot(snapshot) {
    if (!snapshot) return;
    if (snapshot.snapshotHash && snapshot.snapshotHash === lastRenderedHash) {
      window.setTheme(snapshot.themeMode || 'amoled');
      signalReadyOnce();
      return;
    }
    lastRenderedHash = snapshot.snapshotHash || null;
    currentSnapshot = snapshot;

    window.setTheme(snapshot.themeMode || 'amoled');

    const isTrashView = Boolean(snapshot.isTrashSelected);

    // Tag filter bar
    const tagBar = document.getElementById('tag-filter-bar');
    const tagChip = document.getElementById('tag-filter-chip');
    if (!isTrashView && snapshot.selectedTag) {
      tagBar.hidden = false;
      tagChip.textContent = `#${snapshot.selectedTag} ×`;
    } else {
      tagBar.hidden = true;
    }

    // Trash banner
    const trashBanner = document.getElementById('trash-banner');
    const emptyTrashBtn = document.getElementById('btn-empty-trash');
    const trashSub = document.getElementById('trash-banner-sub');
    if (isTrashView) {
      const tCount = Number(snapshot.trashedCount || 0);
      trashBanner.hidden = false;
      trashSub.textContent = tCount === 0
        ? 'Trash is empty'
        : `${tCount} item${tCount === 1 ? '' : 's'} · Tap to restore or delete forever`;
      emptyTrashBtn.disabled = tCount === 0;
    } else {
      trashBanner.hidden = true;
    }

    // Active subfolder banner
    const banner = document.getElementById('active-folder-banner');
    if (!isTrashView && snapshot.showActiveFolderBanner && snapshot.activeFolder) {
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
          createFolderCell(folder, snapshot.frostedGlassIntensity, snapshot.frostedBlurEnabled, isTrashView)
        );
      });
    }

    // Files section
    const filesHeading = document.getElementById('files-heading');
    filesHeading.textContent = isTrashView
      ? 'Trashed Files'
      : snapshot.isUnfiledSelected
        ? 'Unfiled'
        : 'Files';
    document.getElementById('sort-order-label').textContent = snapshot.sortOrderLabel || 'Modified';
    applyFilesViewMode(snapshot.viewMode || 'grid');

    const filesContainer = document.getElementById('files-container');
    const emptyCard = document.getElementById('files-empty');
    const files = snapshot.files || [];
    filesContainer.innerHTML = '';
    if (files.length === 0 && folders.length === 0 && isTrashView) {
      emptyCard.textContent = 'Trash is completely empty.';
      emptyCard.hidden = false;
    } else if (files.length === 0 && !isTrashView) {
      emptyCard.textContent = 'No notes or PDFs in this view yet. Tap New Note to start writing.';
      emptyCard.hidden = false;
    } else if (files.length === 0 && isTrashView) {
      emptyCard.hidden = true;
    } else {
      emptyCard.hidden = true;
      files.forEach((doc) => {
        filesContainer.appendChild(createFileCard(doc, isTrashView));
      });
    }

    signalReadyOnce();
  }

  // Static controls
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

  document.getElementById('btn-empty-trash').addEventListener('click', () => {
    if (bridge() && bridge().onEmptyTrash) bridge().onEmptyTrash();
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

  window.setTheme = function setTheme(mode) {
    const isLight = mode === 'light';
    const prevLight = document.documentElement.classList.contains('vellum-light');
    document.documentElement.classList.toggle('vellum-light', isLight);
    document.documentElement.classList.toggle('dark', !isLight);
    document.body.classList.toggle('vellum-light', isLight);
    if (prevLight !== isLight && currentSnapshot) {
      // Re-calibrate blur values immediately on theme flip
      document.querySelectorAll('.folder-3d[data-folder-id]').forEach((el) => {
        const fid = el.dataset.folderId;
        const folder = (currentSnapshot.folders || []).find((f) => f.id === fid);
        if (folder) {
          renderFolderPeekingSheets(
            el,
            folder,
            currentSnapshot.frostedGlassIntensity,
            currentSnapshot.frostedBlurEnabled
          );
        }
      });
    }
  };

  window.renderVellumSnapshot = function renderVellumSnapshot(payload) {
    const parsed = typeof payload === 'string' ? JSON.parse(payload) : payload;
    renderSnapshot(parsed);
  };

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
        return;
      }
    } catch (_) {}
    signalReadyOnce();
  }

  loadCachedSnapshot();
})();
