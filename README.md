# Life Operating System cum Planner by Subin Khullar 😎

> **Design Your Days. Master Your Life.**  
> **2027 Edition | Version 1.0**

An offline-first, zero-dependency, Apple-inspired personal **Life Operating System & Planner** built with pure HTML5, CSS3, Vanilla ES6+ JavaScript, IndexedDB, Web Audio API, Canvas API, CSS 3D Transforms, and Progressive Web App (PWA) standards.

---

## Table of Contents

1. [Overview & Design Philosophy](#overview--design-philosophy)
2. [Key Features](#key-features)
3. [Dynamic Life Score Engine](#dynamic-life-score-engine)
4. [Themes & Visual Atmospheres](#themes--visual-atmospheres)
5. [Project Architecture & File Structure](#project-architecture--file-structure)
6. [IndexedDB Local Data Architecture](#indexeddb-local-data-architecture)
7. [Getting Started & Local Testing](#getting-started--local-testing)
8. [Static HTTPS Deployment & PWA Installation](#static-https-deployment--pwa-installation)
9. [Backup, Restore & Data Ownership](#backup-restore--data-ownership)
10. [Privacy, Security & Accessibility](#privacy-security--accessibility)
11. [About the Author](#about-the-author)
12. [Copyright & Legal Notice](#copyright--legal-notice)

---

## Overview & Design Philosophy

**Life Operating System cum Planner (Life OS)** unifies daily planning, annual goals, habit consistency, health & wellness tracking, deep-work Pomodoro focus, procedural ambient audio, personal journaling, and real-time analytics inside a single cohesive workspace.

- **Zero External Frameworks:** Built strictly with browser-native APIs—no React, Angular, Vue, build bundlers, CDNs, or external trackers.
- **Offline-First & Private:** All personal data resides locally on your device inside IndexedDB (`SubinLifeOS`). No account registration or backend server is required.
- **Authentic Progress Only:** Starts completely clean with a **0** Life Score and zero fabricated tasks, workouts, streaks, or health logs. Every metric is calculated strictly from your real recorded actions.
- **Mobile-First to Desktop-Ready:** Responsive from `320px` smartphones (sticky daily score header, bottom navigation bar, "More" sheet, touch-friendly targets) to full multi-column desktop layouts with sidebar navigation and `Ctrl+K` / `Cmd+K` Command Centre shortcuts.

---

## Key Features

### 1. First-Launch Personalisation Wizard
A guided 6-step onboarding flow captures your focus scope (*My Year*, *My Health*, or *My Complete Life*), top 3 goals for 2027 (automatically seeded with 4 milestone slots each), 3–5 daily habits, scheduled workout days and exercise preference, visual atmosphere, display name, profile photo, theme, routines, and reminder/sound preferences. Onboarding can be skipped or re-edited anytime from **Settings**.

### 2. Mission Control Dashboard (`Home`)
- **Glowing Dynamic Life Score Ring** (`0–100`, glowing even at zero) with real-time breakdown and streak badge.
- **Daily Briefing** modal summarising priorities, scheduled habits, active goals, and hydration.
- **Customisable Dashboard Layout** allowing you to show, hide, and reorder dashboard cards.
- **Quick Actions**, **Today's Priorities**, **Daily Habits**, **2027 Goal Progress**, **Health Snapshot**, **7-Day Calendar Preview**, **7-Day Sparkline Insights**, **Quick Daily Reflection**, and **Daily Inspiration**.

### 3. Daily Planner (`Planner`)
- Organised into **Top 3 Priorities (MITs)** and **Additional Tasks**.
- Supports Life Area categories, priority levels (`high`, `medium`, `low`), due times, notes, and recurring schedules (`daily`, `weekdays`, `weekly`).
- One-tap completion toggles, drag-and-drop reordering, and accessible touch-friendly move-up buttons.
- Automatic local-date boundary detection resets checklists each new day and generates scheduled recurring tasks without overwriting historical records.

### 4. Signature Immersive 3D Calendar (`3D Calendar`)
- Powered purely by CSS 3D Transforms and native DOM rendering (no WebGL framework required).
- **5 Views:** `3D Perspective`, `Month`, `Week`, `Day`, and full-year `Year` overview (365/366 tiles for 2027 plus support for past and future years).
- **Score-Intensity Tile Illumination:**
  - `0`: Neutral
  - `1–24`: Dim Accent
  - `25–49`: Soft Accent
  - `50–74`: Medium Glow
  - `75–99`: Bright Glow
  - `100`: Maximum Glow
- Interactive pointer tilt, mobile touch-swipe period navigation, an accessible **Flat Mode** toggle, Calendar Event CRUD, and a **Date Record Inspector** showing saved tasks, habits, health metrics, events, and journal entries for any selected day.

### 5. Annual Goal Management (`Goals`)
- Encourages 3 major 2027 goals initially with support for unlimited goals across all years and Life Areas.
- Expandable milestones per goal, next actionable step display, animated progress bars, and automatic progress recalculation as milestones are checked off.

### 6. Habit Tracker & Annual Heatmap (`Habits`)
- Supports daily, weekly, and custom-day schedules, habit colour accents, reminder times, archive/restore, and real consecutive scheduled-day streaks.
- Includes a 2027 annual **Habit Consistency Heatmap** filterable across all habits combined or individual habits.

### 7. Health & Wellness Hub (`Health`)
- **Workout Tracker:** Editable starter exercise library + custom exercises, sets, reps, weight (kg), duration (min), notes, and scheduled workout vs. rest-day awareness.
- **Water Tracker:** 8-glass default (customisable 1–24 glasses) with one-tap glass completion.
- **Sleep Tracker:** Overnight-safe bedtime/wake-time duration calculator, 1–5 quality rating, and 7-day Canvas bar chart.
- **Manual Activity Log:** Steps and active minutes (manual entry only—no fabricated step data).
- **Wellness Check-In:** Mood, energy (1–10), stress (1–10), and notes.
- **Health Trends:** 7-day and 30-day native Canvas analytics plotted strictly from stored logs.

### 8. Analytics & Life Insights (`Insights`)
- `7D`, `30D`, `90D`, and `Year` time-range analytics.
- Tracks Today's Score, Weekly/Monthly averages, Success Streaks (`>= 50` Life Score rule using local calendar dates, never penalising future days), Habit Consistency %, Goal Completion, Workouts, and Focus Time.
- Includes **Weekly Review**, **Yearly Review**, and real-data **Personal Achievements & Milestones**.

### 9. Notes & Personal Journal (`Journal`)
- Supports **Daily Reflections**, **Gratitude** entries, and **Free-Form Notes**.
- Contextual reflection prompts, comma-separated tags, full-text search, date filtering, and debounced auto-save that preserves historical entries via unique IDs.

### 10. Focus Studio & Procedural Audio (`Focus`)
- Wall-clock-accurate **Pomodoro Timer** (`Focus`, `Short Break`, `Long Break`) with customisable durations, distraction-free fullscreen mode, and session history stored in IndexedDB.
- **Web Audio API Engine:** Procedural UI/achievement sound effects and 6 procedurally synthesised ambient soundscapes (*Rain*, *Ocean*, *Forest*, *Soft Piano*, *Meditation Atmosphere*, *Focus Ambience*), plus local audio file import (`.mp3`, `.wav`, `.ogg`) persisted as `Blob` objects in IndexedDB. Audio starts strictly on user interaction.

### 11. Command Centre, Profile & Reminders
- Global **Command Centre & Smart Search** (`Ctrl+K` / `Cmd+K`) across tasks, goals, habits, journal entries, and calendar events.
- **Personal Profile** with client-side image optimisation (resizing/WebP compression stored as `Blob` in IndexedDB), timezone selector, language, and daily routine timings.
- **Reminders:** Explicit browser `Notification` API permission flow paired with reliable in-app reminders and clear explanation of browser background limitations.

---

## Dynamic Life Score Engine

The Life Score (`0–100`) updates deterministically upon completion events (typing in text fields never reduces your score):

| Component | Default Weight | Scoring Basis |
| :--- | :---: | :--- |
| **Daily Habits** | 30% | Completed vs. scheduled habits for that weekday |
| **Daily Priorities** | 25% | Completed Top 3 MITs (or daily tasks if no MITs set) |
| **Health Activities** | 20% | Hydration, sleep, activity, and workout (if scheduled/logged) |
| **Goal Progress** | 15% | Average progress across active goals |
| **Daily Reflection** | 10% | Saved daily reflection entry |

- **Configurable & Adaptive:** Weights can be customised or toggled off in **Settings**. Weights of disabled or unscheduled modules are redistributed proportionally among active scheduled categories.
- **Mastered Day Celebration (100/100):** Triggers a ring pulse animation, Canvas confetti burst, congratulatory overlay, and optional celebration chime (respecting Reduced Motion and Mute settings).

---

## Themes & Visual Atmospheres

- **7 Built-in Themes:**
  1. `Midnight Obsidian` *(Default — `#080B12` background, `#151A25` surface, `#00D4FF` accent)*
  2. `Arctic Glass` *(Accessible Light Mode)*
  3. `Ocean Serenity`
  4. `Forest Zen`
  5. `Sunset Gold`
  6. `Graphite Titanium`
  7. `Custom User Theme` *(Live colour pickers for background, surface, accent, and text)*
- **7 Visual Atmospheres:** *Mountain Lake*, *Ocean Horizon*, *Forest Retreat*, *City at Night*, *Northern Lights*, *Minimalist Dark*, and *Custom Background Photo*.
- **Reduced Motion:** Honours both OS `prefers-reduced-motion` and the in-app Reduced Motion toggle.

---

## Project Architecture & File Structure

```text
life-os-by-subin-khullar/
├── index.html               # Semantic HTML5 shell, PWA metadata, onboarding, modals & all 11 views
├── styles.css               # Apple-inspired glassmorphism design system, 7 themes, 3D CSS & 320px+ responsive layout
├── db.js                    # IndexedDB engine (SubinLifeOS v1), 18 stores, time-zone date helpers & Blob export/import
├── app.js                   # Central orchestrator: state, navigation, onboarding, daily reset, planner, goals, habits & settings
├── calendar.js              # Immersive 3D Calendar (3D, Month, Week, Day, Year), tilt/swipe & date inspector
├── audio.js                 # Web Audio API procedural SFX, 6 ambient soundscapes & local audio file playback
├── analytics.js             # Dynamic Life Score engine, >=50 streak logic, Canvas charts, Weekly/Yearly reviews & achievements
├── health.js                # Workout tracker, hydration glasses, sleep tracker/chart, activity log & wellness check-in
├── journal.js               # Reflections, gratitude, free-form notes, search, date filters & debounced auto-save
├── focus.js                 # Wall-clock Pomodoro timer, fullscreen focus mode & session history
├── backup.js                # JSON backup/restore (file & clipboard), validation, merge/replace & formula-safe CSV exports
├── notifications.js         # Browser Notification permission handling & in-app reminder engine
├── manifest.webmanifest     # PWA Web App Manifest (standalone mode, shortcuts & icon metadata)
├── service-worker.js        # Offline app-shell caching, versioned cache cleanup & network-first navigation fallback
├── README.md                # Project documentation and copyright notice
└── icons/
    ├── icon-192.svg         # Original 192x192 maskable SVG application icon
    └── icon-512.svg         # Original 512x512 maskable SVG application icon
```

---

## IndexedDB Local Data Architecture

- **Database Name:** `SubinLifeOS`
- **Schema Version:** `1`
- **Object Stores (18):**
  `profile`, `settings`, `goals`, `milestones`, `habits`, `habitLogs`, `tasks`, `workouts`, `workoutLogs`, `hydrationLogs`, `sleepLogs`, `activityLogs`, `moodLogs`, `journalEntries`, `calendarEvents`, `dailyScores`, `focusSessions`, `audioAssets`.

> **Important Storage Note:** IndexedDB data is strictly local to the browser and origin on your current device. It does **not** automatically synchronise between phones and computers, and clearing browser site data will erase local storage. Use the built-in Backup system regularly.

---

## Getting Started & Local Testing

Because Service Workers and Web App Manifests require HTTP/HTTPS origins, **do not open `index.html` via `file://`** for full PWA testing. Serve the folder using any local static server:

```bash
# Using Python 3
python3 -m http.server 8080

# Or using Node.js
npx serve .
```

Then open `http://localhost:8080` in Chrome, Edge, Safari, or Firefox.

---

## Static HTTPS Deployment & PWA Installation

Deploy the entire folder to any static HTTPS hosting provider (such as GitHub Pages, Cloudflare Pages, Netlify, or Vercel)—no backend or build pipeline is required.

- **Android (Chrome / Edge):** Tap **Install App** when prompted or open the browser menu → **Install app / Add to Home screen**.
- **iPhone / iPad (Safari):** Tap the **Share** icon → **Add to Home Screen**. *(Optionally export `icons/icon-192.svg` as a `192x192` PNG named `icons/icon-192.png` for legacy iOS Safari touch-icon support.)*
- **Desktop (Chrome / Edge):** Click the install icon in the address bar or browser menu → **Install Life OS**.

---

## Backup, Restore & Data Ownership

Available under **Settings → Backup, Export & Local Storage**:

- **Download JSON Backup:** Exports all 18 stores (including optimised image Blobs encoded safely) with application metadata and copyright notice.
- **Copy / Paste Backup JSON:** Quick clipboard export and import.
- **Restore Modes:** Choose **Merge** (updates/adds records safely) or **Replace** (confirmed destructive wipe and full restore). Invalid JSON or malformed backup payloads are rejected before modifying existing data.
- **CSV Exports:** Export **Tasks**, **Daily Scores**, **Journal**, and **Health** logs as formula-injection-safe `.csv` files.
- **Clear All Local Data:** Protected behind explicit two-step confirmation.

---

## Privacy, Security & Accessibility

- **Zero Telemetry & Zero Ads:** No external APIs, analytics trackers, or advertising SDKs.
- **XSS Mitigation:** User-entered content is rendered safely via DOM text nodes (`textContent`) rather than raw HTML string interpolation.
- **Keyboard & Screen Reader Support:** Skip-to-content link, ARIA live announcements, semantic landmarks, visible `:focus-visible` rings, `Ctrl+K` / `Cmd+K` search palette, and `Escape` modal dismissal.

---

## About the Author

**Subin Khullar**  
*Patent Professional · Software Engineer · Data Science Expert · Published Author · Content Creator*

Subin Khullar blends analytical rigour, intellectual property strategy, software engineering, and data science with creative storytelling to build thoughtful digital products and knowledge resources.

---

## Copyright & Legal Notice

**Copyright ©️ 2026 Subin Khullar. All rights reserved.**

The original source code, system architecture, visual design system, 3D CSS calendar interface, procedural Web Audio synthesis routines, documentation, and original branding of **Life Operating System cum Planner by Subin Khullar 😎** are the intellectual property of **Subin Khullar**.

No part of this original work may be reproduced, distributed, or transmitted in any commercial form or misrepresented as another party's creation without prior written permission from the copyright holder, except where permitted by applicable law.

*Note: Standard web platform specifications and browser-native APIs utilised by this application (HTML5, CSS3, ECMAScript, IndexedDB, Web Audio API, Canvas API, Service Workers, and Web App Manifest) remain governed by their respective open standards and browser vendors.*
