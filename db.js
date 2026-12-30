/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB_NAME = 'SubinLifeOS';
  const DB_VERSION = 1;

  const STORES = [
    'profile',
    'settings',
    'goals',
    'milestones',
    'habits',
    'habitLogs',
    'tasks',
    'workouts',
    'workoutLogs',
    'hydrationLogs',
    'sleepLogs',
    'activityLogs',
    'moodLogs',
    'journalEntries',
    'calendarEvents',
    'dailyScores',
    'focusSessions',
    'audioAssets'
  ];

  const DEFAULT_LIFE_AREAS = [
    'Health',
    'Career',
    'Family',
    'Finance',
    'Learning',
    'Personal Growth',
    'Creativity',
    'Relationships'
  ];

  const STARTER_EXERCISES = [
    { id: 'ex-pushups', name: 'Push-Ups', category: 'Upper Body', custom: false },
    { id: 'ex-squats', name: 'Bodyweight Squats', category: 'Lower Body', custom: false },
    { id: 'ex-plank', name: 'Core Plank', category: 'Core', custom: false },
    { id: 'ex-running', name: 'Running / Jogging', category: 'Cardio', custom: false },
    { id: 'ex-cycling', name: 'Cycling', category: 'Cardio', custom: false },
    { id: 'ex-yoga', name: 'Yoga & Mobility Flow', category: 'Mobility', custom: false },
    { id: 'ex-deadlift', name: 'Deadlifts', category: 'Strength', custom: false },
    { id: 'ex-bench', name: 'Dumbbell / Bench Press', category: 'Strength', custom: false }
  ];

  let dbInstance = null;

  function generateId(prefix = 'id') {
    if (global.crypto && typeof global.crypto.randomUUID === 'function') {
      return `${prefix}-${global.crypto.randomUUID()}`;
    }
    return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 9)}`;
  }

  function getSystemTimeZone() {
    try {
      return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
    } catch (_) {
      return 'UTC';
    }
  }

  function getLocalDateKey(dateInput = new Date(), timeZone) {
    const date = dateInput instanceof Date ? dateInput : new Date(dateInput);
    const tz = timeZone || getSystemTimeZone();
    try {
      const parts = new Intl.DateTimeFormat('en-CA', {
        timeZone: tz,
        year: 'numeric',
        month: '2-digit',
        day: '2-digit'
      }).formatToParts(date);
      const map = {};
      parts.forEach((p) => { map[p.type] = p.value; });
      if (map.year && map.month && map.day) {
        return `${map.year}-${map.month}-${map.day}`;
      }
    } catch (_) {
      // Fallback below
    }
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
  }

  function parseDateKey(dateKey) {
    const [y, m, d] = String(dateKey).split('-').map(Number);
    return new Date(y, (m || 1) - 1, d || 1, 12, 0, 0, 0);
  }

  function shiftDateKey(dateKey, deltaDays) {
    const dt = parseDateKey(dateKey);
    dt.setDate(dt.getDate() + deltaDays);
    const y = dt.getFullYear();
    const m = String(dt.getMonth() + 1).padStart(2, '0');
    const d = String(dt.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
  }

  function openDB() {
    if (dbInstance) {
      return Promise.resolve(dbInstance);
    }

    return new Promise((resolve, reject) => {
      if (!('indexedDB' in global)) {
        reject(new Error('IndexedDB is not supported in this browser.'));
        return;
      }

      const request = global.indexedDB.open(DB_NAME, DB_VERSION);

      request.onupgradeneeded = (event) => {
        const db = event.target.result;
        const oldVersion = event.oldVersion || 0;

        if (oldVersion < 1) {
          if (!db.objectStoreNames.contains('profile')) {
            db.createObjectStore('profile', { keyPath: 'id' });
          }
          if (!db.objectStoreNames.contains('settings')) {
            db.createObjectStore('settings', { keyPath: 'id' });
          }
          if (!db.objectStoreNames.contains('goals')) {
            const goals = db.createObjectStore('goals', { keyPath: 'id' });
            goals.createIndex('year', 'year', { unique: false });
            goals.createIndex('category', 'category', { unique: false });
            goals.createIndex('completed', 'completed', { unique: false });
          }
          if (!db.objectStoreNames.contains('milestones')) {
            const milestones = db.createObjectStore('milestones', { keyPath: 'id' });
            milestones.createIndex('goalId', 'goalId', { unique: false });
          }
          if (!db.objectStoreNames.contains('habits')) {
            const habits = db.createObjectStore('habits', { keyPath: 'id' });
            habits.createIndex('archived', 'archived', { unique: false });
          }
          if (!db.objectStoreNames.contains('habitLogs')) {
            const habitLogs = db.createObjectStore('habitLogs', { keyPath: 'id' });
            habitLogs.createIndex('date', 'date', { unique: false });
            habitLogs.createIndex('habitId', 'habitId', { unique: false });
            habitLogs.createIndex('habitDate', ['habitId', 'date'], { unique: true });
          }
          if (!db.objectStoreNames.contains('tasks')) {
            const tasks = db.createObjectStore('tasks', { keyPath: 'id' });
            tasks.createIndex('date', 'date', { unique: false });
            tasks.createIndex('isMit', 'isMit', { unique: false });
            tasks.createIndex('completed', 'completed', { unique: false });
          }
          if (!db.objectStoreNames.contains('workouts')) {
            const workouts = db.createObjectStore('workouts', { keyPath: 'id' });
            workouts.createIndex('custom', 'custom', { unique: false });
          }
          if (!db.objectStoreNames.contains('workoutLogs')) {
            const workoutLogs = db.createObjectStore('workoutLogs', { keyPath: 'id' });
            workoutLogs.createIndex('date', 'date', { unique: false });
          }
          if (!db.objectStoreNames.contains('hydrationLogs')) {
            db.createObjectStore('hydrationLogs', { keyPath: 'date' });
          }
          if (!db.objectStoreNames.contains('sleepLogs')) {
            db.createObjectStore('sleepLogs', { keyPath: 'date' });
          }
          if (!db.objectStoreNames.contains('activityLogs')) {
            db.createObjectStore('activityLogs', { keyPath: 'date' });
          }
          if (!db.objectStoreNames.contains('moodLogs')) {
            db.createObjectStore('moodLogs', { keyPath: 'date' });
          }
          if (!db.objectStoreNames.contains('journalEntries')) {
            const journal = db.createObjectStore('journalEntries', { keyPath: 'id' });
            journal.createIndex('date', 'date', { unique: false });
            journal.createIndex('type', 'type', { unique: false });
          }
          if (!db.objectStoreNames.contains('calendarEvents')) {
            const events = db.createObjectStore('calendarEvents', { keyPath: 'id' });
            events.createIndex('date', 'date', { unique: false });
          }
          if (!db.objectStoreNames.contains('dailyScores')) {
            db.createObjectStore('dailyScores', { keyPath: 'date' });
          }
          if (!db.objectStoreNames.contains('focusSessions')) {
            const focus = db.createObjectStore('focusSessions', { keyPath: 'id' });
            focus.createIndex('date', 'date', { unique: false });
            focus.createIndex('mode', 'mode', { unique: false });
          }
          if (!db.objectStoreNames.contains('audioAssets')) {
            db.createObjectStore('audioAssets', { keyPath: 'id' });
          }
        }
      };

      request.onsuccess = (event) => {
        dbInstance = event.target.result;
        dbInstance.onversionchange = () => {
          dbInstance.close();
          dbInstance = null;
        };
        resolve(dbInstance);
      };

      request.onerror = () => {
        reject(request.error || new Error('Failed to open IndexedDB.'));
      };
    });
  }

  async function withStore(storeName, mode, operation) {
    const db = await openDB();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(storeName, mode);
      const store = tx.objectStore(storeName);
      let reqResult;

      try {
        const req = operation(store);
        if (req && typeof req.onsuccess !== 'undefined') {
          req.onsuccess = () => {
            reqResult = req.result;
          };
          req.onerror = () => reject(req.error);
        }
      } catch (err) {
        reject(err);
      }

      tx.oncomplete = () => resolve(reqResult);
      tx.onerror = () => reject(tx.error || new Error(`Transaction failed on ${storeName}`));
      tx.onabort = () => reject(tx.error || new Error(`Transaction aborted on ${storeName}`));
    });
  }

  function putRecord(storeName, record) {
    return withStore(storeName, 'readwrite', (store) => store.put(record));
  }

  function getRecord(storeName, key) {
    return withStore(storeName, 'readonly', (store) => store.get(key));
  }

  function getAllRecords(storeName) {
    return withStore(storeName, 'readonly', (store) => store.getAll());
  }

  function deleteRecord(storeName, key) {
    return withStore(storeName, 'readwrite', (store) => store.delete(key));
  }

  function clearStore(storeName) {
    return withStore(storeName, 'readwrite', (store) => store.clear());
  }

  async function getByIndex(storeName, indexName, queryValue) {
    const db = await openDB();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(storeName, 'readonly');
      const store = tx.objectStore(storeName);
      const index = store.index(indexName);
      const req = index.getAll(queryValue);
      req.onsuccess = () => resolve(req.result || []);
      req.onerror = () => reject(req.error);
    });
  }

  function createDefaultProfile() {
    return {
      id: 'primary',
      displayName: 'Explorer',
      motto: 'Design Your Days. Master Your Life.',
      dob: '',
      timeZone: getSystemTimeZone(),
      language: 'en',
      wakeTime: '06:30',
      planTime: '08:00',
      weekStart: 1,
      focusScope: 'complete',
      workoutDays: [1, 3, 5],
      exercisePreference: 'Strength & Conditioning',
      photoBlob: null,
      updatedAt: new Date().toISOString()
    };
  }

  function createDefaultSettings() {
    return {
      id: 'primary',
      onboardingCompleted: false,
      theme: 'midnight-obsidian',
      atmosphere: 'minimalist-dark',
      customTheme: {
        bg: '#080B12',
        surface: '#151A25',
        accent: '#00D4FF',
        text: '#FFFFFF'
      },
      customBackgroundBlob: null,
      reducedMotion: false,
      waterTarget: 8,
      scoreWeights: {
        habits: { enabled: true, weight: 30 },
        priorities: { enabled: true, weight: 25 },
        health: { enabled: true, weight: 20 },
        goals: { enabled: true, weight: 15 },
        reflection: { enabled: true, weight: 10 }
      },
      lifeAreas: [...DEFAULT_LIFE_AREAS],
      audio: {
        masterVolume: 0.7,
        musicVolume: 0.6,
        sfxVolume: 0.8,
        muted: false,
        sfxEnabled: true,
        ambientType: 'none',
        loop: true
      },
      reminders: {
        planning: true,
        habits: true,
        workout: true,
        water: true,
        focus: false,
        reflection: true
      },
      dashboardModules: [
        { id: 'life-score', label: 'Life Score', visible: true },
        { id: 'quick-actions', label: 'Quick Actions', visible: true },
        { id: 'priorities', label: "Today's Priorities", visible: true },
        { id: 'habits', label: 'Daily Habits', visible: true },
        { id: 'goals', label: 'Goal Progress', visible: true },
        { id: 'health', label: 'Health Snapshot', visible: true },
        { id: 'calendar', label: 'Calendar Preview', visible: true },
        { id: 'insights', label: 'Productivity Insights', visible: true },
        { id: 'reflection', label: 'Daily Reflection', visible: true },
        { id: 'motivation', label: 'Daily Inspiration', visible: true }
      ],
      lastActiveDate: null,
      pwaBannerDismissed: false
    };
  }

  async function ensureInitialSetup() {
    await openDB();
    let profile = await getRecord('profile', 'primary');
    if (!profile) {
      profile = createDefaultProfile();
      await putRecord('profile', profile);
    }

    let settings = await getRecord('settings', 'primary');
    if (!settings) {
      settings = createDefaultSettings();
      await putRecord('settings', settings);
    }

    const existingExercises = await getAllRecords('workouts');
    if (!existingExercises || existingExercises.length === 0) {
      for (const ex of STARTER_EXERCISES) {
        await putRecord('workouts', ex);
      }
    }

    return { profile, settings };
  }

  async function searchAll(queryText) {
    const q = String(queryText || '').trim().toLowerCase();
    if (!q) return [];

    const [tasks, goals, habits, journal, events] = await Promise.all([
      getAllRecords('tasks'),
      getAllRecords('goals'),
      getAllRecords('habits'),
      getAllRecords('journalEntries'),
      getAllRecords('calendarEvents')
    ]);

    const results = [];

    tasks.forEach((t) => {
      if ((t.title || '').toLowerCase().includes(q) || (t.notes || '').toLowerCase().includes(q)) {
        results.push({ type: 'Task', view: 'planner', id: t.id, date: t.date, title: t.title, sub: `${t.date} · ${t.category || 'General'}` });
      }
    });

    goals.forEach((g) => {
      if ((g.title || '').toLowerCase().includes(q) || (g.description || '').toLowerCase().includes(q)) {
        results.push({ type: 'Goal', view: 'goals', id: g.id, title: g.title, sub: `${g.category || 'Personal'} · ${g.progress || 0}%` });
      }
    });

    habits.forEach((h) => {
      if ((h.title || '').toLowerCase().includes(q)) {
        results.push({ type: 'Habit', view: 'habits', id: h.id, title: h.title, sub: `${h.frequency || 'daily'} habit` });
      }
    });

    journal.forEach((j) => {
      const tagStr = Array.isArray(j.tags) ? j.tags.join(' ') : '';
      if ((j.title || '').toLowerCase().includes(q) || (j.content || '').toLowerCase().includes(q) || tagStr.toLowerCase().includes(q)) {
        results.push({ type: 'Journal', view: 'journal', id: j.id, date: j.date, title: j.title || 'Journal Entry', sub: `${j.date} · ${j.type || 'reflection'}` });
      }
    });

    events.forEach((ev) => {
      if ((ev.title || '').toLowerCase().includes(q) || (ev.notes || '').toLowerCase().includes(q)) {
        results.push({ type: 'Event', view: 'calendar', id: ev.id, date: ev.date, title: ev.title, sub: `${ev.date}${ev.time ? ' · ' + ev.time : ''}` });
      }
    });

    return results.slice(0, 40);
  }

  function blobToDataUrl(blob) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(reader.result);
      reader.onerror = () => reject(reader.error || new Error('Failed to encode binary blob.'));
      reader.readAsDataURL(blob);
    });
  }

  function dataUrlToBlob(dataUrl) {
    const parts = String(dataUrl).split(',');
    if (parts.length < 2) return null;
    const mimeMatch = parts[0].match(/:(.*?);/);
    const mime = mimeMatch ? mimeMatch[1] : 'application/octet-stream';
    const binary = atob(parts[1]);
    const len = binary.length;
    const bytes = new Uint8Array(len);
    for (let i = 0; i < len; i++) {
      bytes[i] = binary.charCodeAt(i);
    }
    return new Blob([bytes], { type: mime });
  }

  async function serialiseRecord(rec) {
    if (!rec || typeof rec !== 'object') return rec;
    const copy = Array.isArray(rec) ? [] : {};
    for (const key of Object.keys(rec)) {
      const val = rec[key];
      if (val instanceof Blob) {
        copy[key] = { __isBlob: true, dataUrl: await blobToDataUrl(val) };
      } else if (val && typeof val === 'object' && !(val instanceof Date)) {
        copy[key] = await serialiseRecord(val);
      } else {
        copy[key] = val;
      }
    }
    return copy;
  }

  function deserialiseRecord(rec) {
    if (!rec || typeof rec !== 'object') return rec;
    if (rec.__isBlob && typeof rec.dataUrl === 'string') {
      return dataUrlToBlob(rec.dataUrl);
    }
    const copy = Array.isArray(rec) ? [] : {};
    for (const key of Object.keys(rec)) {
      const val = rec[key];
      if (val && typeof val === 'object') {
        copy[key] = deserialiseRecord(val);
      } else {
        copy[key] = val;
      }
    }
    return copy;
  }

  async function exportAllData() {
    const storesData = {};
    for (const storeName of STORES) {
      const records = await getAllRecords(storeName);
      storesData[storeName] = [];
      for (const r of records) {
        storesData[storeName].push(await serialiseRecord(r));
      }
    }

    return {
      metadata: {
        application: 'Life Operating System cum Planner by Subin Khullar 😎',
        version: '2027 Edition | Version 1.0',
        dbName: DB_NAME,
        dbVersion: DB_VERSION,
        exportedAt: new Date().toISOString(),
        copyright: 'Copyright ©️ 2026 Subin Khullar. All rights reserved.'
      },
      stores: storesData
    };
  }

  function validateBackupPayload(payload) {
    if (!payload || typeof payload !== 'object') {
      return { valid: false, error: 'Backup file is not a valid JSON object.' };
    }
    if (!payload.metadata || !payload.stores || typeof payload.stores !== 'object') {
      return { valid: false, error: 'Missing Life OS backup metadata or stores structure.' };
    }
    const knownStores = Object.keys(payload.stores).filter((s) => STORES.includes(s));
    if (knownStores.length === 0) {
      return { valid: false, error: 'No recognised Life OS data stores found in backup.' };
    }
    for (const storeName of knownStores) {
      if (!Array.isArray(payload.stores[storeName])) {
        return { valid: false, error: `Invalid record list in store: ${storeName}` };
      }
    }
    return { valid: true };
  }

  async function importAllData(payload, mode = 'merge') {
    const check = validateBackupPayload(payload);
    if (!check.valid) {
      throw new Error(check.error);
    }

    const db = await openDB();
    const activeStores = Object.keys(payload.stores).filter((s) => STORES.includes(s));

    if (mode === 'replace') {
      for (const s of STORES) {
        await clearStore(s);
      }
    }

    return new Promise((resolve, reject) => {
      const tx = db.transaction(activeStores, 'readwrite');
      for (const storeName of activeStores) {
        const store = tx.objectStore(storeName);
        const items = payload.stores[storeName];
        for (const rawItem of items) {
          if (rawItem && typeof rawItem === 'object') {
            const restored = deserialiseRecord(rawItem);
            store.put(restored);
          }
        }
      }
      tx.oncomplete = () => resolve({ importedStores: activeStores.length });
      tx.onerror = () => reject(tx.error || new Error('Import transaction failed.'));
      tx.onabort = () => reject(tx.error || new Error('Import transaction aborted.'));
    });
  }

  async function clearAllDatabaseData() {
    for (const s of STORES) {
      await clearStore(s);
    }
    return ensureInitialSetup();
  }

  global.LifeOSDB = {
    DB_NAME,
    DB_VERSION,
    STORES,
    DEFAULT_LIFE_AREAS,
    generateId,
    getSystemTimeZone,
    getLocalDateKey,
    parseDateKey,
    shiftDateKey,
    openDB,
    putRecord,
    getRecord,
    getAllRecords,
    getByIndex,
    deleteRecord,
    clearStore,
    ensureInitialSetup,
    createDefaultProfile,
    createDefaultSettings,
    searchAll,
    exportAllData,
    validateBackupPayload,
    importAllData,
    clearAllDatabaseData
  };
})(window);
