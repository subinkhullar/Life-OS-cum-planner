/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB = global.LifeOSDB;

  const analyticsState = {
    appState: null,
    rangeDays: 7,
    celebratedDates: new Set()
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

  function getCssVar(name, fallback) {
    const val = getComputedStyle(document.documentElement).getPropertyValue(name).trim();
    return val || fallback;
  }

  // =========================================================
  // DETERMINISTIC LIFE SCORE ENGINE
  // =========================================================
  async function calculateAndSaveDailyScore(dateKey) {
    const settings = (analyticsState.appState && analyticsState.appState.settings) || (await DB.getRecord('settings', 'primary'));
    const profile = (analyticsState.appState && analyticsState.appState.profile) || (await DB.getRecord('profile', 'primary'));
    const weights = (settings && settings.scoreWeights) || DB.createDefaultSettings().scoreWeights;

    const dow = DB.parseDateKey(dateKey).getDay();

    const [allHabits, habitLogs, tasks, goals, hydro, sleep, activity, workoutLogs, journals] = await Promise.all([
      DB.getAllRecords('habits'),
      DB.getByIndex('habitLogs', 'date', dateKey),
      DB.getByIndex('tasks', 'date', dateKey),
      DB.getAllRecords('goals'),
      DB.getRecord('hydrationLogs', dateKey),
      DB.getRecord('sleepLogs', dateKey),
      DB.getRecord('activityLogs', dateKey),
      DB.getByIndex('workoutLogs', 'date', dateKey),
      DB.getByIndex('journalEntries', 'date', dateKey)
    ]);

    // 1. Daily Habits
    const scheduledHabits = allHabits.filter((h) => !h.archived && global.LifeOSApp.isHabitScheduledOnDay(h, dow));
    const doneHabitIds = new Set(habitLogs.filter((l) => l.completed).map((l) => l.habitId));
    const habitsCompletedCount = scheduledHabits.filter((h) => doneHabitIds.has(h.id)).length;
    const habitsScheduled = scheduledHabits.length > 0;
    const habitsRatio = habitsScheduled ? habitsCompletedCount / scheduledHabits.length : 0;

    // 2. Daily Priorities (MITs prioritized, fallback to all tasks if no MITs flagged)
    const mits = tasks.filter((t) => t.isMit);
    const priorityPool = mits.length > 0 ? mits : tasks;
    const prioritiesScheduled = priorityPool.length > 0;
    const prioritiesCompletedCount = priorityPool.filter((t) => t.completed).length;
    const prioritiesRatio = prioritiesScheduled ? prioritiesCompletedCount / priorityPool.length : 0;

    // 3. Health Activities (Water, Sleep, Workout if scheduled or logged, Steps if logged)
    const waterTarget = (settings && settings.waterTarget) || 8;
    const waterGlasses = hydro ? Number(hydro.glasses || 0) : 0;
    const hasSleep = Boolean(sleep && Number(sleep.durationHours) > 0);
    const hasSteps = Boolean(activity && (Number(activity.steps) > 0 || Number(activity.minutes) > 0));
    const workoutScheduled = profile && Array.isArray(profile.workoutDays) && profile.workoutDays.includes(dow);
    const hasWorkout = workoutLogs.length > 0;

    const hasAnyHealthAction = waterGlasses > 0 || hasSleep || hasSteps || hasWorkout;
    let healthRatio = 0;
    if (hasAnyHealthAction) {
      const subScores = [Math.min(1, waterGlasses / waterTarget)];
      if (hasSleep) subScores.push(1);
      if (hasSteps) subScores.push(1);
      if (workoutScheduled || hasWorkout) {
        subScores.push(hasWorkout ? 1 : 0);
      }
      healthRatio = subScores.reduce((a, b) => a + b, 0) / subScores.length;
    }

    // 4. Goal Progress
    const goalsExist = goals.length > 0;
    const avgGoalRatio = goalsExist
      ? goals.reduce((acc, g) => acc + (Number(g.progress) || 0), 0) / (goals.length * 100)
      : 0;

    // 5. Daily Reflection
    const hasReflection = journals.some((j) => j.type === 'reflection' && (j.content || '').trim().length > 0);
    const reflectionRatio = hasReflection ? 1 : 0;

    // Genuine user completion check: never award points when zero actions exist
    const anyGenuineActivity =
      habitsCompletedCount > 0 ||
      prioritiesCompletedCount > 0 ||
      hasAnyHealthAction ||
      avgGoalRatio > 0 ||
      hasReflection;

    const componentMeta = {
      habits: { label: 'Daily Habits', ratio: habitsRatio, scheduled: habitsScheduled },
      priorities: { label: 'Daily Priorities', ratio: prioritiesRatio, scheduled: prioritiesScheduled },
      health: { label: 'Health Activities', ratio: healthRatio, scheduled: true },
      goals: { label: 'Goal Progress', ratio: avgGoalRatio, scheduled: goalsExist },
      reflection: { label: 'Daily Reflection', ratio: reflectionRatio, scheduled: true }
    };

    let activeWeightSum = 0;
    Object.keys(componentMeta).forEach((key) => {
      const cfg = weights[key] || { enabled: false, weight: 0 };
      if (cfg.enabled && cfg.weight > 0 && componentMeta[key].scheduled) {
        activeWeightSum += Number(cfg.weight);
      }
    });

    let totalScore = 0;
    const breakdown = {};

    Object.keys(componentMeta).forEach((key) => {
      const cfg = weights[key] || { enabled: false, weight: 0 };
      const isIncluded = cfg.enabled && cfg.weight > 0 && componentMeta[key].scheduled && activeWeightSum > 0;
      const effectiveWeight = isIncluded ? (Number(cfg.weight) / activeWeightSum) * 100 : 0;
      const points = anyGenuineActivity && isIncluded ? componentMeta[key].ratio * effectiveWeight : 0;
      totalScore += points;
      breakdown[key] = {
        label: componentMeta[key].label,
        effectiveWeight: Math.round(effectiveWeight),
        ratio: componentMeta[key].ratio,
        points: Math.round(points)
      };
    });

    const finalScore = anyGenuineActivity ? Math.min(100, Math.max(0, Math.round(totalScore))) : 0;

    const prevRecord = await DB.getRecord('dailyScores', dateKey);
    const prevScore = prevRecord ? prevRecord.score : 0;

    await DB.putRecord('dailyScores', {
      date: dateKey,
      score: finalScore,
      breakdown,
      updatedAt: new Date().toISOString()
    });

    if (finalScore === 100 && prevScore < 100 && !analyticsState.celebratedDates.has(dateKey)) {
      analyticsState.celebratedDates.add(dateKey);
      triggerCelebration();
    }

    return { score: finalScore, breakdown };
  }

  function triggerCelebration() {
    const settings = analyticsState.appState && analyticsState.appState.settings;
    const reduced = (settings && settings.reducedMotion) || global.matchMedia('(prefers-reduced-motion: reduce)').matches;

    const ringWrap = $('life-score-ring-wrap');
    if (ringWrap && !reduced) {
      ringWrap.classList.remove('celebrate');
      void ringWrap.offsetWidth;
      ringWrap.classList.add('celebrate');
    }

    if (global.LifeOSAudio && typeof global.LifeOSAudio.playEffect === 'function') {
      global.LifeOSAudio.playEffect('celebration');
    }

    const overlay = $('celebration-overlay');
    if (overlay) {
      overlay.classList.remove('hidden');
      if (!reduced) {
        runConfettiBurst($('celebration-canvas'));
      }
    }
  }

  function runConfettiBurst(canvas) {
    if (!canvas) return;
    canvas.width = global.innerWidth;
    canvas.height = global.innerHeight;
    const ctx = canvas.getContext('2d');
    const accent = getCssVar('--accent', '#00D4FF');
    const success = getCssVar('--success', '#34C759');
    const warn = getCssVar('--warning', '#FFB340');
    const colors = [accent, success, warn, '#FFFFFF'];

    const particles = Array.from({ length: 70 }, () => ({
      x: canvas.width / 2,
      y: canvas.height / 2,
      vx: (Math.random() - 0.5) * 14,
      vy: (Math.random() - 0.7) * 14,
      size: 4 + Math.random() * 5,
      color: colors[Math.floor(Math.random() * colors.length)],
      life: 1
    }));

    function step() {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      let alive = false;
      particles.forEach((p) => {
        if (p.life <= 0) return;
        alive = true;
        p.x += p.vx;
        p.y += p.vy;
        p.vy += 0.28;
        p.life -= 0.016;
        ctx.globalAlpha = Math.max(0, p.life);
        ctx.fillStyle = p.color;
        ctx.fillRect(p.x, p.y, p.size, p.size);
      });
      ctx.globalAlpha = 1;
      if (alive && !$('celebration-overlay').classList.contains('hidden')) {
        requestAnimationFrame(step);
      } else {
        ctx.clearRect(0, 0, canvas.width, canvas.height);
      }
    }
    requestAnimationFrame(step);
  }

  // =========================================================
  // STREAK CALCULATION (>= 50 SCORE RULE, NO FUTURE PENALTY)
  // =========================================================
  async function calculateLifeScoreStreak(todayKey) {
    const scores = await DB.getAllRecords('dailyScores');
    const map = new Map(scores.map((s) => [s.date, Number(s.score) || 0]));

    let streak = 0;
    const todayScore = map.get(todayKey) || 0;
    let cursor = todayScore >= 50 ? todayKey : DB.shiftDateKey(todayKey, -1);

    for (let i = 0; i < 1000; i++) {
      const sc = map.get(cursor) || 0;
      if (sc >= 50) {
        streak++;
        cursor = DB.shiftDateKey(cursor, -1);
      } else {
        break;
      }
    }
    return streak;
  }

  // =========================================================
  // DASHBOARD WIDGETS & SPARKLINE
  // =========================================================
  async function renderDashboardWidgets(todayKey) {
    const scoreRec = await DB.getRecord('dailyScores', todayKey);
    const score = scoreRec ? scoreRec.score : 0;
    const breakdown = scoreRec ? scoreRec.breakdown : {};

    if ($('header-score-value')) $('header-score-value').textContent = String(score);
    if ($('dashboard-life-score')) $('dashboard-life-score').textContent = String(score);

    const ring = $('life-score-ring-progress');
    if (ring) {
      const circumference = 477.52; // 2 * PI * 76
      const offset = circumference - (score / 100) * circumference;
      ring.style.strokeDashoffset = String(offset);
    }

    const streak = await calculateLifeScoreStreak(todayKey);
    if ($('score-streak-badge')) {
      $('score-streak-badge').textContent = `${streak} Day Streak`;
    }

    const bdWrap = $('life-score-breakdown');
    if (bdWrap) {
      bdWrap.innerHTML = '';
      Object.values(breakdown).forEach((item) => {
        const row = el('div', 'breakdown-row');
        row.appendChild(el('span', '', `${item.label} (${item.effectiveWeight}%)`));
        row.appendChild(el('strong', '', `${item.points} pts`));
        bdWrap.appendChild(row);
      });
    }

    // 7-day sparkline
    const last7Keys = [];
    for (let i = 6; i >= 0; i--) {
      last7Keys.push(DB.shiftDateKey(todayKey, -i));
    }
    const allScores = await DB.getAllRecords('dailyScores');
    const scoreMap = new Map(allScores.map((s) => [s.date, s.score]));
    const vals = last7Keys.map((k) => scoreMap.get(k) || 0);

    drawLineChart($('dash-sparkline-canvas'), last7Keys.map((k) => k.slice(5)), vals, 'Life Score', true);

    const recordedDays = vals.filter((v) => v > 0);
    const avg7 = recordedDays.length > 0 ? Math.round(recordedDays.reduce((a, b) => a + b, 0) / recordedDays.length) : 0;
    const statsEl = $('dash-insights-stats');
    if (statsEl) {
      statsEl.innerHTML = '';
      statsEl.appendChild(el('div', 'breakdown-row', `7-Day Recorded Avg: ${avg7}/100 · Active Streak: ${streak}d`));
    }
  }

  // =========================================================
  // INSIGHTS VIEW, CHARTS, REVIEWS & ACHIEVEMENTS
  // =========================================================
  async function renderInsightsView() {
    const todayKey = global.LifeOSApp.getTodayKey();
    const days = analyticsState.rangeDays;

    const [scores, habits, habitLogs, goals, workoutLogs, focusSessions] = await Promise.all([
      DB.getAllRecords('dailyScores'),
      DB.getAllRecords('habits'),
      DB.getAllRecords('habitLogs'),
      DB.getAllRecords('goals'),
      DB.getAllRecords('workoutLogs'),
      DB.getAllRecords('focusSessions')
    ]);

    const scoreMap = new Map(scores.map((s) => [s.date, s.score || 0]));
    const dateKeys = [];
    for (let i = days - 1; i >= 0; i--) {
      dateKeys.push(DB.shiftDateKey(todayKey, -i));
    }
    const rangeSet = new Set(dateKeys);

    const todayScore = scoreMap.get(todayKey) || 0;
    const weekScores = dateKeys.slice(-7).map((k) => scoreMap.get(k)).filter((v) => v !== undefined);
    const monthScores = dateKeys.slice(-30).map((k) => scoreMap.get(k)).filter((v) => v !== undefined);

    const weeklyAvg = weekScores.length ? Math.round(weekScores.reduce((a, b) => a + b, 0) / weekScores.length) : 0;
    const monthlyAvg = monthScores.length ? Math.round(monthScores.reduce((a, b) => a + b, 0) / monthScores.length) : 0;
    const streak = await calculateLifeScoreStreak(todayKey);

    const activeHabits = habits.filter((h) => !h.archived);
    const habitDoneInRange = habitLogs.filter((l) => l.completed && rangeSet.has(l.date)).length;
    const habitPossible = activeHabits.length * Math.min(days, Math.max(1, scores.length || 1));
    const habitConsistency = habitPossible > 0 ? Math.min(100, Math.round((habitDoneInRange / habitPossible) * 100)) : 0;

    const goalsDone = goals.filter((g) => g.completed).length;
    const workoutsInRange = workoutLogs.filter((w) => rangeSet.has(w.date)).length;
    const focusMinInRange = focusSessions
      .filter((f) => f.mode === 'focus' && rangeSet.has(f.date))
      .reduce((sum, f) => sum + (Number(f.durationMinutes) || 0), 0);

    const kpiGrid = $('insights-kpi-grid');
    kpiGrid.innerHTML = '';
    const kpis = [
      { label: "Today's Score", val: `${todayScore}/100` },
      { label: 'Weekly Avg', val: `${weeklyAvg}/100` },
      { label: 'Monthly Avg', val: `${monthlyAvg}/100` },
      { label: 'Success Streak (≥50)', val: `${streak} days` },
      { label: 'Habit Consistency', val: `${habitConsistency}%` },
      { label: 'Goals Completed', val: `${goalsDone} / ${goals.length}` },
      { label: `Workouts (${days}d)`, val: String(workoutsInRange) },
      { label: `Focus Time (${days}d)`, val: `${focusMinInRange} min` }
    ];
    kpis.forEach((k) => {
      const card = el('div', 'kpi-card');
      card.appendChild(el('span', 'metric-label', k.label));
      card.appendChild(el('strong', 'kpi-value', k.val));
      kpiGrid.appendChild(card);
    });

    // Charts using strictly real stored data
    const recordedInRange = dateKeys.filter((k) => scoreMap.has(k));
    if (recordedInRange.length === 0) {
      drawEmptyChart($('insights-score-chart'), 'No recorded Life Score history yet for this range.');
    } else {
      const labels = dateKeys.map((k) => k.slice(5));
      const values = dateKeys.map((k) => scoreMap.get(k) || 0);
      drawLineChart($('insights-score-chart'), labels, values, 'Life Score', false);
    }

    const habitCounts = dateKeys.map((k) => habitLogs.filter((l) => l.date === k && l.completed).length);
    if (habitCounts.every((c) => c === 0)) {
      drawEmptyChart($('insights-habit-chart'), 'Complete habits to view your real consistency trend.');
    } else {
      drawBarChart($('insights-habit-chart'), dateKeys.map((k) => k.slice(5)), habitCounts);
    }

    await renderAchievements(scores, streak, goalsDone, workoutLogs.length, focusSessions.length);
  }

  function drawEmptyChart(canvas, message) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    ctx.fillStyle = getCssVar('--text-secondary', '#AAB4C5');
    ctx.font = '14px -apple-system, BlinkMacSystemFont, sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(message, canvas.width / 2, canvas.height / 2);
  }

  function drawLineChart(canvas, labels, values, labelTitle, compact) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);

    const pad = compact ? 14 : 32;
    const accent = getCssVar('--accent', '#00D4FF');
    const textSec = getCssVar('--text-secondary', '#AAB4C5');
    const maxVal = 100;

    if (values.every((v) => v === 0)) {
      drawEmptyChart(canvas, compact ? 'No score history yet' : 'Complete activities to plot your real trend.');
      return;
    }

    ctx.strokeStyle = 'rgba(255,255,255,0.08)';
    ctx.lineWidth = 1;
    if (!compact) {
      [0, 50, 100].forEach((tick) => {
        const y = h - pad - ((tick / maxVal) * (h - pad * 2));
        ctx.beginPath();
        ctx.moveTo(pad, y);
        ctx.lineTo(w - pad, y);
        ctx.stroke();
        ctx.fillStyle = textSec;
        ctx.font = '11px sans-serif';
        ctx.textAlign = 'left';
        ctx.fillText(String(tick), 4, y + 4);
      });
    }

    const stepX = values.length > 1 ? (w - pad * 2) / (values.length - 1) : 0;
    ctx.beginPath();
    values.forEach((v, i) => {
      const x = pad + i * stepX;
      const y = h - pad - ((v / maxVal) * (h - pad * 2));
      if (i === 0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    });
    ctx.strokeStyle = accent;
    ctx.lineWidth = 2.5;
    ctx.stroke();

    // Points
    ctx.fillStyle = accent;
    values.forEach((v, i) => {
      if (values.length > 35 && i % Math.ceil(values.length / 20) !== 0) return;
      const x = pad + i * stepX;
      const y = h - pad - ((v / maxVal) * (h - pad * 2));
      ctx.beginPath();
      ctx.arc(x, y, compact ? 2.5 : 3.5, 0, Math.PI * 2);
      ctx.fill();
    });
  }

  function drawBarChart(canvas, labels, values) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);

    const pad = 28;
    const maxVal = Math.max(1, ...values);
    const barSlot = (w - pad * 2) / values.length;
    const barW = Math.max(2, barSlot * 0.65);
    const success = getCssVar('--success', '#34C759');

    ctx.fillStyle = success;
    values.forEach((v, i) => {
      const barH = (v / maxVal) * (h - pad * 2);
      const x = pad + i * barSlot + (barSlot - barW) / 2;
      const y = h - pad - barH;
      ctx.fillRect(x, y, barW, barH);
    });
  }

  async function renderAchievements(scores, streak, goalsDone, totalWorkouts, totalFocus) {
    const grid = $('achievements-grid');
    if (!grid) return;
    grid.innerHTML = '';

    const hasScore50 = scores.some((s) => s.score >= 50);
    const hasScore100 = scores.some((s) => s.score >= 100);

    const badges = [
      { title: 'First Momentum', desc: 'Reach a Life Score of 50+ in a day', unlocked: hasScore50 },
      { title: 'Mastered Day', desc: 'Achieve a perfect 100/100 Life Score', unlocked: hasScore100 },
      { title: '7-Day Consistency', desc: 'Maintain a 7-day streak (≥50 pts)', unlocked: streak >= 7 },
      { title: '30-Day Discipline', desc: 'Maintain a 30-day streak (≥50 pts)', unlocked: streak >= 30 },
      { title: 'Goal Finisher', desc: 'Complete an annual goal', unlocked: goalsDone >= 1 },
      { title: 'Iron Habit', desc: 'Log 5 real workout sessions', unlocked: totalWorkouts >= 5 },
      { title: 'Deep Worker', desc: 'Complete 5 Focus Pomodoro sessions', unlocked: totalFocus >= 5 }
    ];

    badges.forEach((b) => {
      const card = el('div', `achievement-badge ${b.unlocked ? 'unlocked' : ''}`);
      card.appendChild(el('strong', '', `${b.unlocked ? '🏅 ' : '🔒 '}${b.title}`));
      card.appendChild(el('p', 'muted-text tiny', b.desc));
      grid.appendChild(card);
    });
  }

  async function openWeeklyReview() {
    const todayKey = global.LifeOSApp.getTodayKey();
    const keys = [];
    for (let i = 6; i >= 0; i--) keys.push(DB.shiftDateKey(todayKey, -i));
    const keySet = new Set(keys);

    const [tasks, habitLogs, scores, focus, workouts] = await Promise.all([
      DB.getAllRecords('tasks'),
      DB.getAllRecords('habitLogs'),
      DB.getAllRecords('dailyScores'),
      DB.getAllRecords('focusSessions'),
      DB.getAllRecords('workoutLogs')
    ]);

    const doneTasks = tasks.filter((t) => t.completed && keySet.has(t.date)).length;
    const doneHabits = habitLogs.filter((l) => l.completed && keySet.has(l.date)).length;
    const weekScores = scores.filter((s) => keySet.has(s.date)).map((s) => s.score);
    const avg = weekScores.length ? Math.round(weekScores.reduce((a, b) => a + b, 0) / weekScores.length) : 0;
    const focusMin = focus.filter((f) => f.mode === 'focus' && keySet.has(f.date)).reduce((a, b) => a + (b.durationMinutes || 0), 0);
    const wkWorkouts = workouts.filter((w) => keySet.has(w.date)).length;

    $('info-modal-title').textContent = `Weekly Review (${keys[0]} → ${keys[6]})`;
    const body = $('info-modal-body');
    body.innerHTML = '';
    const stack = el('div', 'stack-sm');
    stack.appendChild(el('div', 'metric-tile', `Average Life Score: ${avg}/100 (${weekScores.length} recorded days)`));
    stack.appendChild(el('div', 'metric-tile', `Tasks Completed: ${doneTasks}`));
    stack.appendChild(el('div', 'metric-tile', `Habit Check-Ins: ${doneHabits}`));
    stack.appendChild(el('div', 'metric-tile', `Workouts Logged: ${wkWorkouts}`));
    stack.appendChild(el('div', 'metric-tile', `Deep Focus Time: ${focusMin} minutes`));
    body.appendChild(stack);
    global.LifeOSApp.openModal('info-modal');
  }

  async function openYearlyReview() {
    const year = '2027';
    const [scores, goals, tasks, workouts, journals] = await Promise.all([
      DB.getAllRecords('dailyScores'),
      DB.getAllRecords('goals'),
      DB.getAllRecords('tasks'),
      DB.getAllRecords('workoutLogs'),
      DB.getAllRecords('journalEntries')
    ]);

    const yScores = scores.filter((s) => s.date.startsWith(year));
    const avg = yScores.length ? Math.round(yScores.reduce((a, b) => a + b.score, 0) / yScores.length) : 0;
    const bestDay = yScores.reduce((best, cur) => (cur.score > (best ? best.score : -1) ? cur : best), null);

    $('info-modal-title').textContent = `${year} Annual Review`;
    const body = $('info-modal-body');
    body.innerHTML = '';
    const stack = el('div', 'stack-sm');
    stack.appendChild(el('div', 'metric-tile', `Recorded Days in ${year}: ${yScores.length} (Average Score: ${avg}/100)`));
    stack.appendChild(el('div', 'metric-tile', `Best Day: ${bestDay ? `${bestDay.date} (${bestDay.score}/100)` : 'No records yet'}`));
    stack.appendChild(el('div', 'metric-tile', `Annual Goals Completed: ${goals.filter((g) => g.completed).length} / ${goals.length}`));
    stack.appendChild(el('div', 'metric-tile', `Tasks Completed (${year}): ${tasks.filter((t) => t.completed && t.date.startsWith(year)).length}`));
    stack.appendChild(el('div', 'metric-tile', `Workouts (${year}): ${workouts.filter((w) => w.date.startsWith(year)).length}`));
    stack.appendChild(el('div', 'metric-tile', `Journal Entries (${year}): ${journals.filter((j) => j.date.startsWith(year)).length}`));
    body.appendChild(stack);
    global.LifeOSApp.openModal('info-modal');
  }

  async function init(appState) {
    analyticsState.appState = appState;

    document.querySelectorAll('[data-insight-range]').forEach((btn) => {
      btn.addEventListener('click', () => {
        analyticsState.rangeDays = Number(btn.dataset.insightRange) || 7;
        document.querySelectorAll('[data-insight-range]').forEach((b) => b.classList.toggle('active', b === btn));
        renderInsightsView();
      });
    });

    if ($('btn-weekly-review')) $('btn-weekly-review').addEventListener('click', openWeeklyReview);
    if ($('btn-yearly-review')) $('btn-yearly-review').addEventListener('click', openYearlyReview);
  }

  global.LifeOSAnalytics = {
    init,
    calculateAndSaveDailyScore,
    calculateLifeScoreStreak,
    renderDashboardWidgets,
    renderInsightsView
  };
})(window);
