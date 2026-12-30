/**
 * Life Operating System cum Planner by Subin Khullar 😎
 * 2027 Edition | Version 1.0
 * Copyright ©️ 2026 Subin Khullar. All rights reserved.
 */

(function (global) {
  'use strict';

  const DB = global.LifeOSDB;

  const audioState = {
    appState: null,
    ctx: null,
    masterGain: null,
    musicGain: null,
    sfxGain: null,
    isPlaying: false,
    activeType: 'none',
    activeCustomId: null,
    activeNodes: [],
    activeTimers: [],
    htmlAudioEl: null,
    htmlAudioUrl: null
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

  function getPrefs() {
    return (audioState.appState && audioState.appState.settings && audioState.appState.settings.audio) || {
      masterVolume: 0.7,
      musicVolume: 0.6,
      sfxVolume: 0.8,
      muted: false,
      sfxEnabled: true,
      ambientType: 'none',
      loop: true
    };
  }

  async function savePrefs() {
    if (audioState.appState && audioState.appState.settings) {
      await DB.putRecord('settings', audioState.appState.settings);
    }
  }

  function ensureContext() {
    if (!audioState.ctx) {
      const AudioCtx = global.AudioContext || global.webkitAudioContext;
      if (!AudioCtx) return null;
      audioState.ctx = new AudioCtx();
      audioState.masterGain = audioState.ctx.createGain();
      audioState.musicGain = audioState.ctx.createGain();
      audioState.sfxGain = audioState.ctx.createGain();

      audioState.musicGain.connect(audioState.masterGain);
      audioState.sfxGain.connect(audioState.masterGain);
      audioState.masterGain.connect(audioState.ctx.destination);
      applyVolumes();
    }
    if (audioState.ctx && audioState.ctx.state === 'suspended') {
      audioState.ctx.resume().catch(() => {});
    }
    return audioState.ctx;
  }

  function applyVolumes() {
    const p = getPrefs();
    const master = p.muted ? 0 : Number(p.masterVolume ?? 0.7);
    const music = Number(p.musicVolume ?? 0.6);
    const sfx = Number(p.sfxVolume ?? 0.8);

    if (audioState.ctx && audioState.masterGain) {
      const now = audioState.ctx.currentTime;
      audioState.masterGain.gain.setTargetAtTime(master, now, 0.03);
      audioState.musicGain.gain.setTargetAtTime(music, now, 0.03);
      audioState.sfxGain.gain.setTargetAtTime(sfx, now, 0.03);
    }
    if (audioState.htmlAudioEl) {
      audioState.htmlAudioEl.volume = Math.max(0, Math.min(1, master * music));
      audioState.htmlAudioEl.loop = Boolean(p.loop);
    }
  }

  function stopProceduralNodes() {
    audioState.activeTimers.forEach((id) => clearInterval(id));
    audioState.activeTimers = [];
    audioState.activeNodes.forEach((node) => {
      try {
        if (typeof node.stop === 'function') node.stop();
        if (typeof node.disconnect === 'function') node.disconnect();
      } catch (_) { /* ignore */ }
    });
    audioState.activeNodes = [];
  }

  function stopCustomAudioElement() {
    if (audioState.htmlAudioEl) {
      audioState.htmlAudioEl.pause();
      audioState.htmlAudioEl.currentTime = 0;
    }
    if (audioState.htmlAudioUrl) {
      URL.revokeObjectURL(audioState.htmlAudioUrl);
      audioState.htmlAudioUrl = null;
    }
  }

  function createNoiseBuffer(ctx, color = 'white', seconds = 3) {
    const bufferSize = Math.floor(ctx.sampleRate * seconds);
    const buffer = ctx.createBuffer(1, bufferSize, ctx.sampleRate);
    const data = buffer.getChannelData(0);

    let lastOut = 0;
    let b0 = 0, b1 = 0, b2 = 0;
    for (let i = 0; i < bufferSize; i++) {
      const white = Math.random() * 2 - 1;
      if (color === 'brown') {
        lastOut = (lastOut + 0.02 * white) / 1.02;
        data[i] = lastOut * 3.2;
      } else if (color === 'pink') {
        b0 = 0.99765 * b0 + white * 0.0990460;
        b1 = 0.96300 * b1 + white * 0.2965164;
        b2 = 0.57000 * b2 + white * 1.0526913;
        data[i] = (b0 + b1 + b2 + white * 0.1848) * 0.18;
      } else {
        data[i] = white * 0.5;
      }
    }
    return buffer;
  }

  function startProceduralAmbient(type) {
    const ctx = ensureContext();
    if (!ctx) return;

    stopProceduralNodes();
    stopCustomAudioElement();

    if (type === 'none') {
      audioState.isPlaying = false;
      updateMiniPlayerUI();
      return;
    }

    if (type === 'rain') {
      const src = ctx.createBufferSource();
      src.buffer = createNoiseBuffer(ctx, 'pink', 4);
      src.loop = true;

      const filter = ctx.createBiquadFilter();
      filter.type = 'bandpass';
      filter.frequency.value = 1100;
      filter.Q.value = 0.7;

      const gain = ctx.createGain();
      gain.gain.value = 0.35;

      src.connect(filter);
      filter.connect(gain);
      gain.connect(audioState.musicGain);
      src.start();
      audioState.activeNodes.push(src, filter, gain);
    } else if (type === 'ocean') {
      const src = ctx.createBufferSource();
      src.buffer = createNoiseBuffer(ctx, 'brown', 5);
      src.loop = true;

      const filter = ctx.createBiquadFilter();
      filter.type = 'lowpass';
      filter.frequency.value = 460;

      const lfo = ctx.createOscillator();
      lfo.frequency.value = 0.11;
      const lfoGain = ctx.createGain();
      lfoGain.gain.value = 260;
      lfo.connect(lfoGain);
      lfoGain.connect(filter.frequency);

      const waveGain = ctx.createGain();
      waveGain.gain.value = 0.45;

      src.connect(filter);
      filter.connect(waveGain);
      waveGain.connect(audioState.musicGain);

      src.start();
      lfo.start();
      audioState.activeNodes.push(src, lfo, lfoGain, filter, waveGain);
    } else if (type === 'forest') {
      const src = ctx.createBufferSource();
      src.buffer = createNoiseBuffer(ctx, 'pink', 4);
      src.loop = true;

      const filter = ctx.createBiquadFilter();
      filter.type = 'lowpass';
      filter.frequency.value = 620;

      const gain = ctx.createGain();
      gain.gain.value = 0.18;

      src.connect(filter);
      filter.connect(gain);
      gain.connect(audioState.musicGain);
      src.start();
      audioState.activeNodes.push(src, filter, gain);

      // Occasional soft harmonic breeze chimes
      const timer = setInterval(() => {
        if (!audioState.isPlaying || !audioState.ctx) return;
        const freqs = [523.25, 659.25, 783.99, 987.77];
        const f = freqs[Math.floor(Math.random() * freqs.length)];
        triggerSoftTone(f, 0.9, 0.04, 'sine', audioState.musicGain);
      }, 3200);
      audioState.activeTimers.push(timer);
    } else if (type === 'piano') {
      const scale = [261.63, 293.66, 329.63, 392.0, 440.0, 523.25];
      let step = 0;
      const playChord = () => {
        if (!audioState.isPlaying || !audioState.ctx) return;
        const base = scale[step % scale.length];
        step += 2;
        triggerSoftTone(base, 2.6, 0.11, 'triangle', audioState.musicGain);
        triggerSoftTone(base * 1.5, 2.4, 0.06, 'sine', audioState.musicGain);
      };
      playChord();
      const timer = setInterval(playChord, 2400);
      audioState.activeTimers.push(timer);
    } else if (type === 'meditation') {
      const freqs = [174.0, 261.0, 348.0];
      freqs.forEach((f, idx) => {
        const osc = ctx.createOscillator();
        osc.type = 'sine';
        osc.frequency.value = f;
        const g = ctx.createGain();
        g.gain.value = idx === 0 ? 0.12 : 0.06;
        osc.connect(g);
        g.connect(audioState.musicGain);
        osc.start();
        audioState.activeNodes.push(osc, g);
      });
    } else if (type === 'focus') {
      const src = ctx.createBufferSource();
      src.buffer = createNoiseBuffer(ctx, 'brown', 4);
      src.loop = true;
      const filter = ctx.createBiquadFilter();
      filter.type = 'lowpass';
      filter.frequency.value = 340;
      const g = ctx.createGain();
      g.gain.value = 0.42;
      src.connect(filter);
      filter.connect(g);
      g.connect(audioState.musicGain);
      src.start();
      audioState.activeNodes.push(src, filter, g);
    }

    audioState.isPlaying = true;
    audioState.activeType = type;
    audioState.activeCustomId = null;
    updateMiniPlayerUI();
  }

  function triggerSoftTone(freq, duration, peakGain, waveType, destination) {
    const ctx = audioState.ctx;
    if (!ctx || !destination) return;
    const now = ctx.currentTime;
    const osc = ctx.createOscillator();
    const g = ctx.createGain();
    osc.type = waveType || 'sine';
    osc.frequency.setValueAtTime(freq, now);

    g.gain.setValueAtTime(0.0001, now);
    g.gain.exponentialRampToValueAtTime(peakGain, now + 0.06);
    g.gain.exponentialRampToValueAtTime(0.0001, now + duration);

    osc.connect(g);
    g.connect(destination);
    osc.start(now);
    osc.stop(now + duration + 0.05);
  }

  function playEffect(type) {
    const p = getPrefs();
    if (p.muted || p.sfxEnabled === false) return;

    const ctx = ensureContext();
    if (!ctx) return;

    if (type === 'click' || type === 'calendar' || type === 'nav') {
      triggerSoftTone(type === 'calendar' ? 540 : 480, 0.07, 0.07, 'sine', audioState.sfxGain);
    } else if (type === 'task') {
      triggerSoftTone(523.25, 0.14, 0.14, 'triangle', audioState.sfxGain);
      setTimeout(() => triggerSoftTone(659.25, 0.18, 0.14, 'triangle', audioState.sfxGain), 70);
    } else if (type === 'habit') {
      triggerSoftTone(587.33, 0.14, 0.14, 'sine', audioState.sfxGain);
      setTimeout(() => triggerSoftTone(880.0, 0.22, 0.14, 'sine', audioState.sfxGain), 80);
    } else if (type === 'goal' || type === 'milestone') {
      [523.25, 659.25, 783.99].forEach((f, i) => {
        setTimeout(() => triggerSoftTone(f, 0.25, 0.16, 'triangle', audioState.sfxGain), i * 85);
      });
    } else if (type === 'celebration') {
      [523.25, 659.25, 783.99, 1046.5].forEach((f, i) => {
        setTimeout(() => triggerSoftTone(f, 0.35, 0.2, 'triangle', audioState.sfxGain), i * 95);
      });
    }
  }

  async function playCustomTrack(assetId) {
    const asset = await DB.getRecord('audioAssets', assetId);
    if (!asset || !(asset.blob instanceof Blob)) return;

    stopProceduralNodes();
    stopCustomAudioElement();

    const p = getPrefs();
    const url = URL.createObjectURL(asset.blob);
    audioState.htmlAudioUrl = url;
    if (!audioState.htmlAudioEl) {
      audioState.htmlAudioEl = new Audio();
      audioState.htmlAudioEl.addEventListener('ended', () => {
        if (!getPrefs().loop) {
          audioState.isPlaying = false;
          updateMiniPlayerUI();
        }
      });
    }
    audioState.htmlAudioEl.src = url;
    audioState.htmlAudioEl.loop = Boolean(p.loop);
    const master = p.muted ? 0 : Number(p.masterVolume ?? 0.7);
    audioState.htmlAudioEl.volume = Math.max(0, Math.min(1, master * Number(p.musicVolume ?? 0.6)));
    await audioState.htmlAudioEl.play().catch(() => {});

    audioState.isPlaying = true;
    audioState.activeCustomId = assetId;
    audioState.activeType = 'custom';
    updateMiniPlayerUI(asset.name);
  }

  function pauseAmbient() {
    if (audioState.activeCustomId && audioState.htmlAudioEl) {
      audioState.htmlAudioEl.pause();
    } else {
      stopProceduralNodes();
    }
    audioState.isPlaying = false;
    updateMiniPlayerUI();
  }

  function stopAmbient() {
    stopProceduralNodes();
    stopCustomAudioElement();
    audioState.isPlaying = false;
    updateMiniPlayerUI();
  }

  function updateMiniPlayerUI(customTitle) {
    const label = $('sidebar-audio-label');
    const toggleBtn = $('btn-audio-toggle-mini');
    const p = getPrefs();

    if (label) {
      if (!audioState.isPlaying) {
        label.textContent = 'Ambient Off';
      } else if (customTitle) {
        label.textContent = customTitle;
      } else {
        label.textContent = `Playing: ${p.ambientType || audioState.activeType}`;
      }
    }
    if (toggleBtn) {
      toggleBtn.textContent = audioState.isPlaying ? '⏸' : '▶';
    }
  }

  async function renderCustomTracks() {
    const wrap = $('audio-custom-tracks');
    if (!wrap) return;
    wrap.innerHTML = '';

    const assets = (await DB.getAllRecords('audioAssets')).filter((a) => a.kind === 'audio');
    if (assets.length === 0) {
      wrap.appendChild(el('p', 'muted-text tiny', 'No imported local audio tracks yet.'));
      return;
    }

    assets.forEach((asset) => {
      const row = el('div', 'task-item');
      row.appendChild(el('span', 'task-title-text', asset.name));
      const acts = el('div', 'task-actions');

      const playBtn = el('button', 'btn btn-secondary btn-xs', '▶ Play');
      playBtn.type = 'button';
      playBtn.addEventListener('click', () => playCustomTrack(asset.id));

      const delBtn = el('button', 'btn btn-ghost btn-xs', '🗑');
      delBtn.type = 'button';
      delBtn.addEventListener('click', async () => {
        if (audioState.activeCustomId === asset.id) stopAmbient();
        await DB.deleteRecord('audioAssets', asset.id);
        renderCustomTracks();
      });

      acts.append(playBtn, delBtn);
      row.appendChild(acts);
      wrap.appendChild(row);
    });
  }

  async function init(appState) {
    audioState.appState = appState;
    const p = getPrefs();

    if ($('sidebar-ambient-select')) $('sidebar-ambient-select').value = p.ambientType || 'none';
    if ($('audio-ambient-type')) $('audio-ambient-type').value = p.ambientType || 'none';
    if ($('audio-vol-master')) $('audio-vol-master').value = p.masterVolume ?? 0.7;
    if ($('audio-vol-music')) $('audio-vol-music').value = p.musicVolume ?? 0.6;
    if ($('audio-vol-sfx')) $('audio-vol-sfx').value = p.sfxVolume ?? 0.8;
    if ($('audio-loop-toggle')) $('audio-loop-toggle').checked = Boolean(p.loop ?? true);
    if ($('audio-mute-toggle')) $('audio-mute-toggle').checked = Boolean(p.muted);

    bindEvents();
    await renderCustomTracks();
    updateMiniPlayerUI();
  }

  function bindEvents() {
    const syncSelect = async (val) => {
      const p = getPrefs();
      p.ambientType = val;
      if ($('sidebar-ambient-select')) $('sidebar-ambient-select').value = val;
      if ($('audio-ambient-type')) $('audio-ambient-type').value = val;
      await savePrefs();
      if (val === 'none') {
        stopAmbient();
      } else {
        startProceduralAmbient(val);
      }
    };

    if ($('sidebar-ambient-select')) {
      $('sidebar-ambient-select').addEventListener('change', (e) => syncSelect(e.target.value));
    }
    if ($('audio-ambient-type')) {
      $('audio-ambient-type').addEventListener('change', (e) => syncSelect(e.target.value));
    }

    if ($('btn-audio-toggle-mini')) {
      $('btn-audio-toggle-mini').addEventListener('click', () => {
        if (audioState.isPlaying) {
          pauseAmbient();
        } else {
          const p = getPrefs();
          const type = p.ambientType && p.ambientType !== 'none' ? p.ambientType : 'rain';
          if (p.ambientType === 'none') {
            p.ambientType = type;
            if ($('sidebar-ambient-select')) $('sidebar-ambient-select').value = type;
            if ($('audio-ambient-type')) $('audio-ambient-type').value = type;
            savePrefs();
          }
          startProceduralAmbient(type);
        }
      });
    }

    if ($('btn-audio-play')) {
      $('btn-audio-play').addEventListener('click', () => {
        if (audioState.activeCustomId) {
          playCustomTrack(audioState.activeCustomId);
        } else {
          const type = $('audio-ambient-type').value;
          startProceduralAmbient(type === 'none' ? 'rain' : type);
        }
      });
    }
    if ($('btn-audio-pause')) $('btn-audio-pause').addEventListener('click', pauseAmbient);
    if ($('btn-audio-stop')) $('btn-audio-stop').addEventListener('click', stopAmbient);

    if ($('audio-loop-toggle')) {
      $('audio-loop-toggle').addEventListener('change', (e) => {
        getPrefs().loop = e.target.checked;
        applyVolumes();
        savePrefs();
      });
    }
    if ($('audio-mute-toggle')) {
      $('audio-mute-toggle').addEventListener('change', (e) => {
        getPrefs().muted = e.target.checked;
        applyVolumes();
        savePrefs();
      });
    }

    const bindVol = (id, key) => {
      const slider = $(id);
      if (!slider) return;
      slider.addEventListener('input', (e) => {
        getPrefs()[key] = Number(e.target.value);
        applyVolumes();
      });
      slider.addEventListener('change', savePrefs);
    };
    bindVol('audio-vol-master', 'masterVolume');
    bindVol('audio-vol-music', 'musicVolume');
    bindVol('audio-vol-sfx', 'sfxVolume');

    if ($('audio-custom-file')) {
      $('audio-custom-file').addEventListener('change', async (e) => {
        const file = e.target.files[0];
        if (!file) return;
        const asset = {
          id: DB.generateId('aud'),
          kind: 'audio',
          name: file.name,
          mime: file.type,
          blob: file,
          createdAt: new Date().toISOString()
        };
        await DB.putRecord('audioAssets', asset);
        await renderCustomTracks();
        global.LifeOSApp.showToast(`Imported "${file.name}" locally.`);
      });
    }
  }

  global.LifeOSAudio = {
    init,
    playEffect,
    startProceduralAmbient,
    pauseAmbient,
    stopAmbient,
    renderCustomTracks
  };
})(window);
