/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB = global.LifeOSDB;

  const MONTHS = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];

  const WEEKDAYS_SUN = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  const WEEKDAYS_MON = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

  const calState = {
    appState: null,
    viewMode: '3d', // '3d' | 'month' | 'week' | 'day' | 'year'
    flatMode: false,
    year: 2027,
    month: 0, // 0..11
    selectedDate: null,
    touchStartX: 0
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

  function getScoreLevelClass(score) {
    const s = Number(score) || 0;
    if (s >= 100) return 'level-5';
    if (s >= 75) return 'level-4';
    if (s >= 50) return 'level-3';
    if (s >= 25) return 'level-2';
    if (s >= 1) return 'level-1';
    return 'level-0';
  }

  function formatDateKey(y, mZero, d) {
    return `${y}-${String(mZero + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
  }

  function getDaysInMonth(year, monthZero) {
    return new Date(year, monthZero + 1, 0).getDate();
  }

  function playNavSfx() {
    if (global.LifeOSAudio && typeof global.LifeOSAudio.playEffect === 'function') {
      global.LifeOSAudio.playEffect('calendar');
    }
  }

  function isReducedMotion() {
    const appS = calState.appState && calState.appState.settings;
    return calState.flatMode || (appS && appS.reducedMotion) || global.matchMedia('(prefers-reduced-motion: reduce)').matches;
  }

  async function init(appState) {
    calState.appState = appState;
    const todayKey = global.LifeOSApp.getTodayKey();
    const todayParts = todayKey.split('-').map(Number);

    // Default to 2027 primary view if currently in 2026, or sync to today's year/month if >= 2027
    if (todayParts[0] >= 2027) {
      calState.year = todayParts[0];
      calState.month = todayParts[1] - 1;
      calState.selectedDate = todayKey;
    } else {
      calState.year = 2027;
      calState.month = 0;
      calState.selectedDate = todayKey;
    }

    bindEvents();
  }

  function bindEvents() {
    document.querySelectorAll('[data-cal-view]').forEach((btn) => {
      btn.addEventListener('click', () => {
        calState.viewMode = btn.dataset.calView;
        document.querySelectorAll('[data-cal-view]').forEach((b) => {
          const active = b === btn;
          b.classList.toggle('active', active);
          b.setAttribute('aria-selected', active ? 'true' : 'false');
        });
        playNavSfx();
        render();
      });
    });

    $('cal-flat-mode-toggle').addEventListener('change', (e) => {
      calState.flatMode = e.target.checked;
      $('calendar-stage-container').classList.toggle('cal-flat-mode', calState.flatMode);
      $('calendar-3d-stage').style.transform = '';
      render();
    });

    $('btn-cal-prev').addEventListener('click', () => shiftPeriod(-1));
    $('btn-cal-next').addEventListener('click', () => shiftPeriod(1));

    $('cal-year-select').addEventListener('change', (e) => {
      calState.year = Number(e.target.value) || 2027;
      playNavSfx();
      render();
    });

    $('btn-cal-today').addEventListener('click', () => {
      const todayKey = global.LifeOSApp.getTodayKey();
      const [y, m] = todayKey.split('-').map(Number);
      calState.year = y;
      calState.month = m - 1;
      calState.selectedDate = todayKey;
      ensureYearOption(y);
      playNavSfx();
      render();
    });

    $('btn-add-cal-event').addEventListener('click', () => openEventModal());
    $('event-form').addEventListener('submit', saveEventFromForm);

    // Interactive subtle 3D tilt on desktop pointer
    const stageContainer = $('calendar-stage-container');
    const stage = $('calendar-3d-stage');

    stageContainer.addEventListener('mousemove', (e) => {
      if (isReducedMotion() || calState.viewMode !== '3d') {
        stage.style.transform = '';
        return;
      }
      const rect = stageContainer.getBoundingClientRect();
      const nx = ((e.clientX - rect.left) / rect.width - 0.5) * 2;
      const ny = ((e.clientY - rect.top) / rect.height - 0.5) * 2;
      const rx = (-ny * 6).toFixed(2);
      const ry = (nx * 8).toFixed(2);
      stage.style.transform = `rotateX(${rx}deg) rotateY(${ry}deg)`;
    });

    stageContainer.addEventListener('mouseleave', () => {
      stage.style.transform = '';
    });

    // Touch swipe navigation on mobile
    stageContainer.addEventListener('touchstart', (e) => {
      if (e.touches && e.touches[0]) {
        calState.touchStartX = e.touches[0].clientX;
      }
    }, { passive: true });

    stageContainer.addEventListener('touchend', (e) => {
      if (!e.changedTouches || !e.changedTouches[0]) return;
      const dx = e.changedTouches[0].clientX - calState.touchStartX;
      if (Math.abs(dx) > 55) {
        shiftPeriod(dx < 0 ? 1 : -1);
      }
    }, { passive: true });
  }

  function ensureYearOption(y) {
    const sel = $('cal-year-select');
    if (!sel) return;
    if (!Array.from(sel.options).some((o) => Number(o.value) === y)) {
      const opt = el('option', '', String(y));
      opt.value = String(y);
      sel.appendChild(opt);
    }
    sel.value = String(y);
  }

  function shiftPeriod(dir) {
    if (calState.viewMode === 'year') {
      calState.year += dir;
    } else if (calState.viewMode === 'day') {
      const nextKey = DB.shiftDateKey(calState.selectedDate || global.LifeOSApp.getTodayKey(), dir);
      calState.selectedDate = nextKey;
      const [y, m] = nextKey.split('-').map(Number);
      calState.year = y;
      calState.month = m - 1;
    } else if (calState.viewMode === 'week') {
      const nextKey = DB.shiftDateKey(calState.selectedDate || formatDateKey(calState.year, calState.month, 1), dir * 7);
      calState.selectedDate = nextKey;
      const [y, m] = nextKey.split('-').map(Number);
      calState.year = y;
      calState.month = m - 1;
    } else {
      calState.month += dir;
      if (calState.month < 0) {
        calState.month = 11;
        calState.year -= 1;
      } else if (calState.month > 11) {
        calState.month = 0;
        calState.year += 1;
      }
    }
    ensureYearOption(calState.year);
    playNavSfx();
    render();
  }

  async function render() {
    ensureYearOption(calState.year);
    $('calendar-stage-container').classList.toggle('cal-flat-mode', calState.flatMode);

    const [scores, events] = await Promise.all([
      DB.getAllRecords('dailyScores'),
      DB.getAllRecords('calendarEvents')
    ]);

    const scoreMap = new Map(scores.map((s) => [s.date, s.score || 0]));
    const eventMap = {};
    events.forEach((ev) => {
      if (!eventMap[ev.date]) eventMap[ev.date] = [];
      eventMap[ev.date].push(ev);
    });

    const stage = $('calendar-3d-stage');
    stage.innerHTML = '';

    if (calState.viewMode === 'year') {
      $('cal-period-label').textContent = `${calState.year} Overview`;
      renderYearView(stage, scoreMap);
    } else if (calState.viewMode === 'week') {
      renderWeekView(stage, scoreMap, eventMap);
    } else if (calState.viewMode === 'day') {
      renderDayView(stage, scoreMap, eventMap);
    } else {
      $('cal-period-label').textContent = `${MONTHS[calState.month]} ${calState.year}`;
      renderMonthGrid(stage, scoreMap, eventMap, calState.viewMode === '3d');
    }

    await renderDateInspector(calState.selectedDate || global.LifeOSApp.getTodayKey());
  }

  function renderMonthGrid(stage, scoreMap, eventMap, is3D) {
    const todayKey = global.LifeOSApp.getTodayKey();
    const weekStart = calState.appState && calState.appState.profile ? Number(calState.appState.profile.weekStart ?? 1) : 1;
    const headers = weekStart === 1 ? WEEKDAYS_MON : WEEKDAYS_SUN;

    const grid = el('div', is3D ? 'calendar-grid-3d' : 'calendar-grid-3d');
    if (!is3D) grid.style.transform = 'none';

    headers.forEach((h) => {
      grid.appendChild(el('div', 'cal-weekday-head', h));
    });

    const firstDow = new Date(calState.year, calState.month, 1).getDay(); // 0=Sun..6=Sat
    const leadingEmpty = weekStart === 1 ? (firstDow === 0 ? 6 : firstDow - 1) : firstDow;
    const daysCount = getDaysInMonth(calState.year, calState.month);

    for (let i = 0; i < leadingEmpty; i++) {
      const spacer = el('div', 'cal-tile');
      spacer.style.opacity = '0.22';
      spacer.style.pointerEvents = 'none';
      grid.appendChild(spacer);
    }

    for (let day = 1; day <= daysCount; day++) {
      const dateKey = formatDateKey(calState.year, calState.month, day);
      const score = scoreMap.get(dateKey) || 0;
      const dayEvents = eventMap[dateKey] || [];
      const levelClass = getScoreLevelClass(score);

      const classes = ['cal-tile', levelClass];
      if (dateKey === todayKey) classes.push('today');
      if (dateKey === calState.selectedDate) classes.push('selected');

      const tile = el('button', classes.join(' '));
      tile.type = 'button';
      tile.setAttribute('aria-label', `${dateKey}, Life Score ${score}${dayEvents.length ? `, ${dayEvents.length} events` : ''}`);

      if (is3D && !isReducedMotion()) {
        const zDepth = Math.round((score / 100) * 16);
        tile.style.transform = `translateZ(${zDepth}px)`;
      }

      const topRow = el('div', 'breakdown-row');
      topRow.appendChild(el('span', 'cal-tile-num', String(day)));
      if (dayEvents.length > 0) {
        topRow.appendChild(el('span', '', '•'.repeat(Math.min(3, dayEvents.length))));
      }

      tile.appendChild(topRow);
      tile.appendChild(el('span', 'cal-tile-score', score > 0 ? `${score}` : '—'));

      tile.addEventListener('click', () => selectDate(dateKey));
      grid.appendChild(tile);
    }

    stage.appendChild(grid);
  }

  function renderWeekView(stage, scoreMap, eventMap) {
    const todayKey = global.LifeOSApp.getTodayKey();
    const anchorKey = calState.selectedDate || formatDateKey(calState.year, calState.month, 1);
    const anchorDate = DB.parseDateKey(anchorKey);
    const weekStart = calState.appState && calState.appState.profile ? Number(calState.appState.profile.weekStart ?? 1) : 1;
    const dow = anchorDate.getDay();
    const diffToStart = weekStart === 1 ? (dow === 0 ? -6 : 1 - dow) : -dow;
    const startKey = DB.shiftDateKey(anchorKey, diffToStart);
    const endKey = DB.shiftDateKey(startKey, 6);

    $('cal-period-label').textContent = `${startKey} → ${endKey}`;

    const grid = el('div', 'calendar-grid-3d');
    grid.style.transform = 'none';

    for (let i = 0; i < 7; i++) {
      const dKey = DB.shiftDateKey(startKey, i);
      const dt = DB.parseDateKey(dKey);
      const score = scoreMap.get(dKey) || 0;
      const evs = eventMap[dKey] || [];
      const tile = el('button', `cal-tile ${getScoreLevelClass(score)} ${dKey === todayKey ? 'today' : ''} ${dKey === calState.selectedDate ? 'selected' : ''}`);
      tile.type = 'button';
      tile.style.minHeight = '128px';

      tile.appendChild(el('strong', 'cal-tile-num', `${dt.toLocaleDateString('en', { weekday: 'short' })} ${dt.getDate()}`));
      tile.appendChild(el('span', 'cal-tile-score', `Score: ${score}`));
      if (evs.length > 0) {
        tile.appendChild(el('span', 'muted-text tiny', `${evs.length} event(s)`));
      }
      tile.addEventListener('click', () => selectDate(dKey));
      grid.appendChild(tile);
    }
    stage.appendChild(grid);
  }

  function renderDayView(stage, scoreMap, eventMap) {
    const dKey = calState.selectedDate || global.LifeOSApp.getTodayKey();
    const dt = DB.parseDateKey(dKey);
    $('cal-period-label').textContent = dt.toLocaleDateString('en', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' });

    const score = scoreMap.get(dKey) || 0;
    const evs = eventMap[dKey] || [];

    const card = el('div', `cal-tile ${getScoreLevelClass(score)}`);
    card.style.minHeight = '180px';
    card.style.padding = '1.25rem';
    card.appendChild(el('h3', '', `${dKey} · Life Score ${score}/100`));
    if (evs.length === 0) {
      card.appendChild(el('p', 'muted-text', 'No calendar events scheduled for this date. Use "+ Event" to add one, or inspect tasks and habits on the right.'));
    } else {
      evs.forEach((ev) => {
        card.appendChild(el('div', 'metric-tile', `${ev.time ? ev.time + ' · ' : ''}${ev.title}`));
      });
    }
    stage.appendChild(card);
  }

  function renderYearView(stage, scoreMap) {
    const todayKey = global.LifeOSApp.getTodayKey();
    const wrap = el('div', 'year-months-grid');

    for (let m = 0; m < 12; m++) {
      const box = el('div', 'year-mini-month');
      const heading = el('h3', '', MONTHS[m]);
      heading.style.cursor = 'pointer';
      heading.addEventListener('click', () => {
        calState.month = m;
        calState.viewMode = '3d';
        document.querySelectorAll('[data-cal-view]').forEach((b) => {
          b.classList.toggle('active', b.dataset.calView === '3d');
        });
        render();
      });

      const daysGrid = el('div', 'year-mini-days');
      const firstDow = new Date(calState.year, m, 1).getDay();
      const lead = (firstDow === 0 ? 6 : firstDow - 1);
      for (let i = 0; i < lead; i++) {
        daysGrid.appendChild(el('span', ''));
      }

      const daysCount = getDaysInMonth(calState.year, m);
      for (let d = 1; d <= daysCount; d++) {
        const dKey = formatDateKey(calState.year, m, d);
        const score = scoreMap.get(dKey) || 0;
        const dot = el('button', `year-day-dot ${getScoreLevelClass(score)} ${dKey === todayKey ? 'today' : ''} ${dKey === calState.selectedDate ? 'selected' : ''}`);
        dot.type = 'button';
        dot.title = `${dKey} · Score ${score}`;
        dot.setAttribute('aria-label', `${dKey}, Score ${score}`);
        dot.addEventListener('click', () => selectDate(dKey));
        daysGrid.appendChild(dot);
      }

      box.append(heading, daysGrid);
      wrap.appendChild(box);
    }
    stage.appendChild(wrap);
  }

  async function selectDate(dateKey) {
    calState.selectedDate = dateKey;
    playNavSfx();
    await render();
  }

  async function renderDateInspector(dateKey) {
    $('inspector-date-heading').textContent = dateKey;

    const [scoreRec, tasks, habits, habitLogs, events, hydro, sleep, activity, workouts, mood, journals] = await Promise.all([
      DB.getRecord('dailyScores', dateKey),
      DB.getByIndex('tasks', 'date', dateKey),
      DB.getAllRecords('habits'),
      DB.getByIndex('habitLogs', 'date', dateKey),
      DB.getByIndex('calendarEvents', 'date', dateKey),
      DB.getRecord('hydrationLogs', dateKey),
      DB.getRecord('sleepLogs', dateKey),
      DB.getRecord('activityLogs', dateKey),
      DB.getByIndex('workoutLogs', 'date', dateKey),
      DB.getRecord('moodLogs', dateKey),
      DB.getByIndex('journalEntries', 'date', dateKey)
    ]);

    const score = scoreRec ? scoreRec.score : 0;
    $('inspector-score-badge').textContent = `Score: ${score}`;

    const body = $('inspector-body');
    body.innerHTML = '';

    const openPlannerBtn = el('button', 'btn btn-secondary btn-xs', 'Open Date in Planner →');
    openPlannerBtn.type = 'button';
    openPlannerBtn.addEventListener('click', () => {
      global.LifeOSApp.state.plannerDate = dateKey;
      global.LifeOSApp.navigateTo('planner');
    });
    body.appendChild(openPlannerBtn);

    // Events
    const evTitle = el('h3', 'tiny muted-text', 'Calendar Events');
    evTitle.style.margin = '0.75rem 0 0.35rem';
    body.appendChild(evTitle);
    if (events.length === 0) {
      body.appendChild(el('p', 'muted-text tiny', 'No events saved.'));
    } else {
      events.forEach((ev) => {
        const row = el('div', 'task-item');
        const info = el('div', 'task-main');
        info.appendChild(el('div', 'task-title-text', `${ev.time ? ev.time + ' · ' : ''}${ev.title}`));
        if (ev.notes) info.appendChild(el('div', 'muted-text tiny', ev.notes));
        const acts = el('div', 'task-actions');
        const ed = el('button', 'btn btn-ghost btn-xs', '✎');
        ed.type = 'button';
        ed.addEventListener('click', () => openEventModal(ev));
        const del = el('button', 'btn btn-ghost btn-xs', '🗑');
        del.type = 'button';
        del.addEventListener('click', async () => {
          await DB.deleteRecord('calendarEvents', ev.id);
          render();
        });
        acts.append(ed, del);
        row.append(info, acts);
        body.appendChild(row);
      });
    }

    // Tasks
    const taskTitle = el('h3', 'tiny muted-text', `Tasks (${tasks.filter((t) => t.completed).length}/${tasks.length})`);
    taskTitle.style.margin = '0.75rem 0 0.35rem';
    body.appendChild(taskTitle);
    if (tasks.length === 0) {
      body.appendChild(el('p', 'muted-text tiny', 'No tasks recorded for this day.'));
    } else {
      tasks.forEach((t) => {
        body.appendChild(el('div', 'muted-text tiny', `${t.completed ? '☑' : '☐'} ${t.title}`));
      });
    }

    // Habits
    const habitMap = new Map(habits.map((h) => [h.id, h.title]));
    const doneHabits = habitLogs.filter((l) => l.completed);
    const habTitle = el('h3', 'tiny muted-text', `Habits Completed (${doneHabits.length})`);
    habTitle.style.margin = '0.75rem 0 0.35rem';
    body.appendChild(habTitle);
    if (doneHabits.length === 0) {
      body.appendChild(el('p', 'muted-text tiny', 'None logged.'));
    } else {
      doneHabits.forEach((l) => {
        body.appendChild(el('div', 'muted-text tiny', `✦ ${habitMap.get(l.habitId) || 'Habit'}`));
      });
    }

    // Health & Journal summary
    const healthTitle = el('h3', 'tiny muted-text', 'Health & Wellness');
    healthTitle.style.margin = '0.75rem 0 0.35rem';
    body.appendChild(healthTitle);
    body.appendChild(el('div', 'muted-text tiny', `Water: ${hydro ? hydro.glasses : 0} glasses · Sleep: ${sleep && sleep.durationHours ? sleep.durationHours + 'h' : '—'}`));
    body.appendChild(el('div', 'muted-text tiny', `Workouts: ${workouts.length} · Steps: ${activity ? activity.steps : 0}${mood ? ' · Mood: ' + mood.mood : ''}`));

    if (journals.length > 0) {
      const jTitle = el('h3', 'tiny muted-text', `Journal (${journals.length})`);
      jTitle.style.margin = '0.75rem 0 0.35rem';
      body.appendChild(jTitle);
      journals.forEach((j) => {
        body.appendChild(el('div', 'muted-text tiny', `✎ ${j.title || j.type}: ${(j.content || '').slice(0, 70)}`));
      });
    }
  }

  function openEventModal(ev = null) {
    $('event-modal-title').textContent = ev ? 'Edit Calendar Event' : 'Add Calendar Event';
    $('event-id').value = ev ? ev.id : '';
    $('event-title').value = ev ? ev.title : '';
    $('event-date').value = ev ? ev.date : (calState.selectedDate || global.LifeOSApp.getTodayKey());
    $('event-time').value = ev ? (ev.time || '') : '';
    $('event-notes').value = ev ? (ev.notes || '') : '';
    global.LifeOSApp.openModal('event-modal');
  }

  async function saveEventFromForm(e) {
    e.preventDefault();
    const id = $('event-id').value || DB.generateId('ev');
    const dateKey = $('event-date').value || global.LifeOSApp.getTodayKey();
    await DB.putRecord('calendarEvents', {
      id,
      title: $('event-title').value.trim(),
      date: dateKey,
      time: $('event-time').value,
      notes: $('event-notes').value.trim(),
      updatedAt: new Date().toISOString()
    });
    calState.selectedDate = dateKey;
    global.LifeOSApp.closeModal('event-modal');
    await render();
    global.LifeOSApp.showToast('Calendar event saved.');
  }

  global.LifeOSCalendar = {
    init,
    render,
    selectDate,
    openEventModal
  };
})(window);
