/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB = global.LifeOSDB;
  const RING_CIRCUMFERENCE = 603.19; // 2 * PI * 96

  const focusState = {
    appState: null,
    mode: 'focus', // 'focus' | 'short' | 'long'
    running: false,
    totalSeconds: 25 * 60,
    remainingSeconds: 25 * 60,
    targetEndMs: null,
    intervalId: null,
    fullscreen: false
  };

  function $(id) {
    return document.getElementById(id);
  }

  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = String(text);
    return node;
  }

  function getModeMinutes(mode) {
    if (mode === 'short') return Math.max(1, Number($('focus-dur-short').value) || 5);
    if (mode === 'long') return Math.max(1, Number($('focus-dur-long').value) || 15);
    return Math.max(1, Number($('focus-dur-work').value) || 25);
  }

  function formatMMSS(sec) {
    const s = Math.max(0, Math.ceil(sec));
    const m = Math.floor(s / 60);
    const r = s % 60;
    return `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
  }

  function updateDisplay() {
    $('focus-timer-display').textContent = formatMMSS(focusState.remainingSeconds);

    const labels = {
      focus: 'Deep Focus',
      short: 'Short Break',
      long: 'Long Break'
    };
    $('focus-mode-label').textContent = labels[focusState.mode] || 'Deep Focus';

    const ratio = focusState.totalSeconds > 0
      ? Math.max(0, Math.min(1, focusState.remainingSeconds / focusState.totalSeconds))
      : 0;
    const offset = RING_CIRCUMFERENCE * (1 - ratio);
    $('focus-ring-progress').style.strokeDashoffset = String(offset);

    $('btn-focus-start').disabled = focusState.running;
    $('btn-focus-pause').disabled = !focusState.running;
  }

  function switchMode(mode) {
    pauseTimer();
    focusState.mode = mode;
    const mins = getModeMinutes(mode);
    focusState.totalSeconds = mins * 60;
    focusState.remainingSeconds = mins * 60;

    document.querySelectorAll('[data-focus-mode]').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.focusMode === mode);
    });
    updateDisplay();
  }

  function startTimer() {
    if (focusState.running) return;
    if (focusState.remainingSeconds <= 0) {
      const mins = getModeMinutes(focusState.mode);
      focusState.totalSeconds = mins * 60;
      focusState.remainingSeconds = mins * 60;
    }

    focusState.running = true;
    focusState.targetEndMs = Date.now() + focusState.remainingSeconds * 1000;
    updateDisplay();

    if (global.LifeOSAudio) global.LifeOSAudio.playEffect('click');

    focusState.intervalId = setInterval(() => {
      const leftSec = Math.max(0, (focusState.targetEndMs - Date.now()) / 1000);
      focusState.remainingSeconds = Math.ceil(leftSec);
      updateDisplay();

      if (leftSec <= 0) {
        completeSession();
      }
    }, 250);
  }

  function pauseTimer() {
    if (focusState.intervalId) {
      clearInterval(focusState.intervalId);
      focusState.intervalId = null;
    }
    if (focusState.running && focusState.targetEndMs) {
      focusState.remainingSeconds = Math.max(0, Math.ceil((focusState.targetEndMs - Date.now()) / 1000));
    }
    focusState.running = false;
    focusState.targetEndMs = null;
    updateDisplay();
  }

  function resetTimer() {
    pauseTimer();
    const mins = getModeMinutes(focusState.mode);
    focusState.totalSeconds = mins * 60;
    focusState.remainingSeconds = mins * 60;
    updateDisplay();
  }

  async function completeSession() {
    pauseTimer();
    const durationMinutes = Math.round(focusState.totalSeconds / 60);
    const label = $('focus-session-label').value.trim() || (focusState.mode === 'focus' ? 'Deep Work Session' : 'Recovery Break');
    const dateKey = global.LifeOSApp.getTodayKey();

    await DB.putRecord('focusSessions', {
      id: DB.generateId('focus'),
      date: dateKey,
      mode: focusState.mode,
      label,
      durationMinutes,
      completedAt: new Date().toISOString()
    });

    if (global.LifeOSAudio) global.LifeOSAudio.playEffect('milestone');

    const msg = focusState.mode === 'focus'
      ? `Focus session completed (${durationMinutes} min): ${label}`
      : `${durationMinutes}-minute break finished. Ready to resume!`;

    global.LifeOSApp.showToast(msg);
    if (global.LifeOSNotifications && typeof global.LifeOSNotifications.sendBrowserNotification === 'function') {
      global.LifeOSNotifications.sendBrowserNotification('Life OS Focus Timer', msg);
    }

    resetTimer();
    await renderHistory();
  }

  async function renderHistory() {
    const list = $('focus-history-list');
    if (!list) return;
    list.innerHTML = '';

    const sessions = (await DB.getAllRecords('focusSessions'))
      .sort((a, b) => (b.completedAt || '').localeCompare(a.completedAt || ''));

    const totalFocusMin = sessions
      .filter((s) => s.mode === 'focus')
      .reduce((acc, s) => acc + (Number(s.durationMinutes) || 0), 0);

    $('focus-total-minutes').textContent = `${totalFocusMin} min focus total`;

    if (sessions.length === 0) {
      list.appendChild(el('li', 'empty-state-inline', 'No completed focus sessions yet. Start a timer to log your first session.'));
      return;
    }

    sessions.slice(0, 20).forEach((s) => {
      const li = el('li', 'task-item');
      const main = el('div', 'task-main');
      main.appendChild(el('div', 'task-title-text', s.label || 'Focus Session'));
      const meta = el('div', 'task-meta');
      meta.appendChild(el('span', 'pill pill-accent', `${s.durationMinutes} min`));
      meta.appendChild(el('span', 'pill', s.mode));
      meta.appendChild(el('span', '', s.date));
      main.appendChild(meta);

      const del = el('button', 'btn btn-ghost btn-xs', '🗑');
      del.type = 'button';
      del.setAttribute('aria-label', 'Delete session');
      del.addEventListener('click', async () => {
        await DB.deleteRecord('focusSessions', s.id);
        await renderHistory();
      });

      li.append(main, del);
      list.appendChild(li);
    });
  }

  async function init(appState) {
    focusState.appState = appState;
    bindEvents();
    updateDisplay();
    await renderHistory();
  }

  function bindEvents() {
    document.querySelectorAll('[data-focus-mode]').forEach((btn) => {
      btn.addEventListener('click', () => switchMode(btn.dataset.focusMode));
    });

    $('btn-focus-start').addEventListener('click', startTimer);
    $('btn-focus-pause').addEventListener('click', pauseTimer);
    $('btn-focus-reset').addEventListener('click', resetTimer);

    ['focus-dur-work', 'focus-dur-short', 'focus-dur-long'].forEach((id) => {
      $(id).addEventListener('change', () => {
        if (!focusState.running) resetTimer();
      });
    });

    $('btn-focus-fullscreen').addEventListener('click', () => {
      focusState.fullscreen = !focusState.fullscreen;
      $('view-focus').classList.toggle('focus-fullscreen-active', focusState.fullscreen);
      $('btn-focus-fullscreen').textContent = focusState.fullscreen ? 'Exit Focus View' : 'Distraction-Free View';
    });

    document.addEventListener('visibilitychange', () => {
      if (!document.hidden && focusState.running && focusState.targetEndMs) {
        const leftSec = Math.max(0, (focusState.targetEndMs - Date.now()) / 1000);
        focusState.remainingSeconds = Math.ceil(leftSec);
        updateDisplay();
        if (leftSec <= 0) completeSession();
      }
    });
  }

  async function render() {
    updateDisplay();
    await renderHistory();
  }

  global.LifeOSFocus = {
    init,
    render
  };
})(window);
