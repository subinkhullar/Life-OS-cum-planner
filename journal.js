/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB = global.LifeOSDB;

  const PROMPTS_BY_TYPE = {
    reflection: [
      'What did you learn about yourself today, and what deserves your focus tomorrow?',
      'Which moment today felt most aligned with the person you are becoming in 2027?',
      'What challenge did you handle well today, and what would you refine next time?'
    ],
    gratitude: [
      'List three specific people, moments, or quiet blessings you are grateful for today.',
      'What simple everyday comfort made today better?',
      'Who helped or inspired you recently, even in a small way?'
    ],
    note: [
      'Capture ideas, project blueprints, reading notes, or mental clarity here.'
    ]
  };

  const journalState = {
    appState: null,
    activeEntryId: null,
    autosaveTimer: null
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

  function updatePromptBanner() {
    const type = $('journal-entry-type').value || 'reflection';
    const list = PROMPTS_BY_TYPE[type] || PROMPTS_BY_TYPE.reflection;
    const dateStr = $('journal-entry-date').value || global.LifeOSApp.getTodayKey();
    const dayNum = DB.parseDateKey(dateStr).getDate();
    $('journal-prompt-banner').textContent = list[dayNum % list.length];
  }

  async function init(appState) {
    journalState.appState = appState;
    bindEvents();
    startNewEntry(false);
  }

  function bindEvents() {
    $('btn-new-journal').addEventListener('click', () => startNewEntry(true));
    $('journal-search-input').addEventListener('input', renderEntriesList);
    $('journal-date-filter').addEventListener('change', renderEntriesList);
    $('btn-journal-clear-filter').addEventListener('click', () => {
      $('journal-search-input').value = '';
      $('journal-date-filter').value = '';
      renderEntriesList();
    });

    $('journal-entry-type').addEventListener('change', updatePromptBanner);
    $('journal-entry-date').addEventListener('change', updatePromptBanner);

    $('journal-editor-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      await saveCurrentEntry(true);
    });

    $('btn-delete-journal').addEventListener('click', deleteCurrentEntry);

    ['journal-entry-title', 'journal-entry-content', 'journal-entry-tags'].forEach((id) => {
      $(id).addEventListener('input', scheduleAutosave);
    });
  }

  function scheduleAutosave() {
    if (journalState.autosaveTimer) clearTimeout(journalState.autosaveTimer);
    $('journal-autosave-status').textContent = 'Typing...';
    journalState.autosaveTimer = setTimeout(async () => {
      const content = $('journal-entry-content').value.trim();
      const title = $('journal-entry-title').value.trim();
      if (!content && !title) {
        $('journal-autosave-status').textContent = 'Ready';
        return;
      }
      await saveCurrentEntry(false);
    }, 900);
  }

  function startNewEntry(focusEditor = true) {
    journalState.activeEntryId = null;
    $('journal-entry-date').value = global.LifeOSApp.getTodayKey();
    $('journal-entry-type').value = 'reflection';
    $('journal-entry-title').value = '';
    $('journal-entry-content').value = '';
    $('journal-entry-tags').value = '';
    $('journal-autosave-status').textContent = 'New entry';
    $('btn-delete-journal').classList.add('hidden');
    updatePromptBanner();
    if (focusEditor) $('journal-entry-title').focus();
  }

  function loadEntryIntoEditor(entry) {
    journalState.activeEntryId = entry.id;
    $('journal-entry-date').value = entry.date || global.LifeOSApp.getTodayKey();
    $('journal-entry-type').value = entry.type || 'reflection';
    $('journal-entry-title').value = entry.title || '';
    $('journal-entry-content').value = entry.content || '';
    $('journal-entry-tags').value = Array.isArray(entry.tags) ? entry.tags.join(', ') : '';
    $('journal-autosave-status').textContent = `Loaded (${entry.date})`;
    $('btn-delete-journal').classList.remove('hidden');
    updatePromptBanner();
  }

  async function saveCurrentEntry(explicitToast) {
    const content = $('journal-entry-content').value.trim();
    const title = $('journal-entry-title').value.trim();
    if (!content && !title) {
      if (explicitToast) global.LifeOSApp.showToast('Please write a title or content before saving.');
      return;
    }

    const id = journalState.activeEntryId || DB.generateId('journal');
    const existing = journalState.activeEntryId ? await DB.getRecord('journalEntries', id) : null;
    const dateKey = $('journal-entry-date').value || global.LifeOSApp.getTodayKey();
    const tags = $('journal-entry-tags').value
      .split(',')
      .map((t) => t.trim())
      .filter(Boolean);

    const record = {
      id,
      date: dateKey,
      type: $('journal-entry-type').value || 'reflection',
      title: title || `${$('journal-entry-type').value === 'gratitude' ? 'Gratitude' : 'Journal'} · ${dateKey}`,
      content,
      tags,
      createdAt: existing ? existing.createdAt : new Date().toISOString(),
      updatedAt: new Date().toISOString()
    };

    await DB.putRecord('journalEntries', record);
    journalState.activeEntryId = id;
    $('btn-delete-journal').classList.remove('hidden');
    $('journal-autosave-status').textContent = `Saved ${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`;

    await renderEntriesList();
    await global.LifeOSApp.recalculateScoreAndRefresh();
    if (explicitToast) global.LifeOSApp.showToast('Journal entry saved.');
  }

  async function deleteCurrentEntry() {
    if (!journalState.activeEntryId) return;
    await DB.deleteRecord('journalEntries', journalState.activeEntryId);
    startNewEntry(false);
    await renderEntriesList();
    await global.LifeOSApp.recalculateScoreAndRefresh();
    global.LifeOSApp.showToast('Journal entry deleted.');
  }

  async function renderEntriesList() {
    const listWrap = $('journal-entries-list');
    listWrap.innerHTML = '';

    const searchQ = $('journal-search-input').value.trim().toLowerCase();
    const dateFilter = $('journal-date-filter').value;

    const all = (await DB.getAllRecords('journalEntries'))
      .sort((a, b) => (b.date || '').localeCompare(a.date || '') || (b.updatedAt || '').localeCompare(a.updatedAt || ''));

    const filtered = all.filter((entry) => {
      if (dateFilter && entry.date !== dateFilter) return false;
      if (searchQ) {
        const tagText = Array.isArray(entry.tags) ? entry.tags.join(' ').toLowerCase() : '';
        const match =
          (entry.title || '').toLowerCase().includes(searchQ) ||
          (entry.content || '').toLowerCase().includes(searchQ) ||
          tagText.includes(searchQ);
        if (!match) return false;
      }
      return true;
    });

    if (filtered.length === 0) {
      listWrap.appendChild(el('div', 'empty-state-inline', 'No journal entries match your filter yet.'));
      return;
    }

    filtered.forEach((entry) => {
      const btn = el('button', `search-result-item ${entry.id === journalState.activeEntryId ? 'selected' : ''}`);
      btn.type = 'button';
      if (entry.id === journalState.activeEntryId) {
        btn.style.borderColor = 'var(--accent)';
      }

      const left = el('div');
      left.style.minWidth = '0';
      left.appendChild(el('strong', '', entry.title || 'Untitled'));
      left.appendChild(el('div', 'muted-text tiny', `${entry.date} · ${(entry.content || '').slice(0, 56)}${(entry.content || '').length > 56 ? '…' : ''}`));

      btn.append(left, el('span', 'pill', entry.type || 'note'));
      btn.addEventListener('click', () => {
        loadEntryIntoEditor(entry);
        renderEntriesList();
      });
      listWrap.appendChild(btn);
    });
  }

  async function render() {
    updatePromptBanner();
    await renderEntriesList();
  }

  global.LifeOSJournal = {
    init,
    render,
    startNewEntry
  };
})(window);
