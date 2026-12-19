(() => {
  // Exact 4-rule touch spec:
  // 1. Touch (<200ms, no drag) = open
  // 2. Touch and hold 200ms = animation + arm drag
  // 3. Release after 200ms (no drag) = NO open + animation stop
  // 4. After 700ms (stationary) = animation stop + floating options popover beside item
  const ANIM_HOLD_MS = 200;
  const LONG_OPTIONS_MS = 700;
  const MOVE_SLOP_PX = 10;

  const folderInteractionState = {};
  let currentSnapshot = null;
  let lastRenderedHash = null;
  let foldersCollapsed = false;
  let hasSignaledReady = false;

  // Global active drag session tracked on window so last-file drags NEVER drop on scroll/cancel quirks
  let activeDrag = null;
  let lastPointerX = 0;
  let lastPointerY = 0;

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
        clientX >= rect.left - 6 &&
        clientX <= rect.right + 6 &&
        clientY >= rect.top - 6 &&
        clientY <= rect.bottom + 6
      ) {
        return node;
      }
    }
    return null;
  }

  function emitOptionsRect(kind, id, el) {
    const rect = el.getBoundingClientRect();
    const vw = window.innerWidth || 1;
    const vh = window.innerHeight || 1;
    const b = bridge();
    if (!b) return;
    if (kind === 'folder') {
      if (b.onFolderLongPressRect) {
        b.onFolderLongPressRect(id, rect.left, rect.top, rect.right, rect.bottom, vw, vh);
      } else if (b.onFolderLongPress) {
        b.onFolderLongPress(id);
      }
    } else {
      if (b.onDocumentLongPressRect) {
        b.onDocumentLongPressRect(id, rect.left, rect.top, rect.right, rect.bottom, vw, vh);
      } else if (b.onDocumentLongPress) {
        b.onDocumentLongPress(id);
      }
    }
  }

  function endActiveDrag(commitDrop, clientX, clientY) {
    if (!activeDrag) return;
    const session = activeDrag;
    activeDrag = null;

    document.body.classList.remove('is-vellum-dragging');
    if (session.ghost && session.ghost.parentNode) {
      session.ghost.parentNode.removeChild(session.ghost);
    }
    if (session.sourceEl) {
      session.sourceEl.classList.remove('is-armed', 'is-dragging-source');
    }
    clearAllDropHighlights();

    const hintPill = document.getElementById('drag-hint-pill');
    if (hintPill) hintPill.hidden = true;

    if (session.onDragCleanup) session.onDragCleanup();

    const vw = window.innerWidth || 1;
    const vh = window.innerHeight || 1;

    if (commitDrop) {
      const targetNode = findDropFolderAt(clientX, clientY, session.itemType, session.itemId);
      if (targetNode) {
        const targetFolderId = targetNode.dataset.folderId;
        haptic('medium');
        if (bridge() && bridge().onDropItemOnFolder) {
          bridge().onDropItemOnFolder(session.itemType, session.itemId, targetFolderId);
        }
      } else if (bridge() && bridge().onDragEnd) {
        bridge().onDragEnd(session.itemType, session.itemId, clientX, clientY, vw, vh);
      }
    } else if (bridge() && bridge().onDragCancel) {
      bridge().onDragCancel();
    }
  }

  // Prevent scroll container from hijacking active drag touch stream on Android WebView
  window.addEventListener('touchmove', (e) => {
    if (activeDrag) {
      e.preventDefault();
    }
  }, { passive: false });

  window.addEventListener('pointermove', (e) => {
    if (!activeDrag || activeDrag.pointerId !== e.pointerId) return;
    lastPointerX = e.clientX;
    lastPointerY = e.clientY;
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
        window.innerWidth || 1,
        window.innerHeight || 1
      );
    }
  }, { passive: false });

  window.addEventListener('pointerup', (e) => {
    if (!activeDrag || activeDrag.pointerId !== e.pointerId) return;
    endActiveDrag(true, e.clientX, e.clientY);
  });

  window.addEventListener('pointercancel', (e) => {
    if (!activeDrag || activeDrag.pointerId !== e.pointerId) return;
    // On Android WebView, crossing outside WebView onto sidebar can fire pointercancel;
    // if last pointer was outside viewport (e.g., negative X over sidebar), commit drop cleanly!
    const vw = window.innerWidth || 1;
    const outsideBounds = lastPointerX < 0 || lastPointerX > vw || lastPointerY < 0;
    endActiveDrag(outsideBounds, lastPointerX, lastPointerY);
  });

  function startDragSession(e, el, opts) {
    const rect = el.getBoundingClientRect();
    const ghost = el.cloneNode(true);
    ghost.className = `${el.className} vellum-drag-ghost`;
    ghost.classList.remove('is-armed', 'is-drop-target');
    ghost.style.width = `${rect.width}px`;
    ghost.style.height = `${rect.height}px`;
    ghost.style.transform = `translate3d(${e.clientX - rect.width / 2}px, ${e.clientY - rect.height / 2}px, 0) scale(0.92)`;
    document.body.appendChild(ghost);
    document.body.classList.add('is-vellum-dragging');

    el.classList.remove('is-armed');
    el.classList.add('is-dragging-source');

    const hintPill = document.getElementById('drag-hint-pill');
    if (hintPill) hintPill.hidden = false;

    lastPointerX = e.clientX;
    lastPointerY = e.clientY;

    activeDrag = {
      pointerId: e.pointerId,
      itemType: opts.itemType,
      itemId: opts.itemId,
      sourceEl: el,
      ghost,
      ghostW: rect.width,
      ghostH: rect.height,
      onDragCleanup: opts.onDisarm
    };
  }

  /**
   * Four-rule touch handler:
   * 1. Release < 200ms (no drag) => OPEN
   * 2. Hold hits 200ms => ANIMATION + ARM DRAG
   * 3. Release >= 200ms (no drag) => NO OPEN + STOP ANIMATION
   * 4. Hold reaches 700ms (stationary) => STOP ANIMATION + FLOATING OPTIONS WINDOW
   */
  function attachTouchGesture(el, opts) {
    let armTimer = null;
    let optionsTimer = null;
    let startX = 0;
    let startY = 0;
    let pointerId = null;
    let isArmed = false;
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

    function stopAnimation() {
      isArmed = false;
      el.classList.remove('is-armed');
      if (opts.onDisarm) opts.onDisarm();
    }

    el.addEventListener('pointerdown', (e) => {
      if (e.button !== 0 && e.pointerType === 'mouse') return;
      if (activeDrag) return;
      pointerId = e.pointerId;
      startX = e.clientX;
      startY = e.clientY;
      lastPointerX = e.clientX;
      lastPointerY = e.clientY;
      isArmed = false;
      optionsFired = false;

      armTimer = setTimeout(() => {
        armTimer = null;
        isArmed = true;
        el.classList.add('is-armed');
        haptic('light');
        if (opts.onArm) opts.onArm();
      }, ANIM_HOLD_MS);

      optionsTimer = setTimeout(() => {
        optionsTimer = null;
        if (activeDrag) return;
        optionsFired = true;
        clearTimers();
        stopAnimation(); // Rule 4: after 0.7s -> stop animation!
        haptic('medium');
        emitOptionsRect(opts.itemType, opts.itemId, el);
      }, LONG_OPTIONS_MS);
    });

    el.addEventListener('pointermove', (e) => {
      if (activeDrag && activeDrag.pointerId === e.pointerId) return;
      if (pointerId !== e.pointerId) return;
      lastPointerX = e.clientX;
      lastPointerY = e.clientY;
      const dist = Math.hypot(e.clientX - startX, e.clientY - startY);

      if (!isArmed) {
        if (dist > MOVE_SLOP_PX) {
          clearTimers();
          pointerId = null;
        }
        return;
      }

      if (isArmed && dist > MOVE_SLOP_PX && opts.canDrag && !optionsFired) {
        clearTimers();
        pointerId = null;
        startDragSession(e, el, opts);
      }
    });

    el.addEventListener('pointerup', (e) => {
      if (activeDrag && activeDrag.pointerId === e.pointerId) return;
      if (pointerId !== e.pointerId) return;
      pointerId = null;

      const wasArmed = isArmed;
      const wasOptions = optionsFired;
      clearTimers();
      stopAnimation();

      // Rule 1: Only open if released BEFORE 200ms hold!
      // Rule 3: Leaving after 200ms => NO open + animation stopped.
      if (!wasArmed && !wasOptions && opts.onTap) {
        opts.onTap();
      }
    });

    el.addEventListener('pointercancel', (e) => {
      if (activeDrag && activeDrag.pointerId === e.pointerId) return;
      if (pointerId !== e.pointerId) return;
      pointerId = null;
      clearTimers();
      stopAnimation();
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

  function attachPenMouseTilt(el) {
    el.addEventListener('pointermove', (e) => {
      if (e.pointerType !== 'pen' && e.pointerType !== 'mouse') return;
      if (activeDrag) return;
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
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#c87b69 0%,#8c4f41 60%,#331b16 100%);padding:10px;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;gap:4px;">
          <span style="font-size:9.5px;font-weight:600;color:#140907;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${title}</span>
          <span style="font-size:7.5px;font-weight:700;padding:1px 5px;border-radius:99px;background:#140907;color:#fce7e2;flex-shrink:0;">${pill}</span>
        </div>
        <div style="height:2px;background:rgba(20,9,7,0.22);margin-bottom:6px;"></div>
        <div style="width:82%;height:4px;border-radius:99px;background:rgba(255,235,230,0.42);"></div>
      </div>`;
    }

    if (preset === 1) {
      return `<div style="width:100%;height:100%;background:linear-gradient(180deg,#f5efe6 0%,#d8cbb8 100%);padding:10px;position:relative;">
        <div style="position:absolute;left:18px;top:0;bottom:0;width:1px;background:rgba(222,55,48,0.4);"></div>
        <div style="margin-left:14px;width:72%;height:4px;border-radius:99px;background:rgba(0,0,0,0.2);margin-bottom:6px;"></div>
        <div style="margin-left:14px;width:60%;height:4px;border-radius:99px;background:rgba(0,0,0,0.14);"></div>
      </div>`;
    }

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

  function renderFolderPeekingSheets(folderEl, folder) {
    const sheets = folder.peekingSheets || [];
    const state = folderInteractionState[folder.id] || { open: false };
    folderInteractionState[folder.id] = state;

    const filesLayer = folderEl.querySelector('.folder-files-layer');
    const frontGlass = folderEl.querySelector('.folder-front-glass');
    if (!filesLayer || !frontGlass) return;

    folderEl.classList.toggle('is-open', state.open && sheets.length > 0);
    filesLayer.innerHTML = '';

    // Exact handoff dynamic blur:
    // 0 files -> 10px | 1 file -> 18px | 2-3 files -> 21px | 4 files -> 24px | open -> 14px
    const dynamicBlur = state.open
      ? '14px'
      : sheets.length === 0
        ? '10px'
        : sheets.length === 1
          ? '18px'
          : sheets.length >= 4
            ? '24px'
            : '21px';
    frontGlass.style.setProperty('--glass-blur', dynamicBlur);

    if (sheets.length === 0) return;

    // Exact handoff closed & open transforms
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
        'translateX(-66%) translateY(-20px) rotate(-9deg) scale(0.97)'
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
      const sheet = sheets[i];
      const card = document.createElement('div');
      card.className = 'folder-file-card';
      card.style.transform = transforms[i] || transforms[0];
      card.style.zIndex = String(10 - i);
      card.innerHTML = buildPeekingSheetHtml(sheet, folder.variant);
      filesLayer.appendChild(card);
    }
  }

  function createFolderCell(folder, isTrashView) {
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
          <path class="folder-tab-fill" d="M 16 2 H 68 C 82 2, 88 18, 104 18 H 176 C 185 18, 190 24, 190 32 V 146 C 190 154, 185 160, 176 160 H 16 C 7 160, 2 154, 2 146 V 16 C 2 8, 7 2, 16 2 Z"/>
        </svg>
      </div>
      <div class="folder-files-layer"></div>
      <div class="folder-front-glass">
        <span class="folder-title">${escapeHtml(folder.name)}</span>
        <span class="folder-count">${escapeHtml(fileLabel)}</span>
      </div>
    `;

    renderFolderPeekingSheets(folder3d, folder);
    attachPenMouseTilt(folder3d);

    attachTouchGesture(folder3d, {
      itemType: 'folder',
      itemId: folder.id,
      canDrag: !isTrashView,
      onTap: () => {
        if (isTrashView) {
          emitOptionsRect('folder', folder.id, folder3d);
        } else if (bridge()) {
          bridge().onOpenFolder(folder.id);
        }
      },
      onArm: () => {
        folderInteractionState[folder.id] = { open: true };
        renderFolderPeekingSheets(folder3d, folder);
      },
      onDisarm: () => {
        folderInteractionState[folder.id] = { open: false };
        renderFolderPeekingSheets(folder3d, folder);
      }
    });

    cell.appendChild(folder3d);
    return cell;
  }

  function buildFileCanvasInnerHtml(doc) {
    if (doc.coverUrl) {
      return `<img class="cute-cover-img" src="${escapeHtml(doc.coverUrl)}" alt="" loading="eager" decoding="async" onerror="this.parentElement.classList.remove('has-cover'); this.parentElement.classList.add('cute-ruled'); this.parentElement.innerHTML='<div class=\\'cute-lines-col\\'><div class=\\'cute-line\\' style=\\'width:48%;background:var(--cute-accent);opacity:0.75;\\'></div><div class=\\'cute-line\\' style=\\'width:86%;\\'></div><div class=\\'cute-line\\' style=\\'width:72%;\\'></div><div class=\\'cute-line\\' style=\\'width:80%;\\'></div></div>';">`;
    }

    if (doc.doodleKind === 'waveform') {
      const heights = [14, 28, 18, 42, 34, 50, 26, 38, 20, 30, 16];
      const bars = heights.map((h, idx) => {
        const op = (0.48 + ((idx % 3) * 0.18)).toFixed(2);
        return `<span class="cute-wave-bar" style="height:${h}px;opacity:${op};"></span>`;
      }).join('');
      return `<div class="cute-wave-bars" aria-hidden="true">${bars}</div>`;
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

  const REST_ROTATIONS = ['-1deg', '0.8deg', '-0.6deg', '1.2deg'];

  function createFileCard(doc, isTrashView, idx = 0) {
    const wrap = document.createElement('div');
    wrap.className = 'cute-file-wrap';

    const card = document.createElement('div');
    card.className = 'cute-file-card';
    card.dataset.accent = doc.accent || 'note';
    card.dataset.thickness = doc.thickness || 'zero';
    card.style.setProperty('--rest-rot', doc.restRot || REST_ROTATIONS[idx % REST_ROTATIONS.length]);
    card.setAttribute('role', 'button');
    card.setAttribute('tabindex', '0');
    card.setAttribute('aria-label', `${doc.title}, ${doc.typePill}, ${doc.pagesBadge}`);

    const canvasClasses = ['cute-sheet-canvas'];
    if (doc.coverUrl) {
      canvasClasses.push('has-cover');
    } else if (doc.doodleKind === 'flow' || doc.doodleKind === 'flower' || doc.doodleKind === 'waveform') {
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

    attachPenMouseTilt(card);

    attachTouchGesture(card, {
      itemType: 'document',
      itemId: doc.id,
      canDrag: !isTrashView,
      onTap: () => {
        if (isTrashView) {
          emitOptionsRect('document', doc.id, card);
        } else if (bridge()) {
          bridge().onOpenDocument(doc.id);
        }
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
      window.setCardSize(snapshot.cardSizeMode || 'size-3');
      signalReadyOnce();
      return;
    }
    // Cancel any leftover ghost cleanly if data changed under our fingers
    if (activeDrag) {
      endActiveDrag(false, 0, 0);
    }
    lastRenderedHash = snapshot.snapshotHash || null;
    currentSnapshot = snapshot;

    window.setTheme(snapshot.themeMode || 'amoled');
    window.setCardSize(snapshot.cardSizeMode || 'size-3');

    const isTrashView = Boolean(snapshot.isTrashSelected);

    const tagBar = document.getElementById('tag-filter-bar');
    const tagChip = document.getElementById('tag-filter-chip');
    if (!isTrashView && snapshot.selectedTag) {
      tagBar.hidden = false;
      tagChip.textContent = `#${snapshot.selectedTag} ×`;
    } else {
      tagBar.hidden = true;
    }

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

    const foldersSection = document.getElementById('folders-section');
    const foldersGrid = document.getElementById('folders-grid');
    const foldersCountBadge = document.getElementById('folders-count-badge');
    const folders = snapshot.folders || [];
    if (foldersCountBadge) {
      foldersCountBadge.textContent = String(folders.length);
    }
    if (folders.length === 0) {
      foldersSection.hidden = true;
      foldersGrid.innerHTML = '';
    } else {
      foldersSection.hidden = false;
      foldersGrid.innerHTML = '';
      folders.forEach((folder) => {
        foldersGrid.appendChild(createFolderCell(folder, isTrashView));
      });
    }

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
      files.forEach((doc, idx) => {
        filesContainer.appendChild(createFileCard(doc, isTrashView, idx));
      });
    }

    signalReadyOnce();
  }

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
    const btn = document.getElementById('banner-edit-btn');
    emitOptionsRect('folder', currentSnapshot.activeFolder.id, btn);
  });

  window.setTheme = function setTheme(mode) {
    const isLight = mode === 'light';
    document.documentElement.classList.toggle('vellum-light', isLight);
    document.documentElement.classList.toggle('dark', !isLight);
    document.body.classList.toggle('vellum-light', isLight);
  };

  window.setCardSize = function setCardSize(mode) {
    const raw = String(mode || 'size-3').toLowerCase();
    const normalized =
      raw === 'compact' || raw === 'size-1' || raw === 'size_1' ? 'size-1'
      : raw === 'size-2' || raw === 'size_2' ? 'size-2'
      : raw === 'size-4' || raw === 'size_4' ? 'size-4'
      : 'size-3';
    const classes = ['vellum-size-1', 'vellum-size-2', 'vellum-size-3', 'vellum-size-4'];
    classes.forEach((cls) => {
      const active = cls === `vellum-${normalized}`;
      document.documentElement.classList.toggle(cls, active);
      document.body.classList.toggle(cls, active);
    });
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
