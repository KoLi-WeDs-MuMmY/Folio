(() => {
  // Exact 4-rule touch spec:
  // 1. Touch (<200ms, no drag) = open
  // 2. Touch and hold 200ms = animation + arm drag
  // 3. Release after 200ms (no drag) = NO open + animation stop
  // 4. After 700ms (stationary) = animation stop + floating options popover beside item
  const ANIM_HOLD_MS = 200;
  const LONG_OPTIONS_MS = 700;
  const MOVE_SLOP_PX = 10;
  const PEN_MOVE_SLOP_PX = 16;

  const folderInteractionState = {};
  let currentSnapshot = null;
  let lastRenderedHash = null;
  let foldersCollapsed = false;
  let hasSignaledReady = false;

  // Global active drag & armed session tracked on window so touch cancels/scrolls NEVER leave a card stuck lifted
  let activeDrag = null;
  let activeArmed = null;
  let lastPointerX = 0;
  let lastPointerY = 0;

  function forceClearAllArmed() {
    if (activeArmed) {
      const a = activeArmed;
      activeArmed = null;
      a.cleanup();
    }
    document.querySelectorAll('.is-armed').forEach((node) => {
      node.classList.remove('is-armed');
    });
  }

  function colorForSheet(sheet, fallbackVariant) {
    const pill = String(sheet?.typePill || '').toUpperCase();
    if (pill === 'PDF') return [229, 115, 115];
    if (pill === 'DOCX' || pill === 'DOC' || pill === 'FLOW') return [123, 166, 212];
    if (pill === 'VOICE') return [226, 174, 104];
    if (pill === 'NOTE') return [126, 179, 150];
    if (fallbackVariant === 'onboarding') return [126, 179, 150];
    if (fallbackVariant === 'integrations') return [120, 168, 224];
    if (fallbackVariant === 'documents') return [226, 174, 104];
    if (fallbackVariant === 'terracotta') return [214, 136, 118];
    return [148, 163, 184];
  }

  function sampleImageGlowRgb(imgEl, cb) {
    try {
      const c = document.createElement('canvas');
      c.width = 8;
      c.height = 8;
      const ctx = c.getContext('2d');
      ctx.drawImage(imgEl, 0, 0, 8, 8);
      const data = ctx.getImageData(0, 0, 8, 8).data;
      let r = 0, g = 0, b = 0, n = 0;
      for (let i = 0; i < data.length; i += 4) {
        if (data[i + 3] < 40) continue;
        r += data[i]; g += data[i + 1]; b += data[i + 2]; n++;
      }
      if (n > 0) cb([Math.round(r / n), Math.round(g / n), Math.round(b / n)]);
    } catch (_) {}
  }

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

  // Prevent scroll container from hijacking active drag or armed touch stream on Android WebView
  window.addEventListener('touchmove', (e) => {
    if (activeDrag || (activeArmed && activeArmed.isArmed)) {
      e.preventDefault();
    }
  }, { passive: false });

  window.addEventListener('touchend', () => {
    if (!activeDrag) forceClearAllArmed();
  }, { passive: true });

  window.addEventListener('touchcancel', () => {
    if (!activeDrag) forceClearAllArmed();
  }, { passive: true });

  window.addEventListener('blur', () => {
    forceClearAllArmed();
    if (activeDrag) endActiveDrag(false, lastPointerX, lastPointerY);
  });

  document.addEventListener('visibilitychange', () => {
    if (document.hidden) {
      forceClearAllArmed();
      if (activeDrag) endActiveDrag(false, lastPointerX, lastPointerY);
    }
  });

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
    if (activeDrag && activeDrag.pointerId === e.pointerId) {
      endActiveDrag(true, e.clientX, e.clientY);
      return;
    }
    forceClearAllArmed();
  });

  window.addEventListener('pointercancel', (e) => {
    if (activeDrag && activeDrag.pointerId === e.pointerId) {
      const vw = window.innerWidth || 1;
      const outsideBounds = lastPointerX < 0 || lastPointerX > vw || lastPointerY < 0;
      endActiveDrag(outsideBounds, lastPointerX, lastPointerY);
      return;
    }
    forceClearAllArmed();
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
    let pointerType = 'touch';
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
      el.style.removeProperty('--tilt-x');
      el.style.removeProperty('--tilt-y');
      el.style.touchAction = '';
      if (opts.onDisarm) opts.onDisarm();
    }

    function fullReset() {
      clearTimers();
      if (pointerId !== null) {
        try {
          if (el.hasPointerCapture && el.hasPointerCapture(pointerId)) {
            el.releasePointerCapture(pointerId);
          }
        } catch (_) {}
      }
      pointerId = null;
      stopAnimation();
      if (activeArmed && activeArmed.el === el) activeArmed = null;
    }

    el.addEventListener('pointerdown', (e) => {
      if (e.button !== 0 && e.pointerType === 'mouse') return;
      if (activeDrag) return;
      forceClearAllArmed();
      pointerId = e.pointerId;
      pointerType = e.pointerType || 'touch';
      startX = e.clientX;
      startY = e.clientY;
      lastPointerX = e.clientX;
      lastPointerY = e.clientY;
      isArmed = false;
      optionsFired = false;

      // Immediately clear hover tilt so hold-and-drag never fights hover transform
      el.style.setProperty('--tilt-x', '0deg');
      el.style.setProperty('--tilt-y', '0deg');
      el.dataset.pointerDown = '1';

      // For stylus, lock touch-action immediately and capture pointer so hovering -> hold -> move NEVER drops
      if (pointerType === 'pen') {
        el.style.touchAction = 'none';
      }
      try {
        if (el.setPointerCapture) el.setPointerCapture(e.pointerId);
      } catch (_) {}

      const session = { el, isArmed: false, cleanup: fullReset };
      activeArmed = session;

      armTimer = setTimeout(() => {
        armTimer = null;
        if (pointerId !== e.pointerId) return;
        isArmed = true;
        session.isArmed = true;
        el.style.touchAction = 'none';
        el.classList.add('is-armed');
        haptic('light');
        if (opts.onArm) opts.onArm();
      }, ANIM_HOLD_MS);

      optionsTimer = setTimeout(() => {
        optionsTimer = null;
        if (activeDrag || pointerId !== e.pointerId) return;
        optionsFired = true;
        delete el.dataset.pointerDown;
        fullReset(); // Rule 4: after 0.7s -> stop animation cleanly & open floating options!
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
      const slop = pointerType === 'pen' ? PEN_MOVE_SLOP_PX : MOVE_SLOP_PX;

      if (!isArmed) {
        if (dist > slop) {
          // For stylus users, moving directly after pressing down on a card can either cancel (if touch scroll)
          // or immediately arm drag if already slightly held (>90ms). Keep gentle cancel only on quick flicks.
          delete el.dataset.pointerDown;
          fullReset();
        }
        return;
      }

      if (isArmed && dist > slop * 0.6 && opts.canDrag && !optionsFired) {
        e.preventDefault();
        clearTimers();
        try {
          if (el.hasPointerCapture && el.hasPointerCapture(e.pointerId)) {
            el.releasePointerCapture(e.pointerId);
          }
        } catch (_) {}
        pointerId = null;
        delete el.dataset.pointerDown;
        if (activeArmed && activeArmed.el === el) activeArmed = null;
        el.style.touchAction = '';
        startDragSession(e, el, opts);
      }
    }, { passive: false });

    el.addEventListener('pointerup', (e) => {
      delete el.dataset.pointerDown;
      if (activeDrag && activeDrag.pointerId === e.pointerId) return;
      if (pointerId !== e.pointerId) {
        if (el.classList.contains('is-armed')) fullReset();
        return;
      }
      const wasArmed = isArmed;
      const wasOptions = optionsFired;
      fullReset();

      // Rule 1: Only open if released BEFORE 200ms hold!
      // Rule 3: Leaving after 200ms => NO open + animation stopped & settled back flush.
      if (!wasArmed && !wasOptions && opts.onTap) {
        opts.onTap();
      }
    });

    el.addEventListener('pointercancel', () => {
      delete el.dataset.pointerDown;
      if (activeDrag) return;
      fullReset();
    });

    el.addEventListener('pointerleave', (e) => {
      // On Android touch, leaving bounds before drag starts shouldn't leave the card stuck up
      if (!activeDrag && e.pointerType === 'touch' && !isArmed) {
        delete el.dataset.pointerDown;
        fullReset();
      }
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
      if (activeDrag || el.dataset.pointerDown === '1' || el.classList.contains('is-armed')) return;
      const rect = el.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) return;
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

  function peekPillClass(typePill) {
    const t = String(typePill || 'NOTE').trim().toLowerCase();
    if (t === 'pdf') return 'peek-pill--pdf';
    if (t === 'docx' || t === 'flow' || t === 'doc') return 'peek-pill--docx';
    if (t === 'voice') return 'peek-pill--voice';
    if (t === 'note') return 'peek-pill--note';
    return 'peek-pill--neutral';
  }

  function peekHeadHtml(sheet) {
    const title = escapeHtml(sheet.title || 'Untitled');
    const pill = escapeHtml(sheet.typePill || 'NOTE');
    return `<div class="peek-head"><span class="peek-title">${title}</span><span class="peek-pill ${peekPillClass(sheet.typePill)}">${pill}</span></div>`;
  }

  function buildPeekingFallbackHtml(sheet, folderVariant) {
    const variant = escapeHtml(folderVariant || 'xyz');
    const preset = Number(sheet.presetIndex || 0) % 4;
    let body = '';
    if (folderVariant === 'integrations') {
      body = `<svg class="peek-svg" viewBox="0 0 110 52" fill="none" aria-hidden="true"><rect x="31" y="2" width="48" height="14" rx="5" stroke="currentColor" stroke-width="1.6" opacity="0.8"/><line x1="55" y1="16" x2="55" y2="27" stroke="currentColor" stroke-width="1.5" opacity="0.7"/><polygon points="55,27 70,38 55,49 40,38" stroke="currentColor" stroke-width="1.5" fill="rgba(255,255,255,0.16)"/></svg>`;
    } else if (preset === 1) {
      body = `<div class="peek-lines"><div class="peek-line peek-line--accent" style="width:52%"></div><div class="peek-line" style="width:88%"></div><div class="peek-line" style="width:70%"></div></div>`;
    } else if (preset === 2) {
      body = `<div class="peek-lines"><div class="peek-dot-row"><span class="peek-dot"></span><div class="peek-line" style="width:74%"></div></div><div class="peek-dot-row"><span class="peek-dot"></span><div class="peek-line" style="width:60%"></div></div><div class="peek-dot-row"><span class="peek-dot"></span><div class="peek-line" style="width:80%"></div></div></div>`;
    } else if (preset === 3) {
      body = `<svg class="peek-svg" viewBox="0 0 100 64" fill="none" aria-hidden="true"><path d="M14 44 C10 28, 38 30, 34 18 C30 6, 62 8, 70 24 C76 36, 56 42, 64 54" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" opacity="0.75"/><circle cx="34" cy="18" r="4" stroke="currentColor" stroke-width="1.6" opacity="0.9"/><circle cx="14" cy="44" r="3" stroke="currentColor" stroke-width="1.4" opacity="0.7"/></svg>`;
    } else {
      body = `<div class="peek-lines"><div class="peek-line peek-line--accent" style="width:44%"></div><div class="peek-line" style="width:86%"></div><div class="peek-line" style="width:68%"></div><div class="peek-line" style="width:78%"></div></div>`;
    }
    return `<div class="peek-card" data-variant="${variant}">${peekHeadHtml(sheet)}<div class="peek-body">${body}</div></div>`;
  }

  function buildPeekingSheetHtml(sheet, folderVariant) {
    if (!sheet.coverUrl) {
      return buildPeekingFallbackHtml(sheet, folderVariant);
    }
    const variant = escapeHtml(folderVariant || 'xyz');
    const coverUrl = escapeHtml(sheet.coverUrl);
    return `<div class="peek-card" data-variant="${variant}">${peekHeadHtml(sheet)}<div class="peek-cover"><img src="${coverUrl}" alt="" loading="eager" decoding="async"></div></div>`;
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

    // Dynamic liquid-morphism glow derived from the ACTUAL content inside the folder
    const count = sheets.length;
    const isEmpty = count === 0 || Number(folder.fileCount || 0) === 0;
    const dynamicBlur = state.open ? '20px' : count >= 3 ? '28px' : '26px';
    frontGlass.style.setProperty('--glass-blur', dynamicBlur);
    folderEl.classList.toggle('is-empty', isEmpty);

    if (isEmpty) {
      frontGlass.style.setProperty('--content-glow-rgb', '148, 163, 184');
      frontGlass.style.setProperty('--content-glow-alpha', '0.02');
      frontGlass.style.setProperty('--edge-glow-alpha', '0.18');
      return;
    }

    // Weight front cover heavily so folder center glow reflects the actual front cover inside!
    let sumR = 0, sumG = 0, sumB = 0, totalWeight = 0;
    const sampleCount = Math.min(3, count);
    for (let i = 0; i < sampleCount; i++) {
      const rgb = colorForSheet(sheets[i], folder.variant);
      const w = i === 0 ? 2.2 : 1.0;
      sumR += rgb[0] * w; sumG += rgb[1] * w; sumB += rgb[2] * w;
      totalWeight += w;
    }
    const avgRgb = `${Math.round(sumR / totalWeight)}, ${Math.round(sumG / totalWeight)}, ${Math.round(sumB / totalWeight)}`;
    const glowAlpha = Math.min(0.62, 0.38 + sampleCount * 0.08).toFixed(2);
    const edgeAlpha = state.open ? '0.82' : '0.68';
    frontGlass.style.setProperty('--content-glow-rgb', avgRgb);
    frontGlass.style.setProperty('--content-glow-alpha', glowAlpha);
    frontGlass.style.setProperty('--edge-glow-alpha', edgeAlpha);

    // Closed: compact rounded sheet strips peek cleanly above the front pocket lip
    // while keeping the sculpted frosted-glass folder pocket clearly visible.
    const closedTransforms = {
      1: ['translateX(-50%) translateY(-4px) scale(0.96)'],
      2: [
        'translateX(-50%) translateY(-2px) scale(0.96)',
        'translateX(-53%) translateY(-10px) rotate(-1.6deg) scale(0.92)'
      ],
      3: [
        'translateX(-50%) translateY(-2px) scale(0.96)',
        'translateX(-54%) translateY(-10px) rotate(-1.8deg) scale(0.92)',
        'translateX(-46%) translateY(-13px) rotate(1.6deg) scale(0.90)'
      ],
      4: [
        'translateX(-50%) translateY(-2px) scale(0.96)',
        'translateX(-54%) translateY(-10px) rotate(-1.8deg) scale(0.92)',
        'translateX(-46%) translateY(-13px) rotate(1.6deg) scale(0.90)',
        'translateX(-50%) translateY(-17px) rotate(-0.8deg) scale(0.88)'
      ]
    };

    const openTransforms = {
      1: ['translateX(-50%) translateY(-12px) scale(0.99)'],
      2: [
        'translateX(-50%) translateY(-8px) scale(0.98)',
        'translateX(-58%) translateY(-20px) rotate(-5.5deg) scale(0.94)'
      ],
      3: [
        'translateX(-50%) translateY(-8px) scale(0.98)',
        'translateX(-58%) translateY(-20px) rotate(-5.5deg) scale(0.94)',
        'translateX(-42%) translateY(-19px) rotate(5deg) scale(0.94)'
      ],
      4: [
        'translateX(-50%) translateY(-8px) scale(0.98)',
        'translateX(-58%) translateY(-20px) rotate(-5.5deg) scale(0.94)',
        'translateX(-42%) translateY(-19px) rotate(5deg) scale(0.94)',
        'translateX(-51%) translateY(-26px) rotate(-2deg) scale(0.91)'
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

      // Dynamically refine folder center glow from actual rendered front cover image pixels!
      if (i === 0 && sheet.coverUrl) {
        const img = card.querySelector('img');
        if (img) {
          const applySample = () => {
            sampleImageGlowRgb(img, (rgb) => {
              frontGlass.style.setProperty('--content-glow-rgb', `${rgb[0]}, ${rgb[1]}, ${rgb[2]}`);
              frontGlass.style.setProperty('--content-glow-alpha', '0.58');
              frontGlass.style.setProperty('--edge-glow-alpha', '0.78');
            });
          };
          if (img.complete && img.naturalWidth > 0) applySample();
          else img.addEventListener('load', applySample, { once: true });
        }
      }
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
        <svg viewBox="0 0 224 175" fill="none" xmlns="http://www.w3.org/2000/svg" preserveAspectRatio="none">
          <path class="folder-tab-fill" d="M 20 6 H 88 C 99 6, 102 17, 114 20 H 198 C 208 20, 214 26, 214 36 V 157 C 214 166, 208 171, 198 171 H 26 C 17 171, 10 164, 10 155 V 20 C 10 11, 13 6, 20 6 Z"/>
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
    const isLiquid = mode === 'liquid';
    document.documentElement.classList.toggle('vellum-light', isLight);
    document.documentElement.classList.toggle('vellum-liquid', isLiquid);
    document.documentElement.classList.toggle('dark', !isLight);
    document.body.classList.toggle('vellum-light', isLight);
    document.body.classList.toggle('vellum-liquid', isLiquid);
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
