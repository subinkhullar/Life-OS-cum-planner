/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB = global.LifeOSDB;

  const healthState = {
    appState: null,
    selectedDate: null,
    trendRange: 7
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

  function getSelectedDate() {
    if (!healthState.selectedDate) {
      healthState.selectedDate = global.LifeOSApp.getTodayKey();
    }
    return healthState.selectedDate;
  }

  function computeSleepHours(bedStr, wakeStr) {
    if (!bedStr || !wakeStr) return 0;
    const [bh, bm] = bedStr.split(':').map(Number);
    const [wh, wm] = wakeStr.split(':').map(Number);
    if (Number.isNaN(bh) || Number.isNaN(wh)) return 0;
    let bedMin = bh * 60 + (bm || 0);
    let wakeMin = wh * 60 + (wm || 0);
    if (wakeMin <= bedMin) wakeMin += 24 * 60;
    return Math.round(((wakeMin - bedMin) / 60) * 10) / 10;
  }

  async function init(appState) {
    healthState.appState = appState;
    healthState.selectedDate = global.LifeOSApp.getTodayKey();
    bindEvents();
  }

  function bindEvents() {
    $('health-date-picker').addEventListener('change', (e) => {
      healthState.selectedDate = e.target.value || global.LifeOSApp.getTodayKey();
      render();
    });

    // Workout controls
    $('btn-open-workout-modal').addEventListener('click', () => openWorkoutModal());
    $('btn-manage-exercises').addEventListener('click', openExerciseManager);
    $('workout-form').addEventListener('submit', saveWorkoutFromForm);

    // Water controls
    $('btn-water-plus').addEventListener('click', () => incrementWater(1));
    $('btn-water-minus').addEventListener('click', () => incrementWater(-1));
    $('btn-water-target').addEventListener('click', openWaterTargetModal);

    // Sleep controls
    ['sleep-bedtime', 'sleep-waketime'].forEach((id) => {
      $(id).addEventListener('change', () => {
        const hrs = computeSleepHours($('sleep-bedtime').value, $('sleep-waketime').value);
        $('sleep-duration-display').textContent = hrs > 0 ? `Duration: ${hrs}h` : 'Duration: —';
      });
    });
    $('sleep-log-form').addEventListener('submit', saveSleepForm);

    // Activity controls
    $('activity-log-form').addEventListener('submit', saveActivityForm);

    // Wellness Mood controls
    $('wellness-mood-form').addEventListener('submit', saveMoodForm);

    // Health trend range buttons
    document.querySelectorAll('[data-health-range]').forEach((btn) => {
      btn.addEventListener('click', () => {
        healthState.trendRange = Number(btn.dataset.healthRange) || 7;
        document.querySelectorAll('[data-health-range]').forEach((b) => b.classList.toggle('active', b === btn));
        renderHealthTrendsChart();
      });
    });
  }

  async function render() {
    const dateKey = getSelectedDate();
    $('health-date-picker').value = dateKey;

    await Promise.all([
      renderWorkouts(dateKey),
      renderWater(dateKey),
      renderSleep(dateKey),
      renderActivity(dateKey),
      renderMood(dateKey),
      renderHealthTrendsChart()
    ]);
  }

  // =========================================================
  // A. WORKOUT TRACKER
  // =========================================================
  async function renderWorkouts(dateKey) {
    const dow = DB.parseDateKey(dateKey).getDay();
    const isScheduled = global.LifeOSApp.isWorkoutScheduledToday(dow);
    const pref = (healthState.appState && healthState.appState.profile && healthState.appState.profile.exercisePreference) || 'Mixed Training';
    $('workout-schedule-banner').textContent = isScheduled
      ? `Scheduled Workout Day · Focus: ${pref}`
      : `Planned Recovery / Rest Day (${pref})`;

    const logs = await DB.getByIndex('workoutLogs', 'date', dateKey);
    const list = $('workout-logs-list');
    list.innerHTML = '';

    if (logs.length === 0) {
      list.appendChild(el('div', 'empty-state-inline', 'No workouts logged for this date.'));
      return;
    }

    logs.forEach((w) => {
      const row = el('div', 'task-item');
      const main = el('div', 'task-main');
      main.appendChild(el('div', 'task-title-text', w.exerciseName));

      const meta = el('div', 'task-meta');
      meta.appendChild(el('span', 'pill pill-accent', `${w.sets} × ${w.reps}`));
      if (Number(w.weightKg) > 0) meta.appendChild(el('span', 'pill', `${w.weightKg} kg`));
      meta.appendChild(el('span', 'pill', `${w.durationMin} min`));
      main.appendChild(meta);
      if (w.notes) main.appendChild(el('p', 'muted-text tiny', w.notes));

      const acts = el('div', 'task-actions');
      const editBtn = el('button', 'btn btn-ghost btn-xs', '✎');
      editBtn.type = 'button';
      editBtn.addEventListener('click', () => openWorkoutModal(w));

      const delBtn = el('button', 'btn btn-ghost btn-xs', '🗑');
      delBtn.type = 'button';
      delBtn.addEventListener('click', async () => {
        await DB.deleteRecord('workoutLogs', w.id);
        await global.LifeOSApp.recalculateScoreAndRefresh();
        await renderWorkouts(dateKey);
      });

      acts.append(editBtn, delBtn);
      row.append(main, acts);
      list.appendChild(row);
    });
  }

  async function populateExerciseSelect(selectedName) {
    const exercises = await DB.getAllRecords('workouts');
    const sel = $('workout-exercise');
    sel.innerHTML = '';
    exercises.forEach((ex) => {
      const opt = el('option', '', `${ex.name} (${ex.category || 'General'})`);
      opt.value = ex.name;
      sel.appendChild(opt);
    });
    if (selectedName) sel.value = selectedName;
  }

  async function openWorkoutModal(log = null) {
    await populateExerciseSelect(log ? log.exerciseName : null);
    $('workout-modal-title').textContent = log ? 'Edit Workout' : 'Log Workout';
    $('workout-id').value = log ? log.id : '';
    $('workout-date').value = log ? log.date : getSelectedDate();
    $('workout-sets').value = log ? log.sets : 3;
    $('workout-reps').value = log ? log.reps : 10;
    $('workout-weight').value = log ? log.weightKg : 0;
    $('workout-duration').value = log ? log.durationMin : 30;
    $('workout-notes').value = log ? (log.notes || '') : '';
    global.LifeOSApp.openModal('workout-modal');
  }

  async function saveWorkoutFromForm(e) {
    e.preventDefault();
    const id = $('workout-id').value || DB.generateId('wk');
    const dateKey = $('workout-date').value || getSelectedDate();
    await DB.putRecord('workoutLogs', {
      id,
      date: dateKey,
      exerciseName: $('workout-exercise').value,
      sets: Math.max(1, Number($('workout-sets').value) || 1),
      reps: Math.max(1, Number($('workout-reps').value) || 1),
      weightKg: Math.max(0, Number($('workout-weight').value) || 0),
      durationMin: Math.max(1, Number($('workout-duration').value) || 15),
      notes: $('workout-notes').value.trim(),
      createdAt: new Date().toISOString()
    });

    global.LifeOSApp.closeModal('workout-modal');
    if (global.LifeOSAudio) global.LifeOSAudio.playEffect('task');
    await global.LifeOSApp.recalculateScoreAndRefresh();
    await renderWorkouts(dateKey);
    global.LifeOSApp.showToast('Workout logged.');
  }

  async function openExerciseManager() {
    $('info-modal-title').textContent = 'Manage Exercise Library';
    const body = $('info-modal-body');

    const draw = async () => {
      body.innerHTML = '';
      const exercises = await DB.getAllRecords('workouts');

      const form = el('form', 'input-with-btn');
      const nameInp = document.createElement('input');
      nameInp.type = 'text';
      nameInp.className = 'input-field input-sm';
      nameInp.placeholder = 'New custom exercise name';
      nameInp.required = true;

      const catInp = document.createElement('input');
      catInp.type = 'text';
      catInp.className = 'input-field input-sm';
      catInp.placeholder = 'Category (e.g., Strength)';

      const addBtn = el('button', 'btn btn-primary btn-sm', 'Add');
      addBtn.type = 'submit';
      form.append(nameInp, catInp, addBtn);

      form.addEventListener('submit', async (e) => {
        e.preventDefault();
        if (!nameInp.value.trim()) return;
        await DB.putRecord('workouts', {
          id: DB.generateId('ex'),
          name: nameInp.value.trim(),
          category: catInp.value.trim() || 'Custom',
          custom: true
        });
        await draw();
      });

      const list = el('div', 'stack-xs');
      list.style.marginTop = '0.85rem';
      exercises.forEach((ex) => {
        const row = el('div', 'task-item');
        row.appendChild(el('span', '', `${ex.name} · ${ex.category || 'General'}`));
        const del = el('button', 'btn btn-ghost btn-xs', 'Delete');
        del.type = 'button';
        del.addEventListener('click', async () => {
          await DB.deleteRecord('workouts', ex.id);
          await draw();
        });
        row.appendChild(del);
        list.appendChild(row);
      });

      body.append(form, list);
    };

    await draw();
    global.LifeOSApp.openModal('info-modal');
  }

  // =========================================================
  // B. WATER TRACKER
  // =========================================================
  async function renderWater(dateKey) {
    const target = (healthState.appState && healthState.appState.settings && healthState.appState.settings.waterTarget) || 8;
    const rec = await DB.getRecord('hydrationLogs', dateKey);
    const glasses = rec ? Number(rec.glasses || 0) : 0;

    const grid = $('water-glasses-grid');
    grid.innerHTML = '';

    const countToShow = Math.max(target, glasses);
    for (let i = 1; i <= countToShow; i++) {
      const btn = el('button', `water-glass-btn ${i <= glasses ? 'filled' : ''}`);
      btn.type = 'button';
      btn.setAttribute('aria-label', `Glass ${i} of ${countToShow}`);
      btn.addEventListener('click', async () => {
        const nextVal = i === glasses ? i - 1 : i;
        await setWaterGlasses(dateKey, nextVal, target);
      });
      grid.appendChild(btn);
    }

    $('water-progress-text').textContent = `${glasses} of ${target} glasses completed`;
  }

  async function setWaterGlasses(dateKey, count, target) {
    const safeCount = Math.max(0, Math.min(30, count));
    await DB.putRecord('hydrationLogs', {
      date: dateKey,
      glasses: safeCount,
      target,
      updatedAt: new Date().toISOString()
    });
    if (global.LifeOSAudio) global.LifeOSAudio.playEffect('click');
    await global.LifeOSApp.recalculateScoreAndRefresh();
    await renderWater(dateKey);
    await renderHealthTrendsChart();
  }

  async function incrementWater(delta) {
    const dateKey = getSelectedDate();
    const target = (healthState.appState && healthState.appState.settings && healthState.appState.settings.waterTarget) || 8;
    const rec = await DB.getRecord('hydrationLogs', dateKey);
    const cur = rec ? Number(rec.glasses || 0) : 0;
    await setWaterGlasses(dateKey, cur + delta, target);
    if (delta > 0) global.LifeOSApp.showToast(`Hydration: ${Math.max(0, cur + delta)} / ${target} glasses`);
  }

  function openWaterTargetModal() {
    $('info-modal-title').textContent = 'Daily Hydration Target';
    const body = $('info-modal-body');
    body.innerHTML = '';

    const form = el('form', 'form-stack');
    const grp = el('div', 'form-group');
    const lbl = el('label', '', 'Target Glasses per Day (default: 8)');
    const inp = document.createElement('input');
    inp.type = 'number';
    inp.className = 'input-field';
    inp.min = '1';
    inp.max = '24';
    inp.value = String((healthState.appState.settings && healthState.appState.settings.waterTarget) || 8);
    grp.append(lbl, inp);

    const save = el('button', 'btn btn-primary btn-sm', 'Save Target');
    save.type = 'submit';
    form.append(grp, save);

    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      healthState.appState.settings.waterTarget = Math.max(1, Math.min(24, Number(inp.value) || 8));
      await DB.putRecord('settings', healthState.appState.settings);
      global.LifeOSApp.closeModal('info-modal');
      await global.LifeOSApp.recalculateScoreAndRefresh();
      await renderWater(getSelectedDate());
    });

    body.appendChild(form);
    global.LifeOSApp.openModal('info-modal');
  }

  // =========================================================
  // C. SLEEP TRACKER
  // =========================================================
  async function renderSleep(dateKey) {
    const rec = await DB.getRecord('sleepLogs', dateKey);
    $('sleep-bedtime').value = rec ? (rec.bedtime || '') : '';
    $('sleep-waketime').value = rec ? (rec.waketime || '') : '';
    $('sleep-quality').value = rec ? (rec.quality || 4) : 4;
    $('sleep-duration-display').textContent = rec && rec.durationHours ? `Duration: ${rec.durationHours}h` : 'Duration: —';

    // Draw 7-day sleep chart from real stored sleepLogs
    const canvas = $('sleep-chart-canvas');
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);

    const keys = [];
    for (let i = 6; i >= 0; i--) keys.push(DB.shiftDateKey(dateKey, -i));
    const logs = await Promise.all(keys.map((k) => DB.getRecord('sleepLogs', k)));
    const vals = logs.map((l) => (l ? Number(l.durationHours || 0) : 0));

    if (vals.every((v) => v === 0)) {
      ctx.fillStyle = getComputedStyle(document.documentElement).getPropertyValue('--text-secondary').trim() || '#AAB4C5';
      ctx.font = '12px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('No sleep records logged in the past 7 days.', w / 2, h / 2);
      return;
    }

    const pad = 18;
    const slot = (w - pad * 2) / vals.length;
    const barW = slot * 0.58;
    const accent = getComputedStyle(document.documentElement).getPropertyValue('--accent').trim() || '#00D4FF';

    vals.forEach((v, idx) => {
      const barH = Math.min(1, v / 10) * (h - pad * 2);
      const x = pad + idx * slot + (slot - barW) / 2;
      const y = h - pad - barH;
      ctx.fillStyle = accent;
      ctx.fillRect(x, y, barW, barH);
    });
  }

  async function saveSleepForm(e) {
    e.preventDefault();
    const dateKey = getSelectedDate();
    const bedtime = $('sleep-bedtime').value;
    const waketime = $('sleep-waketime').value;
    const durationHours = computeSleepHours(bedtime, waketime);
    if (!durationHours) {
      global.LifeOSApp.showToast('Please enter both bedtime and wake time.');
      return;
    }

    await DB.putRecord('sleepLogs', {
      date: dateKey,
      bedtime,
      waketime,
      durationHours,
      quality: Number($('sleep-quality').value) || 4,
      updatedAt: new Date().toISOString()
    });

    await global.LifeOSApp.recalculateScoreAndRefresh();
    await renderSleep(dateKey);
    await renderHealthTrendsChart();
    global.LifeOSApp.showToast(`Sleep saved (${durationHours}h).`);
  }

  // =========================================================
  // D. ACTIVITY & E. WELLNESS JOURNAL
  // =========================================================
  async function renderActivity(dateKey) {
    const rec = await DB.getRecord('activityLogs', dateKey);
    $('activity-steps').value = rec ? (rec.steps || '') : '';
    $('activity-minutes').value = rec ? (rec.minutes || '') : '';
  }

  async function saveActivityForm(e) {
    e.preventDefault();
    const dateKey = getSelectedDate();
    await DB.putRecord('activityLogs', {
      date: dateKey,
      steps: Math.max(0, Number($('activity-steps').value) || 0),
      minutes: Math.max(0, Number($('activity-minutes').value) || 0),
      updatedAt: new Date().toISOString()
    });
    await global.LifeOSApp.recalculateScoreAndRefresh();
    global.LifeOSApp.showToast('Activity logged.');
  }

  async function renderMood(dateKey) {
    const rec = await DB.getRecord('moodLogs', dateKey);
    if (rec) {
      $('wellness-mood').value = rec.mood || 'Calm';
      $('wellness-energy').value = rec.energy || 7;
      $('wellness-stress').value = rec.stress || 3;
      $('wellness-notes').value = rec.notes || '';
    } else {
      $('wellness-notes').value = '';
    }
  }

  async function saveMoodForm(e) {
    e.preventDefault();
    const dateKey = getSelectedDate();
    await DB.putRecord('moodLogs', {
      date: dateKey,
      mood: $('wellness-mood').value,
      energy: Number($('wellness-energy').value) || 7,
      stress: Number($('wellness-stress').value) || 3,
      notes: $('wellness-notes').value.trim(),
      updatedAt: new Date().toISOString()
    });
    global.LifeOSApp.showToast('Wellness check-in saved.');
  }

  // =========================================================
  // F. HEALTH TRENDS ANALYTICS
  // =========================================================
  async function renderHealthTrendsChart() {
    const canvas = $('health-trends-canvas');
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);

    const endKey = getSelectedDate();
    const keys = [];
    for (let i = healthState.trendRange - 1; i >= 0; i--) {
      keys.push(DB.shiftDateKey(endKey, -i));
    }

    const [hydros, sleeps] = await Promise.all([
      Promise.all(keys.map((k) => DB.getRecord('hydrationLogs', k))),
      Promise.all(keys.map((k) => DB.getRecord('sleepLogs', k)))
    ]);

    const waterVals = hydros.map((r) => (r ? Number(r.glasses || 0) : 0));
    const sleepVals = sleeps.map((r) => (r ? Number(r.durationHours || 0) : 0));

    if (waterVals.every((v) => v === 0) && sleepVals.every((v) => v === 0)) {
      ctx.fillStyle = getComputedStyle(document.documentElement).getPropertyValue('--text-secondary').trim() || '#AAB4C5';
      ctx.font = '14px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('Log water or sleep data to view your real health trends.', w / 2, h / 2);
      return;
    }

    const pad = 28;
    const accent = getComputedStyle(document.documentElement).getPropertyValue('--accent').trim() || '#00D4FF';
    const success = getComputedStyle(document.documentElement).getPropertyValue('--success').trim() || '#34C759';
    const maxVal = Math.max(10, ...waterVals, ...sleepVals);
    const stepX = keys.length > 1 ? (w - pad * 2) / (keys.length - 1) : 0;

    const plotSeries = (vals, color) => {
      ctx.beginPath();
      vals.forEach((v, i) => {
        const x = pad + i * stepX;
        const y = h - pad - (v / maxVal) * (h - pad * 2);
        if (i === 0) ctx.moveTo(x, y);
        else ctx.lineTo(x, y);
      });
      ctx.strokeStyle = color;
      ctx.lineWidth = 2.5;
      ctx.stroke();
    };

    plotSeries(waterVals, accent);
    plotSeries(sleepVals, success);

    ctx.font = '11px sans-serif';
    ctx.textAlign = 'left';
    ctx.fillStyle = accent;
    ctx.fillText('● Water (glasses)', pad, 16);
    ctx.fillStyle = success;
    ctx.fillText('● Sleep (hours)', pad + 130, 16);
  }

  global.LifeOSHealth = {
    init,
    render,
    incrementWater
  };
})(window);
