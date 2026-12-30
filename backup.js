/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB = global.LifeOSDB;

  const backupState = {
    appState: null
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

  function downloadTextFile(filename, content, mimeType) {
    const blob = new Blob([content], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  function csvEscape(val) {
    let str = val === null || val === undefined ? '' : String(val);
    if (/^[=+\-@]/.test(str)) {
      str = `'${str}`;
    }
    return `"${str.replace(/"/g, '""')}"`;
  }

  function buildCsv(headers, rows) {
    const lines = [
      `# Life Operating System cum Planner by Subin Khullar 😎 | Copyright ©️ 2026 Subin Khullar. All rights reserved.`,
      headers.map(csvEscape).join(',')
    ];
    rows.forEach((r) => {
      lines.push(r.map(csvEscape).join(','));
    });
    return lines.join('\r\n');
  }

  async function handleExportJson() {
    const payload = await DB.exportAllData();
    const json = JSON.stringify(payload, null, 2);
    const dateStamp = global.LifeOSApp.getTodayKey();
    downloadTextFile(`Subin-LifeOS-Backup-${dateStamp}.json`, json, 'application/json');
    global.LifeOSApp.showToast('JSON backup downloaded.');
  }

  async function handleCopyBackup() {
    const payload = await DB.exportAllData();
    const json = JSON.stringify(payload);
    if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
      try {
        await navigator.clipboard.writeText(json);
        global.LifeOSApp.showToast('Full backup JSON copied to clipboard.');
        return;
      } catch (_) { /* Fallback modal below */ }
    }
    openJsonTextModal('Copy Backup JSON', json, true);
  }

  async function executeImportFromText(jsonText) {
    let parsed;
    try {
      parsed = JSON.parse(jsonText);
    } catch (_) {
      throw new Error('Invalid JSON syntax. Existing data was not modified.');
    }

    const validation = DB.validateBackupPayload(parsed);
    if (!validation.valid) {
      throw new Error(`${validation.error} Existing data was preserved.`);
    }

    const mode = $('import-mode-select').value || 'merge';
    if (mode === 'replace') {
      const ok = global.confirm(
        'Replace mode will permanently erase all current local records before restoring this backup. Continue?'
      );
      if (!ok) return false;
    }

    const result = await DB.importAllData(parsed, mode);

    // Reload fresh profile and settings into app state
    const { profile, settings } = await DB.ensureInitialSetup();
    backupState.appState.profile = profile;
    backupState.appState.settings = settings;
    global.LifeOSApp.applyAppearance();
    await global.LifeOSApp.recalculateScoreAndRefresh();
    global.LifeOSApp.navigateTo('home');
    global.LifeOSApp.showToast(`Backup restored (${result.importedStores} stores updated).`);
    return true;
  }

  function openJsonTextModal(title, initialText, readOnly) {
    $('info-modal-title').textContent = title;
    const body = $('info-modal-body');
    body.innerHTML = '';

    const form = el('form', 'form-stack');
    const ta = document.createElement('textarea');
    ta.className = 'input-field';
    ta.rows = 10;
    ta.value = initialText || '';
    ta.readOnly = Boolean(readOnly);
    ta.placeholder = 'Paste your Life OS JSON backup text here...';
    form.appendChild(ta);

    if (!readOnly) {
      const btn = el('button', 'btn btn-primary btn-sm', 'Validate & Restore Backup');
      btn.type = 'submit';
      form.appendChild(btn);
      form.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
          const done = await executeImportFromText(ta.value);
          if (done) global.LifeOSApp.closeModal('info-modal');
        } catch (err) {
          global.LifeOSApp.showToast(err.message);
        }
      });
    }

    body.appendChild(form);
    global.LifeOSApp.openModal('info-modal');
  }

  async function handlePasteBackup() {
    if (navigator.clipboard && typeof navigator.clipboard.readText === 'function') {
      try {
        const text = await navigator.clipboard.readText();
        if (text && text.trim()) {
          await executeImportFromText(text);
          return;
        }
      } catch (_) { /* Open paste modal */ }
    }
    openJsonTextModal('Paste Backup JSON', '', false);
  }

  async function exportTasksCsv() {
    const tasks = await DB.getAllRecords('tasks');
    const csv = buildCsv(
      ['Date', 'Title', 'Category', 'Priority', 'Top3_MIT', 'DueTime', 'Recurrence', 'Completed', 'Notes'],
      tasks.map((t) => [t.date, t.title, t.category, t.priority, t.isMit, t.dueTime, t.recurrence, t.completed, t.notes])
    );
    downloadTextFile(`Subin-LifeOS-Tasks-${global.LifeOSApp.getTodayKey()}.csv`, csv, 'text/csv;charset=utf-8');
  }

  async function exportScoresCsv() {
    const scores = (await DB.getAllRecords('dailyScores')).sort((a, b) => a.date.localeCompare(b.date));
    const csv = buildCsv(
      ['Date', 'LifeScore', 'UpdatedAt'],
      scores.map((s) => [s.date, s.score, s.updatedAt])
    );
    downloadTextFile(`Subin-LifeOS-Scores-${global.LifeOSApp.getTodayKey()}.csv`, csv, 'text/csv;charset=utf-8');
  }

  async function exportJournalCsv() {
    const entries = (await DB.getAllRecords('journalEntries')).sort((a, b) => (a.date || '').localeCompare(b.date || ''));
    const csv = buildCsv(
      ['Date', 'Type', 'Title', 'Tags', 'Content'],
      entries.map((j) => [j.date, j.type, j.title, Array.isArray(j.tags) ? j.tags.join('; ') : '', j.content])
    );
    downloadTextFile(`Subin-LifeOS-Journal-${global.LifeOSApp.getTodayKey()}.csv`, csv, 'text/csv;charset=utf-8');
  }

  async function exportHealthCsv() {
    const [hydro, sleep, activity, mood, workouts] = await Promise.all([
      DB.getAllRecords('hydrationLogs'),
      DB.getAllRecords('sleepLogs'),
      DB.getAllRecords('activityLogs'),
      DB.getAllRecords('moodLogs'),
      DB.getAllRecords('workoutLogs')
    ]);

    const dates = new Set([
      ...hydro.map((r) => r.date),
      ...sleep.map((r) => r.date),
      ...activity.map((r) => r.date),
      ...mood.map((r) => r.date),
      ...workouts.map((r) => r.date)
    ]);

    const hMap = new Map(hydro.map((r) => [r.date, r]));
    const sMap = new Map(sleep.map((r) => [r.date, r]));
    const aMap = new Map(activity.map((r) => [r.date, r]));
    const mMap = new Map(mood.map((r) => [r.date, r]));

    const rows = Array.from(dates).sort().map((d) => {
      const wCount = workouts.filter((w) => w.date === d).length;
      const hy = hMap.get(d);
      const sl = sMap.get(d);
      const ac = aMap.get(d);
      const mo = mMap.get(d);
      return [
        d,
        hy ? hy.glasses : 0,
        sl ? sl.durationHours : '',
        sl ? sl.quality : '',
        ac ? ac.steps : '',
        ac ? ac.minutes : '',
        wCount,
        mo ? mo.mood : '',
        mo ? mo.energy : '',
        mo ? mo.stress : ''
      ];
    });

    const csv = buildCsv(
      ['Date', 'WaterGlasses', 'SleepHours', 'SleepQuality', 'Steps', 'ActiveMinutes', 'WorkoutsLogged', 'Mood', 'Energy', 'Stress'],
      rows
    );
    downloadTextFile(`Subin-LifeOS-Health-${global.LifeOSApp.getTodayKey()}.csv`, csv, 'text/csv;charset=utf-8');
  }

  async function handleClearAllData() {
    const first = global.confirm('Are you sure you want to permanently erase ALL local Life OS data on this device?');
    if (!first) return;
    const second = global.prompt('Type CLEAR to confirm permanent deletion of all local records:');
    if (second !== 'CLEAR') {
      global.LifeOSApp.showToast('Deletion cancelled. Your data is safe.');
      return;
    }

    const { profile, settings } = await DB.clearAllDatabaseData();
    backupState.appState.profile = profile;
    backupState.appState.settings = settings;
    global.LifeOSApp.applyAppearance();
    await global.LifeOSApp.recalculateScoreAndRefresh();
    global.LifeOSApp.navigateTo('home');
    global.LifeOSApp.showToast('All local data cleared.');
  }

  async function init(appState) {
    backupState.appState = appState;

    $('btn-export-json').addEventListener('click', handleExportJson);
    $('btn-copy-backup').addEventListener('click', handleCopyBackup);
    $('btn-paste-backup').addEventListener('click', handlePasteBackup);

    $('input-import-json').addEventListener('change', async (e) => {
      const file = e.target.files[0];
      if (!file) return;
      try {
        const text = await file.text();
        await executeImportFromText(text);
      } catch (err) {
        global.LifeOSApp.showToast(err.message);
      } finally {
        e.target.value = '';
      }
    });

    $('btn-export-csv-tasks').addEventListener('click', exportTasksCsv);
    $('btn-export-csv-scores').addEventListener('click', exportScoresCsv);
    $('btn-export-csv-journal').addEventListener('click', exportJournalCsv);
    $('btn-export-csv-health').addEventListener('click', exportHealthCsv);
    $('btn-clear-all-data').addEventListener('click', handleClearAllData);
  }

  global.LifeOSBackup = {
    init,
    handleExportJson,
    exportTasksCsv,
    exportScoresCsv,
    exportJournalCsv,
    exportHealthCsv
  };
})(window);
