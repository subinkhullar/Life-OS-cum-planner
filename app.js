/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB = global.LifeOSDB;

  const INSPIRATIONS = [
    'Clarity precedes mastery. One deliberate step today builds the year you envision.',
    'Consistency outlasts intensity. Protect your daily fundamentals.',
    'Design your environment so good habits become effortless.',
    'Progress is forged in quiet focus when nobody is watching.',
    'Measure days by alignment with your priorities, not mere busyness.',
    'Rest intentionally on scheduled recovery days; sustainable excellence is a marathon.',
    'Small promises kept to yourself compound into unshakable confidence.'
  ];

  const REFLECTION_PROMPTS = [
    'What is one meaningful win you want to create today?',
    'Which priority, if completed today, would make everything else feel lighter?',
    'What are you genuinely grateful for in this season of 2027?',
    'What distraction can you remove today to reclaim your focus?',
    'How did you honour your health and energy today?'
  ];

  const ATMOSPHERE_META = {
    'mountain-lake': { icon: '🏔️', label: 'Mountain Lake' },
    'ocean-horizon': { icon: '🌊', label: 'Ocean Horizon' },
    'forest-retreat': { icon: '🌲', label: 'Forest Retreat' },
    'city-night': { icon: '🌃', label: 'City at Night' },
    'northern-lights': { icon: '🌌', label: 'Northern Lights' },
    'minimalist-dark': { icon: '🖤', label: 'Minimalist Dark' },
    'custom-bg': { icon: '🖼️', label: 'Custom Background' }
  };

  const state = {
    profile: null,
    settings: null,
    currentView: 'home',
    plannerDate: null,
    showArchivedHabits: false,
    onboardingStep: 1,
    inspirationIndex: 0,
    deferredInstallPrompt: null,
    avatarObjectUrl: null,
    bgObjectUrl: null,
    clockTimer: null
  };

  // =========================================================
  // UTILITIES & SAFE DOM HELPERS
  // =========================================================
  function $(id) {
    return document.getElementById(id);
  }

  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = String(text);
    return node;
  }

  function announce(msg) {
    const region = $('sr-announcer');
    if (region) {
      region.textContent = '';
      setTimeout(() => { region.textContent = msg; }, 40);
    }
  }

  function showToast(message, duration = 3400) {
    const container = $('toast-container');
    if (!container) return;
    const toast = el('div', 'toast', message);
    container.appendChild(toast);
    announce(message);
    setTimeout(() => {
      toast.style.opacity = '0';
      setTimeout(() => toast.remove(), 220);
    }, duration);
  }

  function playSfx(type) {
    if (global.LifeOSAudio && typeof global.LifeOSAudio.playEffect === 'function') {
      global.LifeOSAudio.playEffect(type);
    }
  }

  function getTodayKey() {
    const tz = state.profile ? state.profile.timeZone : DB.getSystemTimeZone();
    return DB.getLocalDateKey(new Date(), tz);
  }

  async function optimiseImageFile(file, maxSize = 512, quality = 0.84) {
    if (!file || !file.type.startsWith('image/')) {
      throw new Error('Please choose a valid image file.');
    }
    return new Promise((resolve, reject) => {
      const url = URL.createObjectURL(file);
      const img = new Image();
      img.onload = () => {
        try {
          let { width, height } = img;
          if (width > maxSize || height > maxSize) {
            if (width >= height) {
              height = Math.round((height * maxSize) / width);
              width = maxSize;
            } else {
              width = Math.round((width * maxSize) / height);
              height = maxSize;
            }
          }
          const canvas = document.createElement('canvas');
          canvas.width = width;
          canvas.height = height;
          const ctx = canvas.getContext('2d');
          ctx.drawImage(img, 0, 0, width, height);
          canvas.toBlob(
            (blob) => {
              URL.revokeObjectURL(url);
              if (blob) resolve(blob);
              else reject(new Error('Image optimisation failed.'));
            },
            'image/webp',
            quality
          );
        } catch (err) {
          URL.revokeObjectURL(url);
          reject(err);
        }
      };
      img.onerror = () => {
        URL.revokeObjectURL(url);
        reject(new Error('Unable to read image file.'));
      };
      img.src = url;
    });
  }

  // =========================================================
  // MODAL MANAGEMENT
  // =========================================================
  function openModal(modalId) {
    const modal = $(modalId);
    if (!modal) return;
    modal.classList.remove('hidden');
    const firstInput = modal.querySelector('input:not([type="hidden"]), select, textarea, button:not(.modal-close)');
    if (firstInput) setTimeout(() => firstInput.focus(), 40);
  }

  function closeModal(modalId) {
    const modal = $(modalId);
    if (!modal) return;
    modal.classList.add('hidden');
  }

  function closeAllModals() {
    document.querySelectorAll('.modal-backdrop').forEach((m) => m.classList.add('hidden'));
  }

  // =========================================================
  // THEME, ATMOSPHERE & PROFILE PRESENTATION
  // =========================================================
  function applyAppearance() {
    const s = state.settings;
    const p = state.profile;
    if (!s || !p) return;

    const root = document.documentElement;
    root.setAttribute('data-theme', s.theme || 'midnight-obsidian');
    root.setAttribute('data-atmosphere', s.atmosphere || 'minimalist-dark');
    root.setAttribute('data-reduced-motion', s.reducedMotion ? 'true' : 'false');

    if (s.theme === 'custom' && s.customTheme) {
      root.style.setProperty('--custom-bg', s.customTheme.bg || '#080B12');
      root.style.setProperty('--custom-surface', s.customTheme.surface || '#151A25');
      root.style.setProperty('--custom-accent', s.customTheme.accent || '#00D4FF');
      root.style.setProperty('--custom-text', s.customTheme.text || '#FFFFFF');
    } else {
      root.style.removeProperty('--custom-bg');
      root.style.removeProperty('--custom-surface');
      root.style.removeProperty('--custom-accent');
      root.style.removeProperty('--custom-text');
    }

    // Custom Background Photo
    const bgLayer = $('custom-bg-layer');
    if (state.bgObjectUrl) {
      URL.revokeObjectURL(state.bgObjectUrl);
      state.bgObjectUrl = null;
    }
    if (bgLayer) {
      if (s.atmosphere === 'custom-bg' && s.customBackgroundBlob instanceof Blob) {
        state.bgObjectUrl = URL.createObjectURL(s.customBackgroundBlob);
        bgLayer.style.backgroundImage = `url("${state.bgObjectUrl}")`;
        bgLayer.style.opacity = '0.28';
      } else {
        bgLayer.style.backgroundImage = 'none';
        bgLayer.style.opacity = '0';
      }
    }

    // Atmosphere Pill
    const meta = ATMOSPHERE_META[s.atmosphere] || ATMOSPHERE_META['minimalist-dark'];
    if ($('header-atmosphere-icon')) $('header-atmosphere-icon').textContent = meta.icon;
    if ($('header-atmosphere-label')) $('header-atmosphere-label').textContent = meta.label;

    // Avatar Display
    if (state.avatarObjectUrl) {
      URL.revokeObjectURL(state.avatarObjectUrl);
      state.avatarObjectUrl = null;
    }
    const headerImg = $('header-avatar-img');
    const headerFallback = $('header-avatar-fallback');
    const profImg = $('profile-avatar-preview');
    const profFallback = $('profile-avatar-placeholder');
    const initial = (p.displayName || 'S').trim().charAt(0).toUpperCase() || 'S';

    if (p.photoBlob instanceof Blob) {
      state.avatarObjectUrl = URL.createObjectURL(p.photoBlob);
      [headerImg, profImg].forEach((img) => {
        if (img) {
          img.src = state.avatarObjectUrl;
          img.classList.remove('hidden');
        }
      });
      [headerFallback, profFallback].forEach((fb) => fb && fb.classList.add('hidden'));
    } else {
      [headerImg, profImg].forEach((img) => img && img.classList.add('hidden'));
      if (headerFallback) {
        headerFallback.textContent = initial;
        headerFallback.classList.remove('hidden');
      }
      if (profFallback) {
        profFallback.textContent = initial;
        profFallback.classList.remove('hidden');
      }
    }

    updateHeaderClock();
    applyDashboardLayout();
  }

  function updateHeaderClock() {
    const p = state.profile;
    if (!p) return;
    const now = new Date();
    const tz = p.timeZone || DB.getSystemTimeZone();

    let hour = now.getHours();
    try {
      const hourStr = new Intl.DateTimeFormat('en-GB', { timeZone: tz, hour: '2-digit', hour12: false }).format(now);
      hour = parseInt(hourStr, 10);
    } catch (_) { /* ignore */ }

    const part = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening';
    const name = p.displayName || 'Explorer';
    if ($('header-greeting')) $('header-greeting').textContent = `${part}, ${name}`;

    try {
      const formatted = new Intl.DateTimeFormat(p.language || 'en', {
        timeZone: tz,
        weekday: 'short',
        day: 'numeric',
        month: 'short',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
      }).format(now);
      if ($('header-datetime')) $('header-datetime').textContent = formatted;
    } catch (_) {
      if ($('header-datetime')) $('header-datetime').textContent = now.toLocaleString();
    }
  }

  function applyDashboardLayout() {
    const grid = $('dashboard-grid');
    if (!grid || !state.settings || !Array.isArray(state.settings.dashboardModules)) return;

    const moduleMap = {};
    grid.querySelectorAll('.dash-card').forEach((card) => {
      moduleMap[card.dataset.module] = card;
    });

    state.settings.dashboardModules.forEach((mod) => {
      const card = moduleMap[mod.id];
      if (!card) return;
      card.classList.toggle('hidden', mod.visible === false);
      grid.appendChild(card);
    });
  }

  // =========================================================
  // DAILY RESET & RECURRING TASKS ENGINE
  // =========================================================
  async function handleDailyBoundaryCheck() {
    const todayKey = getTodayKey();
    const lastActive = state.settings.lastActiveDate;

    if (lastActive !== todayKey) {
      // Generate recurring task instances for today without deleting or duplicating existing ones
      const allTasks = await DB.getAllRecords('tasks');
      const todayTemplates = new Set(
        allTasks
          .filter((t) => t.date === todayKey && t.parentRecurringId)
          .map((t) => t.parentRecurringId)
      );

      const templates = allTasks.filter((t) => t.recurrence && t.recurrence !== 'none' && !t.parentRecurringId && t.date < todayKey);
      const todayDateObj = DB.parseDateKey(todayKey);
      const dow = todayDateObj.getDay(); // 0=Sun..6=Sat

      for (const tpl of templates) {
        if (todayTemplates.has(tpl.id)) continue;

        let dueToday = false;
        if (tpl.recurrence === 'daily') dueToday = true;
        else if (tpl.recurrence === 'weekdays' && dow >= 1 && dow <= 5) dueToday = true;
        else if (tpl.recurrence === 'weekly') {
          const tplDow = DB.parseDateKey(tpl.date).getDay();
          if (tplDow === dow) dueToday = true;
        }

        if (dueToday) {
          await DB.putRecord('tasks', {
            id: DB.generateId('task'),
            title: tpl.title,
            date: todayKey,
            dueTime: tpl.dueTime || '',
            category: tpl.category || 'Personal Growth',
            priority: tpl.priority || 'medium',
            isMit: Boolean(tpl.isMit),
            recurrence: 'none',
            parentRecurringId: tpl.id,
            notes: tpl.notes || '',
            completed: false,
            order: tpl.order || Date.now(),
            createdAt: new Date().toISOString()
          });
        }
      }

      state.settings.lastActiveDate = todayKey;
      await DB.putRecord('settings', state.settings);
    }
  }

  // =========================================================
  // NAVIGATION
  // =========================================================
  function navigateTo(viewName) {
    if (!viewName) return;
    state.currentView = viewName;

    document.querySelectorAll('.app-view').forEach((sec) => {
      const match = sec.id === `view-${viewName}`;
      sec.classList.toggle('active', match);
      sec.hidden = !match;
    });

    document.querySelectorAll('.nav-item, .mob-nav-btn[data-view]').forEach((btn) => {
      const isActive = btn.dataset.view === viewName;
      btn.classList.toggle('active', isActive);
      if (isActive) btn.setAttribute('aria-current', 'page');
      else btn.removeAttribute('aria-current');
    });

    closeModal('mobile-more-sheet');
    playSfx('nav');
    refreshView(viewName);
    const mainEl = $('main-content');
    if (mainEl) mainEl.scrollTop = 0;
  }

  async function refreshView(viewName) {
    switch (viewName) {
      case 'home':
        await renderDashboard();
        break;
      case 'planner':
        await renderPlanner();
        break;
      case 'calendar':
        if (global.LifeOSCalendar) await global.LifeOSCalendar.render();
        break;
      case 'goals':
        await renderGoals();
        break;
      case 'habits':
        await renderHabits();
        break;
      case 'health':
        if (global.LifeOSHealth) await global.LifeOSHealth.render();
        break;
      case 'insights':
        if (global.LifeOSAnalytics) await global.LifeOSAnalytics.renderInsightsView();
        break;
      case 'journal':
        if (global.LifeOSJournal) await global.LifeOSJournal.render();
        break;
      case 'focus':
        if (global.LifeOSFocus) await global.LifeOSFocus.render();
        break;
      case 'profile':
        renderProfileView();
        break;
      case 'settings':
        renderSettingsView();
        break;
      default:
        break;
    }
  }

  async function recalculateScoreAndRefresh() {
    const todayKey = getTodayKey();
    if (global.LifeOSAnalytics) {
      await global.LifeOSAnalytics.calculateAndSaveDailyScore(todayKey);
    }
    if (state.currentView === 'home') {
      await renderDashboard();
    }
  }

  // =========================================================
  // ONBOARDING WIZARD
  // =========================================================
  function showOnboarding(step = 1) {
    state.onboardingStep = step;
    $('onboarding-overlay').classList.remove('hidden');
    updateOnboardingUI();
  }

  function updateOnboardingUI() {
    const step = state.onboardingStep;
    document.querySelectorAll('.onboarding-step').forEach((s) => {
      s.classList.toggle('active', Number(s.dataset.step) === step);
    });
    $('onboarding-step-label').textContent = `Step ${step} of 6`;
    $('onboarding-progress-fill').style.width = `${(step / 6) * 100}%`;
    $('onboarding-progressbar').setAttribute('aria-valuenow', String(step));
    $('btn-onboard-prev').disabled = step === 1;
    $('btn-onboard-next').classList.toggle('hidden', step === 6);
    $('btn-onboard-finish').classList.toggle('hidden', step !== 6);
  }

  async function completeOnboarding(skipped = false) {
    if (!skipped) {
      const focusScopeEl = document.querySelector('input[name="focusScope"]:checked');
      state.profile.focusScope = focusScopeEl ? focusScopeEl.value : 'complete';

      // Q2: 3 biggest goals for 2027
      const goalInputs = ['onboard-goal-1', 'onboard-goal-2', 'onboard-goal-3']
        .map((id) => ($(id) ? $(id).value.trim() : ''))
        .filter(Boolean);

      for (const title of goalInputs) {
        const goalId = DB.generateId('goal');
        await DB.putRecord('goals', {
          id: goalId,
          title,
          description: '2027 Primary Goal',
          category: 'Personal Growth',
          year: '2027',
          targetDate: '2027-12-31',
          priority: 'high',
          progress: 0,
          nextAction: 'Define first action step',
          notes: '',
          completed: false,
          createdAt: new Date().toISOString()
        });
        // Add 4 initial milestone slots to support structured milestone tracking
        for (let i = 1; i <= 4; i++) {
          await DB.putRecord('milestones', {
            id: DB.generateId('ms'),
            goalId,
            title: `Milestone ${i}`,
            completed: false,
            order: i
          });
        }
      }

      // Q3: 3-5 daily habits
      const habitInputs = ['onboard-habit-1', 'onboard-habit-2', 'onboard-habit-3', 'onboard-habit-4', 'onboard-habit-5']
        .map((id) => ($(id) ? $(id).value.trim() : ''))
        .filter(Boolean);

      for (const hTitle of habitInputs) {
        await DB.putRecord('habits', {
          id: DB.generateId('habit'),
          title: hTitle,
          frequency: 'daily',
          days: [0, 1, 2, 3, 4, 5, 6],
          color: '#00D4FF',
          reminderTime: '',
          archived: false,
          createdAt: new Date().toISOString()
        });
      }

      // Q4: Exercise days & preference
      const workoutDays = Array.from(document.querySelectorAll('input[name="workoutDays"]:checked')).map((cb) => Number(cb.value));
      state.profile.workoutDays = workoutDays;
      state.profile.exercisePreference = $('onboard-exercise-pref').value;

      // Q5: Atmosphere & optional custom background
      const atmoEl = document.querySelector('input[name="atmosphere"]:checked');
      state.settings.atmosphere = atmoEl ? atmoEl.value : 'minimalist-dark';
      const customBgFile = $('onboard-custom-bg-file').files[0];
      if (state.settings.atmosphere === 'custom-bg' && customBgFile) {
        try {
          state.settings.customBackgroundBlob = await optimiseImageFile(customBgFile, 1440, 0.82);
        } catch (_) { /* ignore */ }
      }

      // Q6: Personalisation
      const nameVal = $('onboard-display-name').value.trim();
      if (nameVal) state.profile.displayName = nameVal;

      const avatarFile = $('onboard-avatar-file').files[0];
      if (avatarFile) {
        try {
          state.profile.photoBlob = await optimiseImageFile(avatarFile, 512, 0.85);
        } catch (_) { /* ignore */ }
      }

      state.settings.theme = $('onboard-theme').value;
      const accent = $('onboard-accent-color').value;
      if (state.settings.theme === 'custom' && accent) {
        state.settings.customTheme.accent = accent;
      }

      state.profile.wakeTime = $('onboard-wake-time').value || '06:30';
      state.profile.planTime = $('onboard-plan-time').value || '08:00';
      state.profile.weekStart = Number($('onboard-week-start').value || 1);
      const notifEnabled = $('onboard-notifications').checked;
      Object.keys(state.settings.reminders).forEach((k) => {
        state.settings.reminders[k] = notifEnabled;
      });
      state.settings.audio.sfxEnabled = $('onboard-sounds').checked;
    }

    state.settings.onboardingCompleted = true;
    await DB.putRecord('profile', state.profile);
    await DB.putRecord('settings', state.settings);

    $('onboarding-overlay').classList.add('hidden');
    applyAppearance();
    await recalculateScoreAndRefresh();
    showToast(skipped ? 'Setup skipped. You can personalise anytime in Settings.' : 'Welcome to your personalised Life OS!');
  }

  // =========================================================
  // DASHBOARD RENDERING
  // =========================================================
  async function renderDashboard() {
    const todayKey = getTodayKey();

    if (global.LifeOSAnalytics) {
      await global.LifeOSAnalytics.calculateAndSaveDailyScore(todayKey);
      await global.LifeOSAnalytics.renderDashboardWidgets(todayKey);
    }

    // Today's Priorities
    const tasks = (await DB.getByIndex('tasks', 'date', todayKey)).sort((a, b) => (a.order || 0) - (b.order || 0));
    const mits = tasks.filter((t) => t.isMit);
    const priorityList = $('dash-priorities-list');
    priorityList.innerHTML = '';
    const displayTasks = mits.length > 0 ? mits : tasks.slice(0, 3);
    if (displayTasks.length === 0) {
      priorityList.appendChild(el('li', 'empty-state-inline', 'No priorities scheduled for today yet.'));
    } else {
      displayTasks.forEach((t) => {
        const li = el('li', `task-item ${t.completed ? 'completed' : ''}`);
        const chk = el('button', 'task-check-btn', t.completed ? '✓' : '');
        chk.type = 'button';
        chk.setAttribute('aria-label', `Toggle ${t.title}`);
        chk.addEventListener('click', () => toggleTaskCompletion(t.id));

        const main = el('div', 'task-main');
        main.appendChild(el('div', 'task-title-text', t.title));
        li.append(chk, main);
        priorityList.appendChild(li);
      });
    }

    // Daily Habits
    const allHabits = (await DB.getAllRecords('habits')).filter((h) => !h.archived);
    const todayDow = DB.parseDateKey(todayKey).getDay();
    const scheduledHabits = allHabits.filter((h) => isHabitScheduledOnDay(h, todayDow));
    const todayHabitLogs = await DB.getByIndex('habitLogs', 'date', todayKey);
    const completedSet = new Set(todayHabitLogs.filter((l) => l.completed).map((l) => l.habitId));

    const dashHabits = $('dash-habits-list');
    dashHabits.innerHTML = '';
    if (scheduledHabits.length === 0) {
      dashHabits.appendChild(el('li', 'empty-state-inline', 'No habits scheduled for today.'));
    } else {
      scheduledHabits.slice(0, 5).forEach((h) => {
        const done = completedSet.has(h.id);
        const li = el('li', `task-item ${done ? 'completed' : ''}`);
        const chk = el('button', 'task-check-btn', done ? '✓' : '');
        chk.type = 'button';
        chk.style.borderColor = h.color || 'var(--accent)';
        chk.addEventListener('click', () => toggleHabitForDate(h.id, todayKey));
        const main = el('div', 'task-main');
        main.appendChild(el('div', 'task-title-text', h.title));
        li.append(chk, main);
        dashHabits.appendChild(li);
      });
    }

    // Goal Progress
    const goals = (await DB.getAllRecords('goals')).slice(0, 3);
    const dashGoals = $('dash-goals-list');
    dashGoals.innerHTML = '';
    if (goals.length === 0) {
      dashGoals.appendChild(el('p', 'empty-state-inline', 'Define your 2027 goals to track milestones here.'));
    } else {
      goals.forEach((g) => {
        const wrap = el('div', 'stack-xs');
        const row = el('div', 'breakdown-row');
        row.appendChild(el('strong', '', g.title));
        row.appendChild(el('span', '', `${g.progress || 0}%`));
        const track = el('div', 'progress-bar-track');
        const fill = el('div', 'progress-bar-fill');
        fill.style.width = `${g.progress || 0}%`;
        track.appendChild(fill);
        wrap.append(row, track);
        dashGoals.appendChild(wrap);
      });
    }

    // Health Snapshot
    const [hydro, sleep, activity, workoutsToday] = await Promise.all([
      DB.getRecord('hydrationLogs', todayKey),
      DB.getRecord('sleepLogs', todayKey),
      DB.getRecord('activityLogs', todayKey),
      DB.getByIndex('workoutLogs', 'date', todayKey)
    ]);
    const targetWater = state.settings.waterTarget || 8;
    $('dash-water-val').textContent = `${hydro ? hydro.glasses : 0} / ${targetWater}`;
    $('dash-sleep-val').textContent = sleep && sleep.durationHours ? `${sleep.durationHours}h` : '—';
    $('dash-workout-val').textContent = workoutsToday.length > 0 ? `${workoutsToday.length} Done` : (isWorkoutScheduledToday(todayDow) ? 'Scheduled' : 'Rest Day');
    $('dash-steps-val').textContent = activity && activity.steps ? activity.steps.toLocaleString() : '0';

    // Calendar Preview
    await renderDashboardCalendarPreview(todayKey);

    // Daily Reflection Prompt & Inspiration
    const dayIndex = DB.parseDateKey(todayKey).getDate();
    $('dash-reflection-prompt').textContent = REFLECTION_PROMPTS[dayIndex % REFLECTION_PROMPTS.length];
    const todayReflections = (await DB.getByIndex('journalEntries', 'date', todayKey)).filter((j) => j.type === 'reflection');
    if (todayReflections.length > 0 && document.activeElement !== $('dash-reflection-input')) {
      $('dash-reflection-input').value = todayReflections[0].content || '';
    }
    $('dash-motivational-quote').textContent = INSPIRATIONS[(dayIndex + state.inspirationIndex) % INSPIRATIONS.length];
  }

  async function renderDashboardCalendarPreview(todayKey) {
    const preview = $('dash-calendar-preview');
    if (!preview) return;
    preview.innerHTML = '';

    const grid = el('div', 'weekday-toggle-grid');
    for (let offset = -3; offset <= 3; offset++) {
      const dKey = DB.shiftDateKey(todayKey, offset);
      const dt = DB.parseDateKey(dKey);
      const scoreRec = await DB.getRecord('dailyScores', dKey);
      const score = scoreRec ? scoreRec.score : 0;

      const tile = el('button', `cal-tile ${dKey === todayKey ? 'today selected' : ''}`);
      tile.type = 'button';
      tile.style.minWidth = '66px';
      tile.appendChild(el('span', 'cal-tile-num', `${dt.toLocaleDateString('en', { weekday: 'short' })} ${dt.getDate()}`));
      tile.appendChild(el('span', 'cal-tile-score', `${score} pts`));
      tile.addEventListener('click', () => navigateTo('calendar'));
      grid.appendChild(tile);
    }
    preview.appendChild(grid);
  }

  async function openDailyBriefing() {
    const todayKey = getTodayKey();
    const [tasks, habits, logs, goals, hydro] = await Promise.all([
      DB.getByIndex('tasks', 'date', todayKey),
      DB.getAllRecords('habits'),
      DB.getByIndex('habitLogs', 'date', todayKey),
      DB.getAllRecords('goals'),
      DB.getRecord('hydrationLogs', todayKey)
    ]);

    const todayDow = DB.parseDateKey(todayKey).getDay();
    const activeHabits = habits.filter((h) => !h.archived && isHabitScheduledOnDay(h, todayDow));
    const doneHabits = new Set(logs.filter((l) => l.completed).map((l) => l.habitId));
    const mits = tasks.filter((t) => t.isMit);

    const body = $('info-modal-body');
    body.innerHTML = '';
    $('info-modal-title').textContent = `Daily Briefing · ${todayKey}`;

    const stack = el('div', 'form-stack');
    stack.appendChild(el('p', '', `Hello ${state.profile.displayName || 'Explorer'}. Here is your mission briefing for today:`));

    const summaryList = el('ul', 'clean-list');
    summaryList.appendChild(el('li', 'metric-tile', `Top Priorities: ${mits.filter((t) => t.completed).length} of ${mits.length} completed (${tasks.length} total tasks today).`));
    summaryList.appendChild(el('li', 'metric-tile', `Scheduled Habits: ${activeHabits.filter((h) => doneHabits.has(h.id)).length} of ${activeHabits.length} completed.`));
    summaryList.appendChild(el('li', 'metric-tile', `Active 2027 Goals: ${goals.filter((g) => !g.completed).length} in progress.`));
    summaryList.appendChild(el('li', 'metric-tile', `Hydration: ${hydro ? hydro.glasses : 0} / ${state.settings.waterTarget || 8} glasses.`));
    stack.appendChild(summaryList);

    body.appendChild(stack);
    openModal('info-modal');
  }

  function openDashboardCustomiser() {
    const body = $('info-modal-body');
    body.innerHTML = '';
    $('info-modal-title').textContent = 'Customise Dashboard Layout';

    const list = el('div', 'stack-sm');
    const modules = [...state.settings.dashboardModules];

    const renderList = () => {
      list.innerHTML = '';
      modules.forEach((mod, idx) => {
        const row = el('div', 'task-item');
        const label = el('label', 'switch-label');
        const cb = document.createElement('input');
        cb.type = 'checkbox';
        cb.checked = mod.visible !== false;
        cb.addEventListener('change', async () => {
          mod.visible = cb.checked;
          state.settings.dashboardModules = modules;
          await DB.putRecord('settings', state.settings);
          applyDashboardLayout();
        });
        label.append(cb, el('span', '', mod.label));

        const actions = el('div', 'task-actions');
        const up = el('button', 'btn btn-ghost btn-xs', '↑');
        up.type = 'button';
        up.disabled = idx === 0;
        up.addEventListener('click', async () => {
          [modules[idx - 1], modules[idx]] = [modules[idx], modules[idx - 1]];
          state.settings.dashboardModules = modules;
          await DB.putRecord('settings', state.settings);
          applyDashboardLayout();
          renderList();
        });

        const down = el('button', 'btn btn-ghost btn-xs', '↓');
        down.type = 'button';
        down.disabled = idx === modules.length - 1;
        down.addEventListener('click', async () => {
          [modules[idx + 1], modules[idx]] = [modules[idx], modules[idx + 1]];
          state.settings.dashboardModules = modules;
          await DB.putRecord('settings', state.settings);
          applyDashboardLayout();
          renderList();
        });

        actions.append(up, down);
        row.append(label, actions);
        list.appendChild(row);
      });
    };

    renderList();
    body.appendChild(list);
    openModal('info-modal');
  }

  // =========================================================
  // DAILY PLANNER
  // =========================================================
  function populateLifeAreaSelects() {
    const areas = (state.settings && state.settings.lifeAreas) || DB.DEFAULT_LIFE_AREAS;
    ['task-category', 'goal-category'].forEach((id) => {
      const sel = $(id);
      if (!sel) return;
      const prev = sel.value;
      sel.innerHTML = '';
      areas.forEach((a) => {
        const opt = el('option', '', a);
        opt.value = a;
        sel.appendChild(opt);
      });
      if (prev && areas.includes(prev)) sel.value = prev;
    });

    ['planner-category-filter', 'goals-area-filter'].forEach((id) => {
      const sel = $(id);
      if (!sel) return;
      const prev = sel.value;
      sel.innerHTML = '';
      const allOpt = el('option', '', 'All Areas');
      allOpt.value = 'all';
      sel.appendChild(allOpt);
      areas.forEach((a) => {
        const opt = el('option', '', a);
        opt.value = a;
        sel.appendChild(opt);
      });
      if (prev) sel.value = prev;
    });
  }

  async function renderPlanner() {
    const dateKey = state.plannerDate || getTodayKey();
    state.plannerDate = dateKey;
    $('planner-date-picker').value = dateKey;
    $('planner-date-subtitle').textContent = `Schedule for ${DB.parseDateKey(dateKey).toLocaleDateString(state.profile.language || 'en', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' })}`;

    populateLifeAreaSelects();

    const filterArea = $('planner-category-filter').value || 'all';
    const tasks = (await DB.getByIndex('tasks', 'date', dateKey)).sort((a, b) => (a.order || 0) - (b.order || 0));

    const mits = tasks.filter((t) => t.isMit);
    const others = tasks.filter((t) => !t.isMit && (filterArea === 'all' || t.category === filterArea));

    $('planner-mit-count').textContent = `${mits.filter((t) => t.completed).length} / ${mits.length}`;

    renderTaskList($('planner-mit-list'), mits, 'No Top 3 priorities set for this date.');
    renderTaskList($('planner-task-list'), others, 'No additional tasks for this filter.');
  }

  function renderTaskList(ulEl, list, emptyText) {
    ulEl.innerHTML = '';
    if (list.length === 0) {
      ulEl.appendChild(el('li', 'empty-state-inline', emptyText));
      return;
    }

    list.forEach((t, idx) => {
      const li = el('li', `task-item ${t.completed ? 'completed' : ''}`);
      li.draggable = true;
      li.dataset.taskId = t.id;

      li.addEventListener('dragstart', (e) => {
        e.dataTransfer.setData('text/plain', t.id);
      });
      li.addEventListener('dragover', (e) => e.preventDefault());
      li.addEventListener('drop', async (e) => {
        e.preventDefault();
        const draggedId = e.dataTransfer.getData('text/plain');
        if (draggedId && draggedId !== t.id) {
          await swapTaskOrder(draggedId, t.id);
        }
      });

      const chk = el('button', 'task-check-btn', t.completed ? '✓' : '');
      chk.type = 'button';
      chk.setAttribute('aria-label', `Mark ${t.title} ${t.completed ? 'incomplete' : 'complete'}`);
      chk.addEventListener('click', () => toggleTaskCompletion(t.id));

      const main = el('div', 'task-main');
      main.appendChild(el('div', 'task-title-text', t.title));

      const meta = el('div', 'task-meta');
      meta.appendChild(el('span', 'pill', t.category || 'General'));
      meta.appendChild(el('span', 'pill', t.priority || 'medium'));
      if (t.dueTime) meta.appendChild(el('span', '', `⏰ ${t.dueTime}`));
      if (t.recurrence && t.recurrence !== 'none') meta.appendChild(el('span', '', `↻ ${t.recurrence}`));
      main.appendChild(meta);

      if (t.notes) {
        main.appendChild(el('p', 'muted-text tiny', t.notes));
      }

      const actions = el('div', 'task-actions');
      if (idx > 0) {
        const up = el('button', 'btn btn-ghost btn-xs', '↑');
        up.type = 'button';
        up.setAttribute('aria-label', 'Move up');
        up.addEventListener('click', () => swapTaskOrder(t.id, list[idx - 1].id));
        actions.appendChild(up);
      }
      const editBtn = el('button', 'btn btn-ghost btn-xs', '✎');
      editBtn.type = 'button';
      editBtn.setAttribute('aria-label', 'Edit task');
      editBtn.addEventListener('click', () => openTaskModal(t));

      const delBtn = el('button', 'btn btn-ghost btn-xs', '🗑');
      delBtn.type = 'button';
      delBtn.setAttribute('aria-label', 'Delete task');
      delBtn.addEventListener('click', () => deleteTask(t.id));

      actions.append(editBtn, delBtn);
      li.append(chk, main, actions);
      ulEl.appendChild(li);
    });
  }

  async function swapTaskOrder(idA, idB) {
    const [a, b] = await Promise.all([DB.getRecord('tasks', idA), DB.getRecord('tasks', idB)]);
    if (!a || !b) return;
    const ordA = a.order || 0;
    const ordB = b.order || 0;
    a.order = ordB === ordA ? ordB + 1 : ordB;
    b.order = ordA;
    await Promise.all([DB.putRecord('tasks', a), DB.putRecord('tasks', b)]);
    await renderPlanner();
  }

  function openTaskModal(task = null) {
    populateLifeAreaSelects();
    $('task-modal-title').textContent = task ? 'Edit Task' : 'Add Task';
    $('task-id').value = task ? task.id : '';
    $('task-title').value = task ? task.title : '';
    $('task-date').value = task ? task.date : (state.plannerDate || getTodayKey());
    $('task-due-time').value = task ? (task.dueTime || '') : '';
    $('task-category').value = task ? (task.category || 'Personal Growth') : 'Personal Growth';
    $('task-priority').value = task ? (task.priority || 'medium') : 'medium';
    $('task-is-mit').checked = task ? Boolean(task.isMit) : false;
    $('task-recurrence').value = task ? (task.recurrence || 'none') : 'none';
    $('task-notes').value = task ? (task.notes || '') : '';
    openModal('task-modal');
  }

  async function saveTaskFromForm(e) {
    e.preventDefault();
    const id = $('task-id').value;
    const existing = id ? await DB.getRecord('tasks', id) : null;
    const task = {
      id: id || DB.generateId('task'),
      title: $('task-title').value.trim(),
      date: $('task-date').value || getTodayKey(),
      dueTime: $('task-due-time').value,
      category: $('task-category').value,
      priority: $('task-priority').value,
      isMit: $('task-is-mit').checked,
      recurrence: $('task-recurrence').value,
      notes: $('task-notes').value.trim(),
      completed: existing ? existing.completed : false,
      order: existing ? existing.order : Date.now(),
      createdAt: existing ? existing.createdAt : new Date().toISOString()
    };
    if (!task.title) return;

    await DB.putRecord('tasks', task);
    closeModal('task-modal');
    playSfx('click');
    await recalculateScoreAndRefresh();
    if (state.currentView === 'planner') await renderPlanner();
    showToast('Task saved.');
  }

  async function toggleTaskCompletion(taskId) {
    const task = await DB.getRecord('tasks', taskId);
    if (!task) return;
    task.completed = !task.completed;
    task.completedAt = task.completed ? new Date().toISOString() : null;
    await DB.putRecord('tasks', task);
    if (task.completed) playSfx('task');
    await recalculateScoreAndRefresh();
    if (state.currentView === 'planner') await renderPlanner();
  }

  async function deleteTask(taskId) {
    await DB.deleteRecord('tasks', taskId);
    await recalculateScoreAndRefresh();
    if (state.currentView === 'planner') await renderPlanner();
    showToast('Task deleted.');
  }

  // =========================================================
  // GOAL MANAGEMENT SYSTEM
  // =========================================================
  async function renderGoals() {
    populateLifeAreaSelects();
    const yearFilter = $('goals-year-filter').value;
    const areaFilter = $('goals-area-filter').value;

    const [allGoals, allMilestones] = await Promise.all([
      DB.getAllRecords('goals'),
      DB.getAllRecords('milestones')
    ]);

    const filtered = allGoals.filter((g) => {
      const gYear = g.year || (g.targetDate ? g.targetDate.slice(0, 4) : '2027');
      const yearOk = yearFilter === 'all' || gYear === yearFilter;
      const areaOk = areaFilter === 'all' || g.category === areaFilter;
      return yearOk && areaOk;
    });

    const container = $('goals-list-container');
    container.innerHTML = '';

    if (filtered.length === 0) {
      container.appendChild(el('div', 'glass-card empty-state-inline', 'No goals found for this filter. Create your first 2027 goal to begin.'));
      return;
    }

    filtered.forEach((goal) => {
      const milestones = allMilestones.filter((m) => m.goalId === goal.id).sort((a, b) => (a.order || 0) - (b.order || 0));
      const card = el('article', 'glass-card goal-card');

      const header = el('div', 'card-header');
      header.appendChild(el('h2', '', goal.title));
      header.appendChild(el('span', 'pill pill-accent', `${goal.progress || 0}%`));

      const meta = el('div', 'task-meta');
      meta.appendChild(el('span', 'pill', goal.category || 'Personal Growth'));
      meta.appendChild(el('span', 'pill', `Target: ${goal.targetDate || '2027-12-31'}`));
      meta.appendChild(el('span', 'pill', goal.priority || 'high'));

      const barTrack = el('div', 'progress-bar-track');
      const barFill = el('div', 'progress-bar-fill');
      barFill.style.width = `${goal.progress || 0}%`;
      barTrack.appendChild(barFill);

      const nextAction = el('p', 'muted-text tiny', `Next Action: ${goal.nextAction || 'Not specified'}`);

      // Expandable Milestones
      const msToggle = el('button', 'btn btn-secondary btn-xs', `Milestones (${milestones.filter((m) => m.completed).length}/${milestones.length})`);
      msToggle.type = 'button';

      const msWrap = el('div', 'stack-xs hidden');
      milestones.forEach((ms) => {
        const row = el('label', 'milestone-row');
        const cb = document.createElement('input');
        cb.type = 'checkbox';
        cb.checked = Boolean(ms.completed);
        cb.addEventListener('change', async () => {
          ms.completed = cb.checked;
          await DB.putRecord('milestones', ms);
          await syncGoalProgress(goal.id);
        });
        row.append(cb, el('span', '', ms.title));
        msWrap.appendChild(row);
      });

      msToggle.addEventListener('click', () => {
        msWrap.classList.toggle('hidden');
      });

      const footer = el('div', 'card-footer-row');
      const completeBtn = el('button', 'btn btn-ghost btn-xs', goal.completed ? 'Completed ✓' : 'Mark Complete');
      completeBtn.type = 'button';
      completeBtn.addEventListener('click', async () => {
        goal.completed = !goal.completed;
        if (goal.completed) {
          goal.progress = 100;
          playSfx('goal');
        }
        await DB.putRecord('goals', goal);
        await recalculateScoreAndRefresh();
        await renderGoals();
      });

      const editBtn = el('button', 'btn btn-ghost btn-xs', 'Edit');
      editBtn.type = 'button';
      editBtn.addEventListener('click', () => openGoalModal(goal, milestones));

      const delBtn = el('button', 'btn btn-ghost btn-xs', 'Delete');
      delBtn.type = 'button';
      delBtn.addEventListener('click', async () => {
        for (const m of milestones) await DB.deleteRecord('milestones', m.id);
        await DB.deleteRecord('goals', goal.id);
        await recalculateScoreAndRefresh();
        await renderGoals();
      });

      footer.append(completeBtn, el('div', 'btn-row'));
      footer.lastChild.append(editBtn, delBtn);

      card.append(header, meta, barTrack, nextAction, msToggle, msWrap, footer);
      container.appendChild(card);
    });
  }

  async function syncGoalProgress(goalId) {
    const goal = await DB.getRecord('goals', goalId);
    if (!goal) return;
    const ms = await DB.getByIndex('milestones', 'goalId', goalId);
    if (ms.length > 0) {
      const done = ms.filter((m) => m.completed).length;
      goal.progress = Math.round((done / ms.length) * 100);
      goal.completed = goal.progress === 100;
      if (goal.completed) playSfx('goal');
    }
    await DB.putRecord('goals', goal);
    await recalculateScoreAndRefresh();
    await renderGoals();
  }

  function addMilestoneInputRow(val = '', id = '') {
    const wrap = $('goal-milestones-inputs');
    const row = el('div', 'input-with-btn');
    const input = document.createElement('input');
    input.type = 'text';
    input.className = 'input-field input-sm milestone-title-input';
    input.placeholder = 'Milestone title';
    input.value = val;
    input.dataset.milestoneId = id;

    const rm = el('button', 'btn btn-ghost btn-xs', '✕');
    rm.type = 'button';
    rm.addEventListener('click', () => row.remove());

    row.append(input, rm);
    wrap.appendChild(row);
  }

  function openGoalModal(goal = null, milestones = []) {
    populateLifeAreaSelects();
    $('goal-modal-title').textContent = goal ? 'Edit Goal' : 'Add Annual Goal';
    $('goal-id').value = goal ? goal.id : '';
    $('goal-title').value = goal ? goal.title : '';
    $('goal-description').value = goal ? (goal.description || '') : '';
    $('goal-category').value = goal ? (goal.category || 'Personal Growth') : 'Personal Growth';
    $('goal-target-date').value = goal ? (goal.targetDate || '2027-12-31') : '2027-12-31';
    $('goal-priority').value = goal ? (goal.priority || 'high') : 'high';
    $('goal-next-action').value = goal ? (goal.nextAction || '') : '';
    $('goal-notes').value = goal ? (goal.notes || '') : '';

    $('goal-milestones-inputs').innerHTML = '';
    if (milestones.length > 0) {
      milestones.forEach((m) => addMilestoneInputRow(m.title, m.id));
    } else {
      for (let i = 0; i < 4; i++) addMilestoneInputRow('', '');
    }
    openModal('goal-modal');
  }

  async function saveGoalFromForm(e) {
    e.preventDefault();
    const id = $('goal-id').value || DB.generateId('goal');
    const existing = $('goal-id').value ? await DB.getRecord('goals', id) : null;
    const targetDate = $('goal-target-date').value || '2027-12-31';

    const oldMs = await DB.getByIndex('milestones', 'goalId', id);
    const oldMsMap = new Map(oldMs.map((m) => [m.id, m]));

    const inputs = Array.from(document.querySelectorAll('.milestone-title-input'));
    const keptIds = new Set();
    let order = 1;
    let doneCount = 0;
    let totalMs = 0;

    for (const inp of inputs) {
      const title = inp.value.trim();
      if (!title) continue;
      const msId = inp.dataset.milestoneId || DB.generateId('ms');
      const prev = oldMsMap.get(msId);
      const completed = prev ? Boolean(prev.completed) : false;
      if (completed) doneCount++;
      totalMs++;
      keptIds.add(msId);
      await DB.putRecord('milestones', {
        id: msId,
        goalId: id,
        title,
        completed,
        order: order++
      });
    }

    for (const old of oldMs) {
      if (!keptIds.has(old.id)) {
        await DB.deleteRecord('milestones', old.id);
      }
    }

    const progress = totalMs > 0 ? Math.round((doneCount / totalMs) * 100) : (existing ? existing.progress : 0);

    await DB.putRecord('goals', {
      id,
      title: $('goal-title').value.trim(),
      description: $('goal-description').value.trim(),
      category: $('goal-category').value,
      year: targetDate.slice(0, 4),
      targetDate,
      priority: $('goal-priority').value,
      nextAction: $('goal-next-action').value.trim(),
      notes: $('goal-notes').value.trim(),
      progress,
      completed: progress === 100,
      createdAt: existing ? existing.createdAt : new Date().toISOString()
    });

    closeModal('goal-modal');
    await recalculateScoreAndRefresh();
    if (state.currentView === 'goals') await renderGoals();
    showToast('Goal saved.');
  }

  // =========================================================
  // HABIT TRACKER
  // =========================================================
  function isHabitScheduledOnDay(habit, dow) {
    if (!habit.frequency || habit.frequency === 'daily') return true;
    if (Array.isArray(habit.days) && habit.days.length > 0) {
      return habit.days.includes(dow);
    }
    return true;
  }

  function isWorkoutScheduledToday(dow) {
    return state.profile && Array.isArray(state.profile.workoutDays) && state.profile.workoutDays.includes(dow);
  }

  async function computeHabitStreak(habit, todayKey) {
    const logs = await DB.getByIndex('habitLogs', 'habitId', habit.id);
    const doneDates = new Set(logs.filter((l) => l.completed).map((l) => l.date));
    let streak = 0;
    let cursor = todayKey;

    for (let i = 0; i < 365; i++) {
      const dow = DB.parseDateKey(cursor).getDay();
      if (isHabitScheduledOnDay(habit, dow)) {
        if (doneDates.has(cursor)) {
          streak++;
        } else if (i === 0) {
          // Today not yet completed doesn't erase yesterday's streak
        } else {
          break;
        }
      }
      cursor = DB.shiftDateKey(cursor, -1);
    }
    return streak;
  }

  async function renderHabits() {
    const todayKey = getTodayKey();
    const todayDow = DB.parseDateKey(todayKey).getDay();
    const allHabits = await DB.getAllRecords('habits');
    const visibleHabits = allHabits.filter((h) => (state.showArchivedHabits ? h.archived : !h.archived));
    const logsToday = await DB.getByIndex('habitLogs', 'date', todayKey);
    const doneSet = new Set(logsToday.filter((l) => l.completed).map((l) => l.habitId));

    const scheduledCount = visibleHabits.filter((h) => !h.archived && isHabitScheduledOnDay(h, todayDow)).length;
    const completedCount = visibleHabits.filter((h) => !h.archived && isHabitScheduledOnDay(h, todayDow) && doneSet.has(h.id)).length;
    $('habits-completion-pill').textContent = `${completedCount} / ${scheduledCount}`;

    const container = $('habits-list-container');
    container.innerHTML = '';

    if (visibleHabits.length === 0) {
      container.appendChild(el('div', 'empty-state-inline', state.showArchivedHabits ? 'No archived habits.' : 'No active habits yet. Add one to begin building consistency.'));
    } else {
      for (const habit of visibleHabits) {
        const done = doneSet.has(habit.id);
        const streak = await computeHabitStreak(habit, todayKey);
        const scheduled = isHabitScheduledOnDay(habit, todayDow);

        const row = el('div', `task-item ${done ? 'completed' : ''}`);
        const chk = el('button', 'task-check-btn', done ? '✓' : '');
        chk.type = 'button';
        chk.style.borderColor = habit.color || 'var(--accent)';
        chk.addEventListener('click', () => toggleHabitForDate(habit.id, todayKey));

        const main = el('div', 'task-main');
        main.appendChild(el('div', 'task-title-text', habit.title));
        const meta = el('div', 'task-meta');
        meta.appendChild(el('span', 'pill pill-accent', `🔥 ${streak} streak`));
        meta.appendChild(el('span', 'pill', habit.frequency || 'daily'));
        if (!scheduled) meta.appendChild(el('span', 'pill', 'Off-schedule today'));
        main.appendChild(meta);

        const actions = el('div', 'task-actions');
        const editBtn = el('button', 'btn btn-ghost btn-xs', '✎');
        editBtn.type = 'button';
        editBtn.addEventListener('click', () => openHabitModal(habit));

        const archBtn = el('button', 'btn btn-ghost btn-xs', habit.archived ? 'Restore' : 'Archive');
        archBtn.type = 'button';
        archBtn.addEventListener('click', async () => {
          habit.archived = !habit.archived;
          await DB.putRecord('habits', habit);
          await renderHabits();
        });

        const delBtn = el('button', 'btn btn-ghost btn-xs', '🗑');
        delBtn.type = 'button';
        delBtn.addEventListener('click', async () => {
          await DB.deleteRecord('habits', habit.id);
          await recalculateScoreAndRefresh();
          await renderHabits();
        });

        actions.append(editBtn, archBtn, delBtn);
        row.append(chk, main, actions);
        container.appendChild(row);
      }
    }

    // Heatmap dropdown & render
    const sel = $('habit-heatmap-select');
    const prevSel = sel.value || 'all';
    sel.innerHTML = '<option value="all">All Habits Combined</option>';
    allHabits.filter((h) => !h.archived).forEach((h) => {
      const opt = el('option', '', h.title);
      opt.value = h.id;
      sel.appendChild(opt);
    });
    sel.value = prevSel;

    await renderHabitHeatmap(sel.value);
  }

  async function renderHabitHeatmap(filterHabitId = 'all') {
    const container = $('habit-heatmap-container');
    container.innerHTML = '';

    const [allLogs, scores] = await Promise.all([
      DB.getAllRecords('habitLogs'),
      DB.getAllRecords('dailyScores')
    ]);

    const scoreMap = new Map(scores.map((s) => [s.date, s.score]));
    const habitDayCounts = {};
    allLogs.forEach((l) => {
      if (!l.completed) return;
      if (filterHabitId !== 'all' && l.habitId !== filterHabitId) return;
      habitDayCounts[l.date] = (habitDayCounts[l.date] || 0) + 1;
    });

    const grid = el('div', 'heatmap-grid');
    const year = 2027;
    let cursor = `${year}-01-01`;
    const endKey = `${year}-12-31`;

    while (cursor <= endKey) {
      const count = habitDayCounts[cursor] || 0;
      const dayScore = scoreMap.get(cursor) || 0;
      const cell = el('div', 'heatmap-cell');
      cell.title = `${cursor}: ${count} habit(s) · Score ${dayScore}`;
      if (count > 0) {
        const intensity = Math.min(1, 0.3 + (filterHabitId === 'all' ? dayScore / 100 : 0.7));
        cell.style.background = 'var(--accent)';
        cell.style.opacity = String(intensity);
      }
      grid.appendChild(cell);
      cursor = DB.shiftDateKey(cursor, 1);
    }

    container.appendChild(grid);
  }

  async function toggleHabitForDate(habitId, dateKey) {
    const logs = await DB.getByIndex('habitLogs', 'habitDate', [habitId, dateKey]);
    if (logs.length > 0) {
      const rec = logs[0];
      rec.completed = !rec.completed;
      await DB.putRecord('habitLogs', rec);
      if (rec.completed) playSfx('habit');
    } else {
      await DB.putRecord('habitLogs', {
        id: DB.generateId('hlog'),
        habitId,
        date: dateKey,
        completed: true,
        timestamp: new Date().toISOString()
      });
      playSfx('habit');
    }

    await recalculateScoreAndRefresh();
    if (state.currentView === 'habits') await renderHabits();
  }

  function openHabitModal(habit = null) {
    $('habit-modal-title').textContent = habit ? 'Edit Habit' : 'Add Habit';
    $('habit-id').value = habit ? habit.id : '';
    $('habit-title').value = habit ? habit.title : '';
    $('habit-frequency').value = habit ? (habit.frequency || 'daily') : 'daily';
    $('habit-color').value = habit ? (habit.color || '#00D4FF') : '#00D4FF';
    $('habit-reminder-time').value = habit ? (habit.reminderTime || '') : '';

    const showCustom = $('habit-frequency').value !== 'daily';
    $('habit-custom-days-wrap').classList.toggle('hidden', !showCustom);
    const days = habit && Array.isArray(habit.days) ? habit.days : [1, 2, 3, 4, 5];
    document.querySelectorAll('input[name="habitDays"]').forEach((cb) => {
      cb.checked = days.includes(Number(cb.value));
    });
    openModal('habit-modal');
  }

  async function saveHabitFromForm(e) {
    e.preventDefault();
    const id = $('habit-id').value || DB.generateId('habit');
    const existing = $('habit-id').value ? await DB.getRecord('habits', id) : null;
    const freq = $('habit-frequency').value;
    const days = freq === 'daily'
      ? [0, 1, 2, 3, 4, 5, 6]
      : Array.from(document.querySelectorAll('input[name="habitDays"]:checked')).map((cb) => Number(cb.value));

    await DB.putRecord('habits', {
      id,
      title: $('habit-title').value.trim(),
      frequency: freq,
      days,
      color: $('habit-color').value || '#00D4FF',
      reminderTime: $('habit-reminder-time').value,
      archived: existing ? Boolean(existing.archived) : false,
      createdAt: existing ? existing.createdAt : new Date().toISOString()
    });

    closeModal('habit-modal');
    await recalculateScoreAndRefresh();
    if (state.currentView === 'habits') await renderHabits();
    showToast('Habit saved.');
  }

  // =========================================================
  // PROFILE & SETTINGS VIEWS
  // =========================================================
  function populateTimeZoneSelect() {
    const sel = $('profile-timezone');
    if (!sel || sel.options.length > 0) return;
    let zones = ['UTC', 'Asia/Kolkata', 'America/New_York', 'America/Los_Angeles', 'Europe/London', 'Europe/Paris', 'Asia/Tokyo', 'Australia/Sydney'];
    if (typeof Intl.supportedValuesOf === 'function') {
      try {
        zones = Intl.supportedValuesOf('timeZone');
      } catch (_) { /* fallback */ }
    }
    zones.forEach((z) => {
      const opt = el('option', '', z);
      opt.value = z;
      sel.appendChild(opt);
    });
  }

  function renderProfileView() {
    populateTimeZoneSelect();
    const p = state.profile;
    $('profile-card-name').textContent = p.displayName || 'Explorer';
    $('profile-card-motto').textContent = p.motto || 'Design Your Days. Master Your Life.';
    $('profile-display-name').value = p.displayName || '';
    $('profile-motto').value = p.motto || '';
    $('profile-dob').value = p.dob || '';
    $('profile-timezone').value = p.timeZone || DB.getSystemTimeZone();
    $('profile-language').value = p.language || 'en';
    $('profile-wake-time').value = p.wakeTime || '06:30';
    $('profile-plan-time').value = p.planTime || '08:00';
    $('profile-week-start').value = String(p.weekStart ?? 1);
  }

  function renderSettingsView() {
    const s = state.settings;
    $('settings-theme-select').value = s.theme || 'midnight-obsidian';
    $('custom-theme-controls').classList.toggle('hidden', s.theme !== 'custom');
    if (s.customTheme) {
      $('custom-bg-color').value = s.customTheme.bg || '#080B12';
      $('custom-surface-color').value = s.customTheme.surface || '#151A25';
      $('custom-accent-color').value = s.customTheme.accent || '#00D4FF';
      $('custom-text-color').value = s.customTheme.text || '#FFFFFF';
    }
    $('settings-atmosphere-select').value = s.atmosphere || 'minimalist-dark';
    $('settings-reduced-motion').checked = Boolean(s.reducedMotion);

    const w = s.scoreWeights;
    ['habits', 'priorities', 'health', 'goals', 'reflection'].forEach((k) => {
      $(`weight-en-${k}`).checked = w[k].enabled;
      $(`weight-val-${k}`).value = w[k].weight;
    });

    // Life Areas chips
    const chips = $('life-areas-chips');
    chips.innerHTML = '';
    (s.lifeAreas || []).forEach((area) => {
      const chip = el('span', 'pill', area);
      const rm = el('button', 'btn btn-ghost btn-xs', '×');
      rm.type = 'button';
      rm.setAttribute('aria-label', `Remove ${area}`);
      rm.addEventListener('click', async () => {
        s.lifeAreas = s.lifeAreas.filter((a) => a !== area);
        await DB.putRecord('settings', s);
        renderSettingsView();
      });
      chip.appendChild(rm);
      chips.appendChild(chip);
    });

    // Reminders
    document.querySelectorAll('#reminder-config-list input[data-rem]').forEach((cb) => {
      cb.checked = Boolean(s.reminders[cb.dataset.rem]);
    });
  }

  // =========================================================
  // GLOBAL COMMAND CENTRE & QUICK ACTIONS
  // =========================================================
  function triggerQuickAction(action) {
    closeAllModals();
    switch (action) {
      case 'add-task':
        openTaskModal();
        break;
      case 'add-habit':
        openHabitModal();
        break;
      case 'add-goal':
        openGoalModal();
        break;
      case 'add-workout':
        navigateTo('health');
        setTimeout(() => $('btn-open-workout-modal').click(), 120);
        break;
      case 'add-journal':
        navigateTo('journal');
        setTimeout(() => $('btn-new-journal').click(), 120);
        break;
      case 'open-calendar':
        navigateTo('calendar');
        break;
      case 'start-focus':
        navigateTo('focus');
        break;
      case 'log-water':
        if (global.LifeOSHealth) global.LifeOSHealth.incrementWater(1);
        break;
      default:
        break;
    }
  }

  async function handleGlobalSearch(query) {
    const resultsWrap = $('global-search-results');
    resultsWrap.innerHTML = '';
    if (!query.trim()) {
      const navList = ['home', 'planner', 'calendar', 'goals', 'habits', 'health', 'insights', 'journal', 'focus', 'profile', 'settings'];
      navList.forEach((v) => {
        const btn = el('button', 'search-result-item');
        btn.type = 'button';
        btn.append(el('strong', '', `Go to ${v.charAt(0).toUpperCase() + v.slice(1)}`), el('span', 'pill', 'Navigation'));
        btn.addEventListener('click', () => {
          closeModal('command-modal');
          navigateTo(v);
        });
        resultsWrap.appendChild(btn);
      });
      return;
    }

    const matches = await DB.searchAll(query);
    if (matches.length === 0) {
      resultsWrap.appendChild(el('p', 'empty-state-inline', 'No matching records found.'));
      return;
    }

    matches.forEach((m) => {
      const btn = el('button', 'search-result-item');
      btn.type = 'button';
      const left = el('div');
      left.append(el('strong', '', m.title), el('div', 'muted-text tiny', m.sub));
      btn.append(left, el('span', 'pill pill-accent', m.type));
      btn.addEventListener('click', () => {
        closeModal('command-modal');
        if (m.view === 'planner' && m.date) state.plannerDate = m.date;
        navigateTo(m.view);
      });
      resultsWrap.appendChild(btn);
    });
  }

  // =========================================================
  // PWA SERVICE WORKER & INSTALLATION GUIDANCE
  // =========================================================
  function initPWA() {
    if ('serviceWorker' in navigator && location.protocol !== 'file:') {
      navigator.serviceWorker.register('./service-worker.js').catch(() => {});
    }

    global.addEventListener('beforeinstallprompt', (e) => {
      e.preventDefault();
      state.deferredInstallPrompt = e;
      if (!state.settings.pwaBannerDismissed) {
        $('pwa-install-banner').classList.remove('hidden');
      }
    });

    const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent);
    const isStandalone = global.matchMedia('(display-mode: standalone)').matches || navigator.standalone;
    if (isIos && !isStandalone && !state.settings.pwaBannerDismissed) {
      $('pwa-install-desc').textContent = 'On iPhone/iPad: tap Share → Add to Home Screen.';
      $('btn-pwa-install').classList.add('hidden');
      $('pwa-install-banner').classList.remove('hidden');
    }
  }

  // =========================================================
  // EVENT WIRING
  // =========================================================
  function bindEvents() {
    // Navigation buttons
    document.querySelectorAll('[data-view]').forEach((btn) => {
      btn.addEventListener('click', () => navigateTo(btn.dataset.view));
    });
    document.querySelectorAll('[data-nav]').forEach((btn) => {
      btn.addEventListener('click', () => navigateTo(btn.dataset.nav));
    });
    $('btn-header-profile').addEventListener('click', () => navigateTo('profile'));
    $('btn-header-settings').addEventListener('click', () => navigateTo('settings'));
    $('btn-header-score-pill').addEventListener('click', () => navigateTo('insights'));
    $('btn-mobile-more').addEventListener('click', () => openModal('mobile-more-sheet'));

    // Modal close buttons & backdrop click
    document.querySelectorAll('[data-close-modal]').forEach((btn) => {
      btn.addEventListener('click', () => closeModal(btn.dataset.closeModal));
    });
    document.querySelectorAll('.modal-backdrop').forEach((bd) => {
      bd.addEventListener('click', (e) => {
        if (e.target === bd) bd.classList.add('hidden');
      });
    });

    // Global Search & Keyboard Shortcuts
    [$('btn-sidebar-command'), $('btn-header-search'), $('btn-more-search')].forEach((btn) => {
      if (btn) {
        btn.addEventListener('click', () => {
          closeModal('mobile-more-sheet');
          openModal('command-modal');
          handleGlobalSearch('');
        });
      }
    });

    $('global-search-input').addEventListener('input', (e) => handleGlobalSearch(e.target.value));

    document.addEventListener('keydown', (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        openModal('command-modal');
        handleGlobalSearch('');
      } else if (e.key === 'Escape') {
        closeAllModals();
      }
    });

    document.querySelectorAll('[data-action]').forEach((btn) => {
      btn.addEventListener('click', () => triggerQuickAction(btn.dataset.action));
    });

    // Onboarding
    $('btn-onboard-next').addEventListener('click', () => {
      if (state.onboardingStep < 6) {
        state.onboardingStep++;
        updateOnboardingUI();
      }
    });
    $('btn-onboard-prev').addEventListener('click', () => {
      if (state.onboardingStep > 1) {
        state.onboardingStep--;
        updateOnboardingUI();
      }
    });
    $('btn-onboard-finish').addEventListener('click', () => completeOnboarding(false));
    $('btn-skip-onboarding').addEventListener('click', () => completeOnboarding(true));
    document.querySelectorAll('input[name="atmosphere"]').forEach((r) => {
      r.addEventListener('change', () => {
        $('onboard-custom-bg-wrap').classList.toggle('hidden', r.value !== 'custom-bg');
      });
    });

    // Dashboard controls
    $('btn-open-briefing').addEventListener('click', openDailyBriefing);
    $('btn-customize-dashboard').addEventListener('click', openDashboardCustomiser);
    $('btn-next-inspiration').addEventListener('click', () => {
      state.inspirationIndex++;
      const todayKey = getTodayKey();
      const dayIndex = DB.parseDateKey(todayKey).getDate();
      $('dash-motivational-quote').textContent = INSPIRATIONS[(dayIndex + state.inspirationIndex) % INSPIRATIONS.length];
    });

    $('btn-save-dash-reflection').addEventListener('click', async () => {
      const text = $('dash-reflection-input').value.trim();
      if (!text) return;
      const todayKey = getTodayKey();
      const existing = (await DB.getByIndex('journalEntries', 'date', todayKey)).filter((j) => j.type === 'reflection');
      const rec = existing[0] || {
        id: DB.generateId('journal'),
        date: todayKey,
        type: 'reflection',
        title: `Daily Reflection · ${todayKey}`,
        tags: ['daily-reflection'],
        createdAt: new Date().toISOString()
      };
      rec.content = text;
      rec.updatedAt = new Date().toISOString();
      await DB.putRecord('journalEntries', rec);
      $('dash-reflection-status').textContent = 'Saved just now';
      await recalculateScoreAndRefresh();
      showToast('Daily reflection saved.');
    });

    // Planner events
    $('planner-date-picker').addEventListener('change', (e) => {
      state.plannerDate = e.target.value || getTodayKey();
      renderPlanner();
    });
    $('btn-planner-today').addEventListener('click', () => {
      state.plannerDate = getTodayKey();
      renderPlanner();
    });
    $('planner-category-filter').addEventListener('change', renderPlanner);
    $('btn-open-task-modal').addEventListener('click', () => openTaskModal());
    $('task-form').addEventListener('submit', saveTaskFromForm);

    // Goal events
    $('goals-year-filter').addEventListener('change', renderGoals);
    $('goals-area-filter').addEventListener('change', renderGoals);
    $('btn-open-goal-modal').addEventListener('click', () => openGoalModal());
    $('btn-add-milestone-field').addEventListener('click', () => addMilestoneInputRow());
    $('goal-form').addEventListener('submit', saveGoalFromForm);

    // Habit events
    $('btn-open-habit-modal').addEventListener('click', () => openHabitModal());
    $('btn-toggle-archived-habits').addEventListener('click', () => {
      state.showArchivedHabits = !state.showArchivedHabits;
      $('btn-toggle-archived-habits').textContent = state.showArchivedHabits ? 'Show Active' : 'Show Archived';
      renderHabits();
    });
    $('habit-frequency').addEventListener('change', (e) => {
      $('habit-custom-days-wrap').classList.toggle('hidden', e.target.value === 'daily');
    });
    $('habit-form').addEventListener('submit', saveHabitFromForm);
    $('habit-heatmap-select').addEventListener('change', (e) => renderHabitHeatmap(e.target.value));

    // Profile events
    $('profile-photo-upload').addEventListener('change', async (e) => {
      const file = e.target.files[0];
      if (!file) return;
      try {
        state.profile.photoBlob = await optimiseImageFile(file, 512, 0.85);
        await DB.putRecord('profile', state.profile);
        applyAppearance();
        showToast('Profile photograph updated.');
      } catch (err) {
        showToast(err.message);
      }
    });
    $('btn-remove-profile-photo').addEventListener('click', async () => {
      state.profile.photoBlob = null;
      await DB.putRecord('profile', state.profile);
      applyAppearance();
      showToast('Profile photograph removed.');
    });
    $('profile-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      state.profile.displayName = $('profile-display-name').value.trim() || 'Explorer';
      state.profile.motto = $('profile-motto').value.trim();
      state.profile.dob = $('profile-dob').value;
      state.profile.timeZone = $('profile-timezone').value;
      state.profile.language = $('profile-language').value;
      state.profile.wakeTime = $('profile-wake-time').value;
      state.profile.planTime = $('profile-plan-time').value;
      state.profile.weekStart = Number($('profile-week-start').value);
      state.profile.updatedAt = new Date().toISOString();
      await DB.putRecord('profile', state.profile);
      applyAppearance();
      renderProfileView();
      showToast('Profile saved.');
    });

    // Settings events
    $('btn-rerun-onboarding').addEventListener('click', () => showOnboarding(1));
    $('settings-theme-select').addEventListener('change', async (e) => {
      state.settings.theme = e.target.value;
      $('custom-theme-controls').classList.toggle('hidden', state.settings.theme !== 'custom');
      await DB.putRecord('settings', state.settings);
      applyAppearance();
    });
    ['custom-bg-color', 'custom-surface-color', 'custom-accent-color', 'custom-text-color'].forEach((id) => {
      $(id).addEventListener('input', async () => {
        state.settings.customTheme = {
          bg: $('custom-bg-color').value,
          surface: $('custom-surface-color').value,
          accent: $('custom-accent-color').value,
          text: $('custom-text-color').value
        };
        await DB.putRecord('settings', state.settings);
        applyAppearance();
      });
    });
    $('settings-atmosphere-select').addEventListener('change', async (e) => {
      state.settings.atmosphere = e.target.value;
      await DB.putRecord('settings', state.settings);
      applyAppearance();
    });
    $('settings-bg-upload').addEventListener('change', async (e) => {
      const file = e.target.files[0];
      if (!file) return;
      try {
        state.settings.customBackgroundBlob = await optimiseImageFile(file, 1440, 0.82);
        state.settings.atmosphere = 'custom-bg';
        $('settings-atmosphere-select').value = 'custom-bg';
        await DB.putRecord('settings', state.settings);
        applyAppearance();
        showToast('Custom background updated.');
      } catch (err) {
        showToast(err.message);
      }
    });
    $('settings-reduced-motion').addEventListener('change', async (e) => {
      state.settings.reducedMotion = e.target.checked;
      await DB.putRecord('settings', state.settings);
      applyAppearance();
    });
    $('score-weights-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      ['habits', 'priorities', 'health', 'goals', 'reflection'].forEach((k) => {
        state.settings.scoreWeights[k] = {
          enabled: $(`weight-en-${k}`).checked,
          weight: Math.max(0, Number($(`weight-val-${k}`).value) || 0)
        };
      });
      await DB.putRecord('settings', state.settings);
      await recalculateScoreAndRefresh();
      showToast('Life Score weights updated.');
    });
    $('btn-add-life-area').addEventListener('click', async () => {
      const val = $('new-life-area-input').value.trim();
      if (!val) return;
      if (!state.settings.lifeAreas.includes(val)) {
        state.settings.lifeAreas.push(val);
        await DB.putRecord('settings', state.settings);
        $('new-life-area-input').value = '';
        renderSettingsView();
        populateLifeAreaSelects();
      }
    });

    // PWA Install Controls
    $('btn-pwa-install').addEventListener('click', async () => {
      if (!state.deferredInstallPrompt) return;
      state.deferredInstallPrompt.prompt();
      await state.deferredInstallPrompt.userChoice;
      state.deferredInstallPrompt = null;
      $('pwa-install-banner').classList.add('hidden');
    });
    $('btn-pwa-guide').addEventListener('click', () => navigateTo('settings'));
    $('btn-pwa-dismiss').addEventListener('click', async () => {
      $('pwa-install-banner').classList.add('hidden');
      state.settings.pwaBannerDismissed = true;
      await DB.putRecord('settings', state.settings);
    });

    // Celebration overlay close
    $('btn-close-celebration').addEventListener('click', () => {
      $('celebration-overlay').classList.add('hidden');
    });
  }

  // =========================================================
  // BOOTSTRAP APPLICATION
  // =========================================================
  async function init() {
    try {
      const { profile, settings } = await DB.ensureInitialSetup();
      state.profile = profile;
      state.settings = settings;
      state.plannerDate = getTodayKey();

      applyAppearance();
      await handleDailyBoundaryCheck();
      bindEvents();
      initPWA();

      // Initialise sibling modules safely
      if (global.LifeOSAudio) await global.LifeOSAudio.init(state);
      if (global.LifeOSAnalytics) await global.LifeOSAnalytics.init(state);
      if (global.LifeOSCalendar) await global.LifeOSCalendar.init(state);
      if (global.LifeOSHealth) await global.LifeOSHealth.init(state);
      if (global.LifeOSJournal) await global.LifeOSJournal.init(state);
      if (global.LifeOSFocus) await global.LifeOSFocus.init(state);
      if (global.LifeOSBackup) await global.LifeOSBackup.init(state);
      if (global.LifeOSNotifications) await global.LifeOSNotifications.init(state);

      await renderDashboard();

      // Clock tick (paused when document is hidden)
      state.clockTimer = setInterval(() => {
        if (!document.hidden) {
          updateHeaderClock();
          handleDailyBoundaryCheck();
        }
      }, 30000);

      document.addEventListener('visibilitychange', () => {
        if (!document.hidden) {
          updateHeaderClock();
          handleDailyBoundaryCheck();
        }
      });

      if (!settings.onboardingCompleted) {
        showOnboarding(1);
      }
    } catch (err) {
      showToast(`Startup issue: ${err.message}`);
    } finally {
      const splash = $('splash-screen');
      if (splash) {
        setTimeout(() => splash.classList.add('fade-out'), 350);
      }
    }
  }

  global.LifeOSApp = {
    state,
    navigateTo,
    showToast,
    openModal,
    closeModal,
    getTodayKey,
    recalculateScoreAndRefresh,
    renderDashboard,
    renderPlanner,
    renderGoals,
    renderHabits,
    applyAppearance,
    isHabitScheduledOnDay,
    isWorkoutScheduledToday
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})(window);
