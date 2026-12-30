/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB = global.LifeOSDB;

  const notifState = {
    appState: null,
    sentKeys: new Set(),
    activeReminders: [],
    timerId: null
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

  function updatePermissionStatusUI() {
    const statusEl = $('notif-perm-status');
    if (!statusEl) return;

    if (!('Notification' in global)) {
      statusEl.textContent = 'Status: Browser Notifications are not supported on this browser. In-app reminders remain active.';
      return;
    }

    const perm = global.Notification.permission;
    if (perm === 'granted') {
      statusEl.textContent = 'Status: Granted (active while browser/app session is running; in-app fallback always active).';
    } else if (perm === 'denied') {
      statusEl.textContent = 'Status: Blocked by browser settings. In-app reminders remain active.';
    } else {
      statusEl.textContent = 'Status: Not requested yet. Click above to allow optional browser notifications.';
    }
  }

  async function requestPermission() {
    if (!('Notification' in global)) {
      global.LifeOSApp.showToast('Browser notifications are unsupported here. In-app reminders will be used.');
      updatePermissionStatusUI();
      return;
    }

    try {
      const result = await global.Notification.requestPermission();
      updatePermissionStatusUI();
      if (result === 'granted') {
        sendBrowserNotification('Life OS Reminders Enabled', 'You will receive reminders while Life OS is open.');
      } else {
        global.LifeOSApp.showToast('Permission not granted. In-app reminders will still appear inside the app.');
      }
    } catch (_) {
      updatePermissionStatusUI();
    }
  }

  function sendBrowserNotification(title, body) {
    if (!('Notification' in global) || global.Notification.permission !== 'granted') return false;
    try {
      new global.Notification(title, {
        body,
        icon: './icons/icon-192.svg',
        tag: `lifeos-${title}`
      });
      return true;
    } catch (_) {
      return false;
    }
  }

  function getCurrentHHMM(timeZone) {
    const now = new Date();
    try {
      return new Intl.DateTimeFormat('en-GB', {
        timeZone: timeZone || DB.getSystemTimeZone(),
        hour: '2-digit',
        minute: '2-digit',
        hour12: false
      }).format(now);
    } catch (_) {
      return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
    }
  }

  async function evaluateReminders(notifyLive = false) {
    const s = notifState.appState && notifState.appState.settings;
    const p = notifState.appState && notifState.appState.profile;
    if (!s || !p) return;

    const remCfg = s.reminders || {};
    const todayKey = global.LifeOSApp.getTodayKey();
    const dow = DB.parseDateKey(todayKey).getDay();
    const nowHHMM = getCurrentHHMM(p.timeZone);

    const [tasks, habits, habitLogs, hydro, workouts, journals] = await Promise.all([
      DB.getByIndex('tasks', 'date', todayKey),
      DB.getAllRecords('habits'),
      DB.getByIndex('habitLogs', 'date', todayKey),
      DB.getRecord('hydrationLogs', todayKey),
      DB.getByIndex('workoutLogs', 'date', todayKey),
      DB.getByIndex('journalEntries', 'date', todayKey)
    ]);

    const pending = [];

    // 1. Daily planning
    if (remCfg.planning && tasks.length === 0 && nowHHMM >= (p.planTime || '08:00')) {
      pending.push({
        key: 'planning',
        title: 'Daily Planning',
        message: 'Set your Top 3 priorities for today in the Planner.',
        view: 'planner'
      });
    }

    // 2. Habits due today
    const doneHabitIds = new Set(habitLogs.filter((l) => l.completed).map((l) => l.habitId));
    const dueHabits = habits.filter((h) => !h.archived && global.LifeOSApp.isHabitScheduledOnDay(h, dow) && !doneHabitIds.has(h.id));
    if (remCfg.habits && dueHabits.length > 0) {
      const timedHabit = dueHabits.find((h) => h.reminderTime && nowHHMM >= h.reminderTime);
      if (timedHabit || nowHHMM >= '12:00') {
        pending.push({
          key: 'habits',
          title: 'Daily Habits',
          message: `${dueHabits.length} scheduled habit(s) remaining today.`,
          view: 'habits'
        });
      }
    }

    // 3. Scheduled Workout
    if (remCfg.workout && global.LifeOSApp.isWorkoutScheduledToday(dow) && workouts.length === 0) {
      pending.push({
        key: 'workout',
        title: 'Workout Day',
        message: `Today is a scheduled ${p.exercisePreference || 'exercise'} day.`,
        view: 'health'
      });
    }

    // 4. Water intake
    const waterTarget = s.waterTarget || 8;
    const glasses = hydro ? Number(hydro.glasses || 0) : 0;
    if (remCfg.water && glasses < waterTarget && nowHHMM >= '11:00') {
      pending.push({
        key: 'water',
        title: 'Hydration Reminder',
        message: `${glasses} of ${waterTarget} glasses logged today.`,
        view: 'health'
      });
    }

    // 5. Evening Reflection
    const hasReflection = journals.some((j) => j.type === 'reflection' && (j.content || '').trim().length > 0);
    if (remCfg.reflection && !hasReflection && nowHHMM >= '20:00') {
      pending.push({
        key: 'reflection',
        title: 'Evening Reflection',
        message: 'Capture your daily reflection before ending the day.',
        view: 'journal'
      });
    }

    notifState.activeReminders = pending;

    const badge = $('reminder-badge');
    if (badge) {
      badge.classList.toggle('hidden', pending.length === 0);
    }

    if (notifyLive && pending.length > 0) {
      for (const item of pending) {
        const fireId = `${todayKey}:${item.key}`;
        if (!notifState.sentKeys.has(fireId)) {
          notifState.sentKeys.add(fireId);
          sendBrowserNotification(item.title, item.message);
        }
      }
    }
  }

  async function openRemindersModal() {
    await evaluateReminders(false);
    $('info-modal-title').textContent = 'Reminders & Today’s Nudges';
    const body = $('info-modal-body');
    body.innerHTML = '';

    const note = el(
      'p',
      'muted-text tiny',
      'Note: Browser notifications operate only while the browser or installed web app session permits them. In-app reminders below always stay up to date.'
    );
    body.appendChild(note);

    if (notifState.activeReminders.length === 0) {
      body.appendChild(el('div', 'empty-state-inline', 'All active reminders are caught up for right now.'));
    } else {
      const list = el('div', 'stack-sm');
      list.style.marginTop = '0.75rem';
      notifState.activeReminders.forEach((rem) => {
        const row = el('div', 'task-item');
        const main = el('div', 'task-main');
        main.appendChild(el('div', 'task-title-text', rem.title));
        main.appendChild(el('div', 'muted-text tiny', rem.message));
        const go = el('button', 'btn btn-secondary btn-xs', 'Open →');
        go.type = 'button';
        go.addEventListener('click', () => {
          global.LifeOSApp.closeModal('info-modal');
          global.LifeOSApp.navigateTo(rem.view);
        });
        row.append(main, go);
        list.appendChild(row);
      });
      body.appendChild(list);
    }

    global.LifeOSApp.openModal('info-modal');
  }

  async function init(appState) {
    notifState.appState = appState;
    updatePermissionStatusUI();

    if ($('btn-request-notif-perm')) {
      $('btn-request-notif-perm').addEventListener('click', requestPermission);
    }
    if ($('btn-header-notifications')) {
      $('btn-header-notifications').addEventListener('click', openRemindersModal);
    }

    document.querySelectorAll('#reminder-config-list input[data-rem]').forEach((cb) => {
      cb.addEventListener('change', async () => {
        appState.settings.reminders[cb.dataset.rem] = cb.checked;
        await DB.putRecord('settings', appState.settings);
        await evaluateReminders(false);
      });
    });

    await evaluateReminders(false);

    notifState.timerId = setInterval(() => {
      if (!document.hidden) {
        evaluateReminders(true);
      }
    }, 60000);

    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) evaluateReminders(false);
    });
  }

  global.LifeOSNotifications = {
    init,
    evaluateReminders,
    sendBrowserNotification,
    openRemindersModal
  };
})(window);
