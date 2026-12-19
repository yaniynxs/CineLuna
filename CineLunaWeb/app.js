import {
  OBSERVATORY_PRESETS,
  PRAYER_METHODS,
  HIJRI_MONTHS,
  getTabularHijriDate,
  calculateMoonPhase,
  calculateMoonAtSunset,
  calculatePrayerTimes,
  calculateQibla
} from './astronomy.js';

if ('serviceWorker' in navigator) {
  navigator.serviceWorker.register('./sw.js').catch(() => {});
}

const STORAGE_KEYS = {
  theme: 'cineluna_web_theme_v2',
  prevNonNight: 'cineluna_web_prev_theme_v2',
  coords: 'cineluna_web_coords_v2',
  prayerPrefs: 'cineluna_web_prayer_prefs_v2',
  notes: 'cineluna_web_notes_v2',
  logs: 'cineluna_web_logs_v2'
};

const ALLOWED_EXTERNAL_HOSTS = new Set([
  'www.windy.com',
  'windy.com',
  'zoom.earth',
  'quran.com',
  'timeanddate.com',
  'www.timeanddate.com'
]);

function safeParseJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function csvSafeCell(value) {
  const clean = String(value ?? '').replace(/\0/g, '').replace(/\r\n/g, ' ').replace(/\n/g, ' ');
  const neutralized = /^[=+\-@\t\r]/.test(clean.trimStart()) ? `'${clean}` : clean;
  return `"${neutralized.replace(/"/g, '""')}"`;
}

function validateSafeHttpsUrl(rawUrl) {
  try {
    const parsed = new URL(String(rawUrl).trim());
    if (parsed.protocol !== 'https:') {
      return { ok: false, reason: 'Blocked: Only HTTPS URLs are permitted.' };
    }
    if (parsed.username || parsed.password) {
      return { ok: false, reason: 'Blocked: Embedded credentials in URL are prohibited.' };
    }
    const host = parsed.hostname.toLowerCase();
    if (!ALLOWED_EXTERNAL_HOSTS.has(host)) {
      return { ok: false, reason: `Blocked: Host "${host}" is not on the verified observatory allowlist.` };
    }
    return { ok: true, url: parsed.toString(), host };
  } catch {
    return { ok: false, reason: 'Blocked: Malformed URL.' };
  }
}

function todayIsoDate() {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

function parseLocalDate(isoStr) {
  const parts = String(isoStr || todayIsoDate()).split('-').map(Number);
  if (parts.length !== 3 || parts.some(Number.isNaN)) return new Date();
  return new Date(parts[0], parts[1] - 1, parts[2], 12, 0, 0);
}

const savedCoords = safeParseJson(STORAGE_KEYS.coords, OBSERVATORY_PRESETS[0]);
const savedPrayer = safeParseJson(STORAGE_KEYS.prayerPrefs, {
  methodKey: 'kemenag',
  asrMethod: 'standard',
  highLat: 'angleBased'
});

const state = {
  tab: 'lunar',
  dateStr: todayIsoDate(),
  lat: Number.isFinite(Number(savedCoords.lat)) ? Number(savedCoords.lat) : OBSERVATORY_PRESETS[0].lat,
  lon: Number.isFinite(Number(savedCoords.lon)) ? Number(savedCoords.lon) : OBSERVATORY_PRESETS[0].lon,
  alt: Number.isFinite(Number(savedCoords.alt)) ? Number(savedCoords.alt) : OBSERVATORY_PRESETS[0].alt,
  station: savedCoords.station || savedCoords.name || OBSERVATORY_PRESETS[0].name,
  methodKey: savedPrayer.methodKey || 'kemenag',
  asrMethod: savedPrayer.asrMethod || 'standard',
  highLat: savedPrayer.highLat || 'angleBased',
  heading: 0,
  compassActive: false,
  monthlyOpen: false,
  historyHijriMonth: 9,
  themeMode: localStorage.getItem(STORAGE_KEYS.theme) || 'auto',
  prevNonNight: localStorage.getItem(STORAGE_KEYS.prevNonNight) || 'auto',
  notes: safeParseJson(STORAGE_KEYS.notes, []),
  logs: safeParseJson(STORAGE_KEYS.logs, [])
};

const TAB_TITLES = {
  lunar: 'Lunar Observatory',
  prayer: 'Prayer Timetable',
  qibla: 'Qibla Direction',
  notes: 'Field Notes & Sighting Logs',
  methodology: 'Methodology, Gadget & Security'
};

const $ = (id) => document.getElementById(id);

function persistCoords() {
  localStorage.setItem(
    STORAGE_KEYS.coords,
    JSON.stringify({ lat: state.lat, lon: state.lon, alt: state.alt, station: state.station })
  );
}

function persistPrayerPrefs() {
  localStorage.setItem(
    STORAGE_KEYS.prayerPrefs,
    JSON.stringify({ methodKey: state.methodKey, asrMethod: state.asrMethod, highLat: state.highLat })
  );
}

function applyTheme() {
  const sysDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
  const resolved = state.themeMode === 'auto' ? (sysDark ? 'dark' : 'light') : state.themeMode;
  document.documentElement.dataset.theme = resolved;

  const metaTheme = document.querySelector('meta[name="theme-color"]');
  if (metaTheme) {
    metaTheme.setAttribute('content', resolved === 'night' ? '#030A1C' : resolved === 'dark' ? '#070B18' : '#EEF4FF');
  }

  const nightBtn = $('nightToggleBtn');
  if (nightBtn) {
    nightBtn.textContent = state.themeMode === 'night' ? '☀️ Exit Night Mode' : '🌌 Night Mode (Shift+N)';
  }

  document.querySelectorAll('[data-set-theme]').forEach((btn) => {
    btn.classList.toggle('primary', btn.dataset.setTheme === state.themeMode);
  });
}

function setThemeMode(mode) {
  if (state.themeMode !== 'night' && mode === 'night') {
    state.prevNonNight = state.themeMode;
    localStorage.setItem(STORAGE_KEYS.prevNonNight, state.prevNonNight);
  } else if (mode !== 'night') {
    state.prevNonNight = mode;
    localStorage.setItem(STORAGE_KEYS.prevNonNight, mode);
  }
  state.themeMode = mode;
  localStorage.setItem(STORAGE_KEYS.theme, mode);
  renderAll();
}

function toggleNightMode() {
  if (state.themeMode === 'night') {
    const target = state.prevNonNight === 'night' ? 'auto' : state.prevNonNight;
    setThemeMode(target);
  } else {
    setThemeMode('night');
  }
}

function switchTab(tabName) {
  if (!TAB_TITLES[tabName]) return;
  state.tab = tabName;
  document.querySelectorAll('[data-tab]').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.tab === tabName);
  });
  document.querySelectorAll('.tab-panel').forEach((panel) => {
    panel.classList.toggle('hidden', panel.id !== `tab-${tabName}`);
  });
  $('pageTitle').textContent = TAB_TITLES[tabName];
  if (tabName === 'qibla') drawQiblaCompass();
}

function drawMoonCanvas(phase) {
  const canvas = $('moonCanvas');
  if (!canvas) return;
  const ctx = canvas.getContext('2d');
  const w = canvas.width;
  const h = canvas.height;
  const cx = w / 2;
  const cy = h / 2;
  const r = w * 0.4;

  ctx.clearRect(0, 0, w, h);

  const grad = ctx.createRadialGradient(cx, cy, r * 0.7, cx, cy, r * 1.2);
  grad.addColorStop(0, 'rgba(124, 196, 255, 0.16)');
  grad.addColorStop(1, 'rgba(124, 196, 255, 0)');
  ctx.fillStyle = grad;
  ctx.beginPath();
  ctx.arc(cx, cy, r * 1.2, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = '#091229';
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.fill();

  const litColor = document.documentElement.dataset.theme === 'night' ? '#dbeafe' : '#f8fafc';
  ctx.fillStyle = litColor;

  const elong = phase.phaseAngleDegrees;
  const wax = elong <= 180;
  const k = Math.cos((elong * Math.PI) / 180);

  ctx.beginPath();
  for (let i = 0; i <= 48; i++) {
    const th = -Math.PI / 2 + (i / 48) * Math.PI;
    const x = cx + (wax ? 1 : -1) * r * Math.cos(th);
    const y = cy + r * Math.sin(th);
    if (i === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  }
  for (let i = 48; i >= 0; i--) {
    const th = -Math.PI / 2 + (i / 48) * Math.PI;
    ctx.lineTo(cx + (wax ? 1 : -1) * r * Math.cos(th) * k, cy + r * Math.sin(th));
  }
  ctx.closePath();
  ctx.fill();

  ctx.strokeStyle = 'rgba(148, 163, 184, 0.35)';
  ctx.lineWidth = 1.5;
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.stroke();
}

function drawMizanDial(targetAzimuthDeg) {
  const canvas = $('mizanCanvas');
  if (!canvas) return;
  const ctx = canvas.getContext('2d');
  const w = canvas.width;
  const h = canvas.height;
  const cx = w / 2;
  const cy = h / 2;
  const r = w * 0.4;
  const style = getComputedStyle(document.documentElement);
  const borderCol = style.getPropertyValue('--border').trim() || '#334270';
  const accentCol = style.getPropertyValue('--accent').trim() || '#7cc4ff';
  const goldCol = style.getPropertyValue('--gold').trim() || '#ffd166';
  const mutedCol = style.getPropertyValue('--muted').trim() || '#9eb0cf';

  ctx.clearRect(0, 0, w, h);
  ctx.strokeStyle = borderCol;
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.stroke();

  ctx.fillStyle = mutedCol;
  ctx.font = 'bold 11px sans-serif';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText('N', cx, cy - r - 11);
  ctx.fillText('E', cx + r + 11, cy);
  ctx.fillText('S', cx, cy + r + 11);
  ctx.fillText('W', cx - r - 11, cy);

  const headingRad = ((state.heading - 90) * Math.PI) / 180;
  ctx.strokeStyle = accentCol;
  ctx.lineWidth = 3;
  ctx.beginPath();
  ctx.moveTo(cx, cy);
  ctx.lineTo(cx + r * 0.72 * Math.cos(headingRad), cy + r * 0.72 * Math.sin(headingRad));
  ctx.stroke();

  const moonRad = ((targetAzimuthDeg - 90) * Math.PI) / 180;
  ctx.strokeStyle = goldCol;
  ctx.lineWidth = 4;
  ctx.beginPath();
  ctx.moveTo(cx, cy);
  ctx.lineTo(cx + r * 0.88 * Math.cos(moonRad), cy + r * 0.88 * Math.sin(moonRad));
  ctx.stroke();

  ctx.fillStyle = goldCol;
  ctx.beginPath();
  ctx.arc(cx + r * 0.88 * Math.cos(moonRad), cy + r * 0.88 * Math.sin(moonRad), 5, 0, Math.PI * 2);
  ctx.fill();

  const delta = Math.round((((targetAzimuthDeg - state.heading) + 540) % 360) - 180);
  $('mizanTargetAz').textContent = `${targetAzimuthDeg.toFixed(1)}°`;
  $('mizanLiveHeading').textContent = `${Math.round(state.heading)}°`;
  $('mizanDelta').textContent = `${delta >= 0 ? '+' : ''}${delta}°`;
}

function render30DayForecast(startDateObj) {
  const svg = $('forecastSvg');
  if (!svg) return;
  const pts = [];
  const dots = [];
  for (let i = 0; i < 30; i++) {
    const dt = new Date(startDateObj.getTime() + i * 86400000);
    const mp = calculateMoonPhase(dt);
    const x = 14 + (i / 29) * 572;
    const y = 152 - mp.fraction * 126;
    pts.push(`${x.toFixed(1)},${y.toFixed(1)}`);
    if (i % 7 === 0 || i === 29) {
      dots.push(`<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="4" fill="var(--gold)" />`);
      dots.push(`<text x="${x.toFixed(1)}" y="168" font-size="10" fill="var(--muted)" text-anchor="middle">D${i + 1}</text>`);
    }
  }
  svg.innerHTML = `
    <line x1="14" y1="26" x2="586" y2="26" stroke="var(--border)" stroke-dasharray="4 4" />
    <line x1="14" y1="89" x2="586" y2="89" stroke="var(--border)" stroke-dasharray="4 4" />
    <line x1="14" y1="152" x2="586" y2="152" stroke="var(--border)" />
    <polyline fill="none" stroke="var(--accent)" stroke-width="3" stroke-linecap="round" points="${pts.join(' ')}" />
    ${dots.join('')}
  `;
}

function render200YearChart(baseDateObj) {
  const svg = $('historySvg');
  if (!svg) return;
  const targetMonth = state.historyHijriMonth;
  const curHijri = getTabularHijriDate(baseDateObj.getFullYear(), baseDateObj.getMonth() + 1, baseDateObj.getDate());
  const startHijriYear = curHijri.year - 100;
  const endHijriYear = curHijri.year + 100;

  const counts = { A: 0, B: 0, C: 0, D: 0, E: 0, F: 0 };
  const sampleBars = [];

  for (let hYear = startHijriYear; hYear <= endHijriYear; hYear += 2) {
    // Approximate JD of 29th of previous Hijri month for tabular cycle
    const approxYearsOffset = hYear - curHijri.year + (targetMonth - curHijri.month) / 12;
    const sampleDate = new Date(baseDateObj.getTime() + approxYearsOffset * 354.367 * 86400000);
    const moon = calculateMoonAtSunset(
      sampleDate.getFullYear(),
      sampleDate.getMonth() + 1,
      sampleDate.getDate(),
      state.lat,
      state.lon,
      state.alt
    );
    counts[moon.visibilityCode] = (counts[moon.visibilityCode] || 0) + 1;
    sampleBars.push({ hYear, alt: moon.altitude, code: moon.visibilityCode });
  }

  const barW = 572 / sampleBars.length;
  const rects = sampleBars
    .map((b, idx) => {
      const h = Math.max(4, Math.min(120, Math.max(0, b.alt + 4) * 5));
      const x = 14 + idx * barW;
      const y = 148 - h;
      const color = b.code === 'A' || b.code === 'B' ? 'var(--ok)' : b.code === 'C' || b.code === 'D' ? 'var(--gold)' : 'var(--accent)';
      return `<rect x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${Math.max(2, barW - 1).toFixed(1)}" height="${h.toFixed(1)}" fill="${color}" rx="1" />`;
    })
    .join('');

  svg.innerHTML = `
    <line x1="14" y1="148" x2="586" y2="148" stroke="var(--border)" />
    ${rects}
    <text x="14" y="166" font-size="10" fill="var(--muted)">${startHijriYear} AH</text>
    <text x="300" y="166" font-size="10" fill="var(--muted)" text-anchor="middle">${curHijri.year} AH (Now)</text>
    <text x="586" y="166" font-size="10" fill="var(--muted)" text-anchor="end">${endHijriYear} AH</text>
  `;

  $('historySummary').textContent = `${HIJRI_MONTHS[targetMonth - 1]} (${startHijriYear}–${endHijriYear} AH): Naked-eye A/B=${counts.A + counts.B}, Optical C/D=${counts.C + counts.D}, Below limit E/F=${counts.E + counts.F}`;
}

function renderConvertersAndEvents(baseDateObj) {
  const gInput = $('convGregInput');
  if (gInput && !gInput.value) gInput.value = state.dateStr;
  const gDate = parseLocalDate(gInput ? gInput.value : state.dateStr);
  const gHijri = getTabularHijriDate(gDate.getFullYear(), gDate.getMonth() + 1, gDate.getDate());
  if ($('convGregOut')) $('convGregOut').textContent = gHijri.formatted;

  const hYearInput = Number($('convHijriYear')?.value || gHijri.year);
  const hMonthInput = Number($('convHijriMonth')?.value || gHijri.month);
  const hDayInput = Math.min(30, Math.max(1, Number($('convHijriDay')?.value || gHijri.day)));
  if ($('convHijriOut')) {
    const approxDays = Math.round(((hYearInput - 1) * 354.36667) + ((hMonthInput - 1) * 29.53059) + hDayInput);
    const epochUtc = Date.UTC(622, 6, 16) + approxDays * 86400000;
    const estDate = new Date(epochUtc);
    $('convHijriOut').textContent = estDate.toISOString().slice(0, 10);
  }

  const milestones = [
    { label: '1 Muharram (Hijri New Year)', m: 1, d: 1 },
    { label: '10 Muharram (Ashura)', m: 1, d: 10 },
    { label: '12 Rabi al-Awwal', m: 3, d: 12 },
    { label: '1 Ramadan (Start of Fasting)', m: 9, d: 1 },
    { label: '1 Shawwal (Eid al-Fitr)', m: 10, d: 1 },
    { label: '10 Dhu al-Hijjah (Eid al-Adha)', m: 12, d: 10 }
  ];

  const todayH = getTabularHijriDate(baseDateObj.getFullYear(), baseDateObj.getMonth() + 1, baseDateObj.getDate());
  const eventRows = milestones.map((ev) => {
    const targetYear = (ev.m > todayH.month || (ev.m === todayH.month && ev.d >= todayH.day)) ? todayH.year : todayH.year + 1;
    const approxDaysDiff = Math.round((targetYear - todayH.year) * 354.367 + (ev.m - todayH.month) * 29.53 + (ev.d - todayH.day));
    const estGreg = new Date(baseDateObj.getTime() + approxDaysDiff * 86400000).toISOString().slice(0, 10);
    return `
      <div class="entry-item">
        <div class="row" style="justify-content: space-between;">
          <strong>${escapeHtml(ev.label)}</strong>
          <span class="pill gold">${targetYear} AH</span>
        </div>
        <div class="topbar-sub">Est. Gregorian: ${estGreg} (~${Math.max(0, approxDaysDiff)} days)</div>
      </div>
    `;
  });
  if ($('islamicEventsList')) $('islamicEventsList').innerHTML = eventRows.join('');
}

function updateSkyCoverLinks() {
  const windy = `https://www.windy.com/?clouds,${state.lat.toFixed(3)},${state.lon.toFixed(3)},7`;
  const zoom = `https://zoom.earth/#view=${state.lat.toFixed(3)},${state.lon.toFixed(3)},7z/layers=clouds`;
  const windyCheck = validateSafeHttpsUrl(windy);
  const zoomCheck = validateSafeHttpsUrl(zoom);
  if ($('windyLink') && windyCheck.ok) $('windyLink').href = windyCheck.url;
  if ($('zoomEarthLink') && zoomCheck.ok) $('zoomEarthLink').href = zoomCheck.url;
  if ($('skyWeatherNote')) {
    $('skyWeatherNote').textContent = `Checking satellite cloud cover centered at ${state.lat.toFixed(2)}°, ${state.lon.toFixed(2)}°.`;
  }
}

function renderPrayerSection(dObj) {
  const prayers = calculatePrayerTimes({
    year: dObj.getFullYear(),
    month: dObj.getMonth() + 1,
    day: dObj.getDate(),
    lat: state.lat,
    lon: state.lon,
    altMeters: state.alt,
    methodKey: state.methodKey,
    asrMethod: state.asrMethod,
    highLat: state.highLat
  });

  const now = new Date();
  const nowHours = now.getHours() + now.getMinutes() / 60 + now.getSeconds() / 3600;
  const ordered = [
    ['Imsak', prayers.imsak, prayers.rawHours.imsak],
    ['Fajr', prayers.fajr, prayers.rawHours.fajr],
    ['Sunrise', prayers.sunrise, prayers.rawHours.sunrise],
    ['Dhuhr', prayers.dhuhr, prayers.rawHours.dhuhr],
    ['Asr', prayers.asr, prayers.rawHours.asr],
    ['Maghrib', prayers.maghrib, prayers.rawHours.maghrib],
    ['Isha', prayers.isha, prayers.rawHours.isha],
    ['Midnight', prayers.midnight, null],
    ['Last Third', prayers.lastThird, null]
  ];

  let nextItem = ordered.find((item) => item[2] !== null && item[2] > nowHours && item[0] !== 'Sunrise' && item[0] !== 'Imsak');
  let targetHours = nextItem ? nextItem[2] : ordered[1][2] + 24;
  if (!nextItem) nextItem = ordered[1];

  const diffSec = Math.max(0, Math.round((targetHours - nowHours) * 3600));
  const hh = String(Math.floor(diffSec / 3600)).padStart(2, '0');
  const mm = String(Math.floor((diffSec % 3600) / 60)).padStart(2, '0');
  const ss = String(diffSec % 60).padStart(2, '0');

  $('nextPrayerName').textContent = nextItem[0];
  $('nextPrayerClock').textContent = nextItem[1];
  $('nextPrayerCountdown').textContent = `in ${hh}h ${mm}m ${ss}s`;

  $('prayerGrid').innerHTML = ordered
    .map(([label, timeStr]) => `
      <div class="metric-box ${label === nextItem[0] ? 'highlight' : ''}">
        <div class="metric-k">${escapeHtml(label)}</div>
        <div class="metric-v">${escapeHtml(timeStr)}</div>
      </div>
    `)
    .join('');

  const mInfo = PRAYER_METHODS[state.methodKey] || PRAYER_METHODS.kemenag;
  $('prayerTelemetry').textContent =
    `${mInfo.label} • Asr: ${state.asrMethod === 'hanafi' ? 'Hanafi (2x)' : 'Standard (1x)'} • Elevation: ${Math.round(state.alt)}m • Horizon dip: ${prayers.dipDeg}° • Refraction: ${prayers.refractionArcmin}'`;
}

function renderMonthlySchedule(dObj) {
  if (!state.monthlyOpen) return;
  const rows = [];
  for (let i = 0; i < 30; i++) {
    const dt = new Date(dObj.getTime() + i * 86400000);
    const pt = calculatePrayerTimes({
      year: dt.getFullYear(),
      month: dt.getMonth() + 1,
      day: dt.getDate(),
      lat: state.lat,
      lon: state.lon,
      altMeters: state.alt,
      methodKey: state.methodKey,
      asrMethod: state.asrMethod,
      highLat: state.highLat
    });
    rows.push(`
      <tr>
        <td>${dt.toISOString().slice(0, 10)}</td>
        <td>${pt.imsak}</td>
        <td>${pt.fajr}</td>
        <td>${pt.sunrise}</td>
        <td>${pt.dhuhr}</td>
        <td>${pt.asr}</td>
        <td>${pt.maghrib}</td>
        <td>${pt.isha}</td>
      </tr>
    `);
  }
  $('monthlyPrayerBody').innerHTML = rows.join('');
}

function drawQiblaCompass() {
  const canvas = $('qiblaCanvas');
  if (!canvas) return;
  const q = calculateQibla(state.lat, state.lon);
  const delta = Math.round((((q.bearingDegrees - state.heading) + 540) % 360) - 180);

  $('qiblaMetrics').innerHTML = [
    ['Qibla Bearing', `${q.bearingDegrees}° ${q.cardinal}`],
    ['Distance (km)', `${q.distanceKm.toLocaleString()} km`],
    ['Distance (miles)', `${q.distanceMiles.toLocaleString()} mi`],
    ['Live Heading', `${Math.round(state.heading)}°`],
    ['Turn Delta', `${delta >= 0 ? '+' : ''}${delta}°`],
    ['Coordinates', `${state.lat.toFixed(3)}°, ${state.lon.toFixed(3)}°`]
  ]
    .map(([k, v]) => `<div class="metric-box"><div class="metric-k">${k}</div><div class="metric-v">${v}</div></div>`)
    .join('');

  const ctx = canvas.getContext('2d');
  const w = canvas.width;
  const h = canvas.height;
  const cx = w / 2;
  const cy = h / 2;
  const r = w * 0.4;
  const style = getComputedStyle(document.documentElement);
  const borderCol = style.getPropertyValue('--border').trim() || '#334270';
  const accentCol = style.getPropertyValue('--accent').trim() || '#7cc4ff';
  const goldCol = style.getPropertyValue('--gold').trim() || '#ffd166';
  const okCol = style.getPropertyValue('--ok').trim() || '#6ee7b7';
  const mutedCol = style.getPropertyValue('--muted').trim() || '#9eb0cf';

  ctx.clearRect(0, 0, w, h);

  ctx.strokeStyle = borderCol;
  ctx.lineWidth = 3;
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.stroke();

  const aligned = Math.abs(delta) <= 5;
  if (aligned) {
    ctx.strokeStyle = okCol;
    ctx.lineWidth = 6;
    ctx.beginPath();
    ctx.arc(cx, cy, r - 6, 0, Math.PI * 2);
    ctx.stroke();
  }

  ctx.save();
  ctx.translate(cx, cy);
  ctx.rotate((-state.heading * Math.PI) / 180);

  ctx.fillStyle = mutedCol;
  ctx.font = 'bold 13px sans-serif';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText('N', 0, -r + 16);
  ctx.fillText('E', r - 16, 0);
  ctx.fillText('S', 0, r - 16);
  ctx.fillText('W', -r + 16, 0);

  const qRad = ((q.bearingDegrees - 90) * Math.PI) / 180;
  ctx.strokeStyle = goldCol;
  ctx.lineWidth = 5;
  ctx.lineCap = 'round';
  ctx.beginPath();
  ctx.moveTo(0, 0);
  ctx.lineTo(r * 0.78 * Math.cos(qRad), r * 0.78 * Math.sin(qRad));
  ctx.stroke();

  ctx.fillStyle = goldCol;
  ctx.beginPath();
  ctx.arc(r * 0.78 * Math.cos(qRad), r * 0.78 * Math.sin(qRad), 7, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();

  ctx.fillStyle = accentCol;
  ctx.beginPath();
  ctx.arc(cx, cy, 5, 0, Math.PI * 2);
  ctx.fill();
}

function renderNotesAndLogs() {
  const search = ($('noteSearch')?.value || '').trim().toLowerCase();
  const sortOrder = $('noteSort')?.value || 'newest';
  const useFilter = Boolean($('useDateFilter')?.checked);
  const fFrom = $('filterFrom')?.value || '';
  const fTo = $('filterTo')?.value || '';

  const filtered = state.notes
    .filter((n) => {
      const datePart = String(n.date || n.createdAt || '').slice(0, 10);
      if (useFilter && ((fFrom && datePart < fFrom) || (fTo && datePart > fTo))) return false;
      if (search && !`${n.title} ${n.body}`.toLowerCase().includes(search)) return false;
      return true;
    })
    .sort((a, b) => {
      if (Boolean(b.pinned) !== Boolean(a.pinned)) return b.pinned ? 1 : -1;
      const da = String(a.date || a.createdAt);
      const db = String(b.date || b.createdAt);
      return sortOrder === 'oldest' ? da.localeCompare(db) : db.localeCompare(da);
    });

  $('notesList').innerHTML = filtered.length === 0
    ? `<div class="topbar-sub">No observation notes match your current filter.</div>`
    : filtered
        .map((n) => `
          <div class="entry-item">
            <div class="row" style="justify-content: space-between;">
              <div>
                <strong>${n.pinned ? '📌 ' : ''}${escapeHtml(n.title)}</strong>
                <div class="topbar-sub">${escapeHtml(String(n.date || n.createdAt).slice(0, 10))}</div>
              </div>
              <div class="row no-print">
                <button class="btn" data-pin-note="${escapeHtml(n.id)}">${n.pinned ? 'Unpin' : 'Pin'}</button>
                <button class="btn danger" data-del-note="${escapeHtml(n.id)}">Delete</button>
              </div>
            </div>
            <div>${escapeHtml(n.body)}</div>
          </div>
        `)
        .join('');

  $('sightingLogsList').innerHTML = state.logs.length === 0
    ? `<div class="topbar-sub">No Hilal sighting logs recorded yet.</div>`
    : state.logs
        .map((log) => `
          <div class="entry-item">
            <div class="row" style="justify-content: space-between;">
              <strong>${escapeHtml(log.date)} • ${escapeHtml(log.status)}</strong>
              <button class="btn danger no-print" data-del-log="${escapeHtml(log.id)}">Remove</button>
            </div>
            <div class="topbar-sub">Observer: ${escapeHtml(log.observer)} • Station: ${escapeHtml(log.station)} • Sky: ${escapeHtml(log.sky)}</div>
            <div class="topbar-sub">Alt ${log.altDeg}° | Az ${log.azDeg}° | Elong ${log.elongDeg}° | Yallop ${escapeHtml(log.yallop)}</div>
            ${log.notes ? `<div>${escapeHtml(log.notes)}</div>` : ''}
          </div>
        `)
        .join('');
}

function renderAll() {
  applyTheme();
  const dObj = parseLocalDate(state.dateStr);
  const hijri = getTabularHijriDate(dObj.getFullYear(), dObj.getMonth() + 1, dObj.getDate());
  const phase = calculateMoonPhase(dObj);
  const sunsetMoon = calculateMoonAtSunset(dObj.getFullYear(), dObj.getMonth() + 1, dObj.getDate(), state.lat, state.lon, state.alt);

  const layoutKind = window.innerWidth >= 1024 ? 'Desktop Browser' : window.innerWidth >= 840 ? 'Tablet Split-Rail' : 'Mobile Browser';
  $('gadgetStatus').textContent = `${layoutKind} • ${state.station} • Theme: ${state.themeMode.toUpperCase()}`;
  $('railStationSummary').textContent = `${state.station}\n${state.lat.toFixed(2)}°, ${state.lon.toFixed(2)}° (${Math.round(state.alt)}m)`;

  $('hijriLabel').textContent = hijri.formatted;
  $('stationLabel').textContent = `${state.station} (${state.lat.toFixed(3)}°, ${state.lon.toFixed(3)}°, ${Math.round(state.alt)}m)`;
  $('phaseTitle').textContent = `${phase.emoji} ${phase.phaseName}`;
  $('phaseSub').textContent = `Illumination ${phase.illuminationPercentage}% • Age ${phase.moonAgeDays}d • Zodiac: ${phase.zodiacSign}`;
  $('yallopBadge').textContent = `Yallop Class ${sunsetMoon.visibilityCode} — ${sunsetMoon.visibilityDescription}`;

  const special = phase.isSupermoon ? '🌕 Supermoon Window' : phase.isMicroMoon ? '🌕 Micromoon Window' : '';
  $('specialMoonBadge').textContent = special;
  $('specialMoonBadge').classList.toggle('hidden', !special);

  drawMoonCanvas(phase);
  drawMizanDial(sunsetMoon.azimuth);

  $('moonMetrics').innerHTML = [
    ['Moon Altitude', `${sunsetMoon.altitude}°`],
    ['Moon Azimuth', `${sunsetMoon.azimuth}°`],
    ['Elongation', `${sunsetMoon.elongation}°`],
    ['Lag Time', `${sunsetMoon.lagTimeMinutes} min`],
    ['Sunset / Moonset', `${sunsetMoon.sunsetStr} / ${sunsetMoon.moonsetStr}`],
    ['Distance', `${phase.distanceKm.toLocaleString()} km`],
    ['Age at Sunset', `${sunsetMoon.moonAgeHours} hrs`],
    ['Moon Illumination', `${sunsetMoon.illumination}%`]
  ]
    .map(([k, v]) => `<div class="metric-box"><div class="k">${k}</div><div class="v">${v}</div></div>`)
    .join('');

  render30DayForecast(dObj);
  render200YearChart(dObj);
  renderConvertersAndEvents(dObj);
  updateSkyCoverLinks();
  renderPrayerSection(dObj);
  renderMonthlySchedule(dObj);
  drawQiblaCompass();
  renderNotesAndLogs();

  $('gadgetTelemetry').textContent =
    `Viewport: ${window.innerWidth}×${window.innerHeight}px • DPR: ${window.devicePixelRatio || 1} • OS Dark Mode: ${window.matchMedia('(prefers-color-scheme: dark)').matches ? 'Dark' : 'Light'} • Touch Points: ${navigator.maxTouchPoints || 0}`;

  if ($('latInput')) $('latInput').value = String(state.lat);
  if ($('lonInput')) $('lonInput').value = String(state.lon);
  if ($('altInput')) $('altInput').value = String(state.alt);
}

function downloadTextFile(filename, content, mimeType) {
  const blob = new Blob([content], { type: mimeType });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = filename;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 1500);
}

function wireEvents() {
  document.querySelectorAll('[data-tab]').forEach((btn) => {
    btn.addEventListener('click', () => switchTab(btn.dataset.tab));
  });

  $('obsDate').value = state.dateStr;
  $('noteDate').value = state.dateStr;

  $('obsDate').addEventListener('change', (e) => {
    state.dateStr = e.target.value || todayIsoDate();
    renderAll();
  });

  $('todayBtn').addEventListener('click', () => {
    state.dateStr = todayIsoDate();
    $('obsDate').value = state.dateStr;
    renderAll();
  });

  $('historyMonthSelect').addEventListener('change', (e) => {
    state.historyHijriMonth = Number(e.target.value) || 9;
    render200YearChart(parseLocalDate(state.dateStr));
  });

  ['convGregInput', 'convHijriYear', 'convHijriMonth', 'convHijriDay'].forEach((id) => {
    $(id)?.addEventListener('input', () => renderConvertersAndEvents(parseLocalDate(state.dateStr)));
    $(id)?.addEventListener('change', () => renderConvertersAndEvents(parseLocalDate(state.dateStr)));
  });

  $('prayerMethod').value = state.methodKey;
  $('asrMethod').value = state.asrMethod;
  $('highLatRule').value = state.highLat;

  $('prayerMethod').addEventListener('change', (e) => {
    state.methodKey = e.target.value;
    persistPrayerPrefs();
    renderAll();
  });
  $('asrMethod').addEventListener('change', (e) => {
    state.asrMethod = e.target.value;
    persistPrayerPrefs();
    renderAll();
  });
  $('highLatRule').addEventListener('change', (e) => {
    state.highLat = e.target.value;
    persistPrayerPrefs();
    renderAll();
  });

  $('toggleMonthlyBtn').addEventListener('click', () => {
    state.monthlyOpen = !state.monthlyOpen;
    $('monthlyScheduleWrap').classList.toggle('hidden', !state.monthlyOpen);
    $('toggleMonthlyBtn').textContent = state.monthlyOpen ? 'Hide 30-Day Schedule' : 'Show 30-Day Schedule';
    renderMonthlySchedule(parseLocalDate(state.dateStr));
  });

  $('nightToggleBtn').addEventListener('click', toggleNightMode);
  document.querySelectorAll('[data-set-theme]').forEach((btn) => {
    btn.addEventListener('click', () => setThemeMode(btn.dataset.setTheme));
  });

  document.addEventListener('keydown', (e) => {
    if (e.shiftKey && e.key.toUpperCase() === 'N' && !['INPUT', 'TEXTAREA', 'SELECT'].includes(document.activeElement?.tagName)) {
      e.preventDefault();
      toggleNightMode();
    }
  });

  $('gpsBtn').addEventListener('click', () => {
    if (!navigator.geolocation) {
      $('gadgetStatus').textContent = 'Geolocation is unavailable in this browser.';
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        state.lat = Math.round(pos.coords.latitude * 10000) / 10000;
        state.lon = Math.round(pos.coords.longitude * 10000) / 10000;
        state.alt = Math.round(pos.coords.altitude || 0);
        state.station = 'Browser GPS';
        persistCoords();
        renderAll();
      },
      () => {
        $('gadgetStatus').textContent = 'GPS permission denied or unavailable — using saved station.';
      },
      { enableHighAccuracy: true, timeout: 8000 }
    );
  });

  $('applyCoordsBtn').addEventListener('click', () => {
    const lat = Number($('latInput').value);
    const lon = Number($('lonInput').value);
    const alt = Number($('altInput').value);
    if (!Number.isFinite(lat) || lat < -90 || lat > 90 || !Number.isFinite(lon) || lon < -180 || lon > 180) return;
    state.lat = lat;
    state.lon = lon;
    state.alt = Number.isFinite(alt) && alt >= 0 ? alt : 0;
    state.station = 'Custom Coordinates';
    persistCoords();
    renderAll();
  });

  $('compassSensorBtn').addEventListener('click', async () => {
    if (typeof DeviceOrientationEvent !== 'undefined' && typeof DeviceOrientationEvent.requestPermission === 'function') {
      const res = await DeviceOrientationEvent.requestPermission().catch(() => 'denied');
      if (res !== 'granted') {
        $('compassStatus').textContent = 'Compass sensor permission denied.';
        return;
      }
    }
    if (!state.compassActive) {
      state.compassActive = true;
      window.addEventListener('deviceorientation', (e) => {
        const heading = typeof e.webkitCompassHeading === 'number'
          ? e.webkitCompassHeading
          : e.alpha != null ? (360 - e.alpha + 360) % 360 : null;
        if (heading != null && Number.isFinite(heading)) {
          state.heading = heading;
          $('compassStatus').textContent = `Live gadget compass active: ${Math.round(heading)}°`;
          drawQiblaCompass();
          const dObj = parseLocalDate(state.dateStr);
          const sm = calculateMoonAtSunset(dObj.getFullYear(), dObj.getMonth() + 1, dObj.getDate(), state.lat, state.lon, state.alt);
          drawMizanDial(sm.azimuth);
        }
      });
    }
    $('compassStatus').textContent = 'Listening for device orientation updates...';
  });

  $('presetButtons').innerHTML = OBSERVATORY_PRESETS.map(
    (p, idx) => `<button class="btn" data-preset="${idx}">${escapeHtml(p.name)}</button>`
  ).join('');
  document.querySelectorAll('[data-preset]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const p = OBSERVATORY_PRESETS[Number(btn.dataset.preset)];
      if (!p) return;
      state.lat = p.lat;
      state.lon = p.lon;
      state.alt = p.alt;
      state.station = p.name;
      state.methodKey = p.method;
      $('prayerMethod').value = p.method;
      persistCoords();
      persistPrayerPrefs();
      renderAll();
    });
  });

  ['noteSearch', 'noteSort', 'useDateFilter', 'filterFrom', 'filterTo'].forEach((id) => {
    $(id)?.addEventListener('input', renderNotesAndLogs);
    $(id)?.addEventListener('change', renderNotesAndLogs);
  });

  document.querySelectorAll('[data-date-preset]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const p = btn.dataset.datePreset;
      if (p === 'all') {
        $('useDateFilter').checked = false;
      } else {
        const days = p === '7d' ? 7 : 30;
        const end = new Date();
        const start = new Date(end.getTime() - days * 86400000);
        $('filterFrom').value = start.toISOString().slice(0, 10);
        $('filterTo').value = end.toISOString().slice(0, 10);
        $('useDateFilter').checked = true;
      }
      renderNotesAndLogs();
    });
  });

  $('addNoteBtn').addEventListener('click', () => {
    const title = $('noteTitle').value.trim();
    const body = $('noteBody').value.trim();
    const date = $('noteDate').value || state.dateStr;
    if (!title) return;
    state.notes.unshift({
      id: `n_${Date.now()}`,
      title,
      body,
      date,
      pinned: false,
      createdAt: new Date().toISOString()
    });
    localStorage.setItem(STORAGE_KEYS.notes, JSON.stringify(state.notes));
    $('noteTitle').value = '';
    $('noteBody').value = '';
    renderNotesAndLogs();
  });

  $('notesList').addEventListener('click', (e) => {
    const pinId = e.target.closest('[data-pin-note]')?.dataset.pinNote;
    const delId = e.target.closest('[data-del-note]')?.dataset.delNote;
    if (pinId) {
      state.notes = state.notes.map((n) => (n.id === pinId ? { ...n, pinned: !n.pinned } : n));
      localStorage.setItem(STORAGE_KEYS.notes, JSON.stringify(state.notes));
      renderNotesAndLogs();
    } else if (delId) {
      state.notes = state.notes.filter((n) => n.id !== delId);
      localStorage.setItem(STORAGE_KEYS.notes, JSON.stringify(state.notes));
      renderNotesAndLogs();
    }
  });

  $('logSunsetBtn').addEventListener('click', () => {
    const observer = $('logObserver').value.trim() || 'Web Observer';
    const status = $('logStatus').value;
    const sky = $('logSkyCondition').value;
    const notes = $('logNotes').value.trim();
    const dObj = parseLocalDate(state.dateStr);
    const sm = calculateMoonAtSunset(dObj.getFullYear(), dObj.getMonth() + 1, dObj.getDate(), state.lat, state.lon, state.alt);
    state.logs.unshift({
      id: `l_${Date.now()}`,
      date: state.dateStr,
      observer,
      station: state.station,
      status,
      sky,
      notes,
      altDeg: sm.altitude,
      azDeg: sm.azimuth,
      elongDeg: sm.elongation,
      yallop: sm.visibilityCode
    });
    localStorage.setItem(STORAGE_KEYS.logs, JSON.stringify(state.logs));
    $('logNotes').value = '';
    renderNotesAndLogs();
  });

  $('sightingLogsList').addEventListener('click', (e) => {
    const delId = e.target.closest('[data-del-log]')?.dataset.delLog;
    if (delId) {
      state.logs = state.logs.filter((l) => l.id !== delId);
      localStorage.setItem(STORAGE_KEYS.logs, JSON.stringify(state.logs));
      renderNotesAndLogs();
    }
  });

  $('exportNotesCsvBtn').addEventListener('click', () => {
    const rows = [
      'Date,Pinned,Title,Notes',
      ...state.notes.map((n) => [csvSafeCell(n.date), csvSafeCell(n.pinned ? 'Yes' : 'No'), csvSafeCell(n.title), csvSafeCell(n.body)].join(','))
    ];
    downloadTextFile('cineluna_field_notes.csv', rows.join('\r\n'), 'text/csv;charset=utf-8;');
  });

  $('exportLogsCsvBtn').addEventListener('click', () => {
    const rows = [
      'Date,Observer,Station,Status,Sky,AltitudeDeg,AzimuthDeg,ElongationDeg,YallopClass,Notes',
      ...state.logs.map((l) =>
        [
          csvSafeCell(l.date), csvSafeCell(l.observer), csvSafeCell(l.station),
          csvSafeCell(l.status), csvSafeCell(l.sky), csvSafeCell(l.altDeg),
          csvSafeCell(l.azDeg), csvSafeCell(l.elongDeg), csvSafeCell(l.yallop),
          csvSafeCell(l.notes)
        ].join(',')
      )
    ];
    downloadTextFile('cineluna_sighting_logs.csv', rows.join('\r\n'), 'text/csv;charset=utf-8;');
  });

  $('exportIcsBtn').addEventListener('click', () => {
    const icsEsc = (s) => String(s || '').replace(/\\/g, '\\\\').replace(/;/g, '\\;').replace(/,/g, '\\,').replace(/\n/g, '\\n');
    const events = state.notes.map((n) => {
      const ymd = String(n.date || todayIsoDate()).replace(/-/g, '');
      return [
        'BEGIN:VEVENT',
        `UID:${icsEsc(n.id)}@cineluna.web`,
        `DTSTART;VALUE=DATE:${ymd}`,
        `SUMMARY:${icsEsc(n.title)}`,
        `DESCRIPTION:${icsEsc(n.body)}`,
        'END:VEVENT'
      ].join('\r\n');
    });
    const ics = ['BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//CineLuna Web Observatory//EN', ...events, 'END:VCALENDAR'].join('\r\n');
    downloadTextFile('cineluna_observations.ics', ics, 'text/calendar;charset=utf-8;');
  });

  $('printReportBtn').addEventListener('click', () => window.print());

  $('urlTestBtn').addEventListener('click', () => {
    const res = validateSafeHttpsUrl($('urlTestInput').value);
    $('urlTestResult').textContent = res.ok
      ? `Verified HTTPS link (${res.host}): ${res.url}`
      : res.reason;
    $('urlTestResult').className = res.ok ? 'pill ok' : 'pill gold';
  });

  window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', renderAll);
  window.addEventListener('resize', renderAll);
}

wireEvents();
renderAll();
setInterval(() => renderPrayerSection(parseLocalDate(state.dateStr)), 1000);
