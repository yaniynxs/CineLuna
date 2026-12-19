export const OBSERVATORY_PRESETS = [
  { id: 'jakarta', name: 'Jakarta, Indonesia', lat: -6.2088, lon: 106.8456, alt: 8, method: 'kemenag' },
  { id: 'makkah', name: 'Makkah, Saudi Arabia', lat: 21.4225, lon: 39.8262, alt: 277, method: 'ummAlQura' },
  { id: 'madinah', name: 'Madinah, Saudi Arabia', lat: 24.4672, lon: 39.6111, alt: 608, method: 'ummAlQura' },
  { id: 'cairo', name: 'Cairo, Egypt', lat: 30.0444, lon: 31.2357, alt: 23, method: 'egypt' },
  { id: 'istanbul', name: 'Istanbul, Turkey', lat: 41.0082, lon: 28.9784, alt: 40, method: 'diyanet' },
  { id: 'karachi', name: 'Karachi, Pakistan', lat: 24.8607, lon: 67.0011, alt: 10, method: 'karachi' },
  { id: 'london', name: 'London, UK', lat: 51.5072, lon: -0.1276, alt: 11, method: 'mwl' },
  { id: 'newyork', name: 'New York, USA', lat: 40.7128, lon: -74.006, alt: 10, method: 'isna' }
];

export const PRAYER_METHODS = {
  kemenag: { label: 'Kemenag / SIHAT (Indonesia)', fajr: 20.0, isha: 18.0, fixedIshaMin: 0 },
  mwl: { label: 'Muslim World League (MWL)', fajr: 18.0, isha: 17.0, fixedIshaMin: 0 },
  isna: { label: 'ISNA (North America)', fajr: 15.0, isha: 15.0, fixedIshaMin: 0 },
  egypt: { label: 'Egyptian General Authority', fajr: 19.5, isha: 17.5, fixedIshaMin: 0 },
  karachi: { label: 'University of Islamic Sciences, Karachi', fajr: 18.0, isha: 18.0, fixedIshaMin: 0 },
  ummAlQura: { label: 'Umm al-Qura (Makkah)', fajr: 18.5, isha: 0.0, fixedIshaMin: 90 },
  diyanet: { label: 'Diyanet İşleri (Turkey)', fajr: 18.0, isha: 17.0, fixedIshaMin: 0 },
  dubai: { label: 'Dubai / Gulf Region', fajr: 18.2, isha: 18.2, fixedIshaMin: 0 }
};

export const HIJRI_MONTHS = [
  'Muharram', 'Safar', "Rabi' al-Awwal", "Rabi' al-Thani",
  'Jumada al-Awwal', 'Jumada al-Thani', 'Rajab', "Sha'ban",
  'Ramadan', 'Shawwal', "Dhu al-Qi'dah", 'Dhu al-Hijjah'
];

const ZODIAC_SIGNS = [
  'Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo',
  'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces'
];

const LEAP_REMAINDERS = new Set([2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29]);

const rad = (d) => (d * Math.PI) / 180;
const deg = (r) => (r * 180) / Math.PI;
const modPos = (v, m) => ((v % m) + m) % m;
const clamp = (v, lo, hi) => Math.min(Math.max(v, lo), hi);

export function julianDay(year, month, day, hourDecimal = 12) {
  let y = year;
  let m = month;
  if (m <= 2) {
    y -= 1;
    m += 12;
  }
  const a = Math.floor(y / 100);
  const b = 2 - a + Math.floor(a / 4);
  return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5 + hourDecimal / 24;
}

export function getTabularHijriDate(year, month, day) {
  const jd = julianDay(year, month, day, 12);
  const hYear = Math.floor((30 * (jd - 1948439.5) + 10646) / 10631);
  const startJD = Math.floor((10631 * hYear - 10617) / 30) + 1948439.5;
  let rem = Math.max(0, Math.floor(jd - startJD));
  let hMonth = 1;
  const isLeap = LEAP_REMAINDERS.has(((hYear % 30) + 30) % 30);
  for (let i = 1; i <= 12; i++) {
    const len = i % 2 !== 0 ? 30 : i === 12 && isLeap ? 30 : 29;
    if (rem < len) {
      hMonth = i;
      break;
    }
    rem -= len;
  }
  const hDay = clamp(rem + 1, 1, 30);
  const monthName = HIJRI_MONTHS[hMonth - 1];
  return {
    day: hDay,
    month: hMonth,
    monthName,
    year: hYear,
    formatted: `${hDay} ${monthName} ${hYear} AH`
  };
}

export function formatDecimalHour(h) {
  if (!Number.isFinite(h)) return '--:--';
  const mins = Math.round(modPos(h, 24) * 60) % 1440;
  return `${String(Math.floor(mins / 60)).padStart(2, '0')}:${String(mins % 60).padStart(2, '0')}`;
}

function estimateSunsetHour(year, month, day, lat, lon) {
  const start = new Date(Date.UTC(year, 0, 1));
  const cur = new Date(Date.UTC(year, month - 1, day));
  const doy = Math.floor((cur - start) / 86400000) + 1;
  const dec = 23.45 * Math.sin(rad((360 / 365) * (doy - 80)));
  const latR = rad(clamp(lat, -89.9, 89.9));
  const decR = rad(dec);
  const cosProd = Math.cos(latR) * Math.cos(decR);
  let h = 90;
  if (Math.abs(cosProd) >= 1e-6) {
    const cosH = (Math.sin(rad(-0.833)) - Math.sin(latR) * Math.sin(decR)) / cosProd;
    h = cosH < -1 ? 180 : cosH > 1 ? 0 : deg(Math.acos(cosH));
  }
  const utcSunset = 12 - lon / 15 + h / 15;
  const localSunset = modPos(utcSunset + Math.round(lon / 15), 24);
  return localSunset >= 12.5 && localSunset <= 23.5 ? localSunset : 18.0;
}

export function calculateMoonPhase(dateObj) {
  const jd = dateObj.getTime() / 86400000 + 2440587.5;
  const d = jd - 2451545.0;
  const l = modPos(218.316 + 13.176396 * d, 360);
  const mm = modPos(134.963 + 13.064993 * d, 360);
  const ms = modPos(357.529 + 0.9856 * d, 360);
  const elongD = modPos(297.85 + 12.190749 * d, 360);
  const radMm = rad(mm);
  const radMs = rad(ms);
  const radD = rad(elongD);

  const lTrue = modPos(
    l + 6.289 * Math.sin(radMm) - 1.274 * Math.sin(radMm - 2 * radD) + 0.658 * Math.sin(2 * radD) - 0.214 * Math.sin(2 * radMm) - 0.185 * Math.sin(radMs),
    360
  );
  const distanceKm = 385001 - 20905 * Math.cos(radMm) - 3699 * Math.cos(2 * radD - radMm) - 2956 * Math.cos(2 * radD) - 569 * Math.cos(2 * radMm);
  const fraction = clamp(0.5 * (1 - Math.cos(radD)), 0, 1);
  const illuminationPercentage = Math.round(fraction * 1000) / 10;
  const moonAgeDays = Math.round((elongD / 360) * 29.530588853 * 10) / 10;

  let phaseName = 'New Moon';
  let emoji = '🌑';
  if (elongD < 11.25 || elongD >= 348.75) { phaseName = 'New Moon'; emoji = '🌑'; }
  else if (elongD < 78.75) { phaseName = 'Waxing Crescent'; emoji = '🌒'; }
  else if (elongD < 101.25) { phaseName = 'First Quarter'; emoji = '🌓'; }
  else if (elongD < 168.75) { phaseName = 'Waxing Gibbous'; emoji = '🌔'; }
  else if (elongD < 191.25) { phaseName = 'Full Moon'; emoji = '🌕'; }
  else if (elongD < 258.75) { phaseName = 'Waning Gibbous'; emoji = '🌖'; }
  else if (elongD < 281.25) { phaseName = 'Third Quarter'; emoji = '🌗'; }
  else { phaseName = 'Waning Crescent'; emoji = '🌘'; }

  const isFull = phaseName === 'Full Moon' || illuminationPercentage >= 95;
  const zodiacSign = ZODIAC_SIGNS[clamp(Math.floor(lTrue / 30), 0, 11)];
  return {
    phaseName,
    emoji,
    fraction,
    illuminationPercentage,
    moonAgeDays,
    phaseAngleDegrees: Math.round(elongD * 10) / 10,
    distanceKm: Math.round(distanceKm),
    isSupermoon: isFull && distanceKm <= 360000,
    isMicroMoon: isFull && distanceKm >= 405000,
    zodiacSign
  };
}

export function calculateMoonAtSunset(year, month, day, lat, lon, altMeters = 0) {
  const safeLat = clamp(lat, -89.9, 89.9);
  const safeLon = clamp(lon, -180, 180);
  const offset = Math.round(safeLon / 15);
  const localSunset = estimateSunsetHour(year, month, day, safeLat, safeLon);
  const jdSet = julianDay(year, month, day, localSunset - offset);
  const t = (jdSet - 2451545) / 36525;

  const sunMeanL = modPos(280.46646 + 36000.76983 * t, 360);
  const sunMeanM = modPos(357.52911 + 35999.05029 * t, 360);
  const sunLam = modPos(sunMeanL + 1.914602 * Math.sin(rad(sunMeanM)) + 0.020094 * Math.sin(rad(2 * sunMeanM)), 360);
  const eps = 23.439291 - 0.0130041 * t;
  const sunDec = deg(Math.asin(Math.sin(rad(eps)) * Math.sin(rad(sunLam))));
  const sunRA = modPos(deg(Math.atan2(Math.cos(rad(eps)) * Math.sin(rad(sunLam)), Math.cos(rad(sunLam)))), 360);

  const moonMeanL = modPos(218.316447 + 481267.88123 * t, 360);
  const moonMeanM = modPos(134.963396 + 477198.8675 * t, 360);
  const moonMeanF = modPos(93.272095 + 483202.0175 * t, 360);
  const moonLam = modPos(
    moonMeanL + 6.288774 * Math.sin(rad(moonMeanM)) + 1.274027 * Math.sin(rad(2 * moonMeanF - 2 * moonMeanM)) + 0.658314 * Math.sin(rad(2 * moonMeanF)) + 0.213618 * Math.sin(rad(2 * moonMeanM)),
    360
  );
  const moonBet = 5.128122 * Math.sin(rad(moonMeanF)) + 0.280602 * Math.sin(rad(moonMeanM + moonMeanF)) + 0.277693 * Math.sin(rad(moonMeanM - moonMeanF));
  const moonDec = deg(Math.asin(Math.sin(rad(moonBet)) * Math.cos(rad(eps)) + Math.cos(rad(moonBet)) * Math.sin(rad(eps)) * Math.sin(rad(moonLam))));
  const moonRA = modPos(deg(Math.atan2(Math.sin(rad(moonLam)) * Math.cos(rad(eps)) - Math.tan(rad(moonBet)) * Math.sin(rad(eps)), Math.cos(rad(moonLam)))), 360);

  const gmst = modPos(280.46061837 + 360.98564736629 * (jdSet - 2451545), 360);
  const lst = modPos(gmst + safeLon, 360);
  const sunHA = modPos(lst - sunRA, 360);
  const moonHA = modPos(lst - moonRA, 360);
  const latR = rad(safeLat);

  const sunAlt = deg(Math.asin(clamp(Math.sin(latR) * Math.sin(rad(sunDec)) + Math.cos(latR) * Math.cos(rad(sunDec)) * Math.cos(rad(sunHA)), -1, 1)));
  let moonAlt = deg(Math.asin(clamp(Math.sin(latR) * Math.sin(rad(moonDec)) + Math.cos(latR) * Math.cos(rad(moonDec)) * Math.cos(rad(moonHA)), -1, 1)));
  const moonAz = modPos(deg(Math.atan2(-Math.sin(rad(moonHA)), Math.tan(rad(moonDec)) * Math.cos(latR) - Math.sin(latR) * Math.cos(rad(moonHA)))), 360);

  const hp = 0.95;
  moonAlt -= hp * Math.cos(rad(moonAlt));
  moonAlt -= 0.0293 * Math.sqrt(Math.max(0, altMeters));
  if (moonAlt > -1.5) {
    moonAlt += (1.02 / Math.tan(rad(Math.max(0.01, moonAlt + 10.3 / (moonAlt + 5.11))))) / 60;
  }

  const elongation = deg(Math.acos(clamp(Math.sin(rad(sunDec)) * Math.sin(rad(moonDec)) + Math.cos(rad(sunDec)) * Math.cos(rad(moonDec)) * Math.cos(rad(sunRA - moonRA)), -1, 1)));
  const illumination = 50 * (1 - Math.cos(rad(elongation)));
  const moonAgeHours = (modPos(moonMeanL - sunMeanL, 360) / 360) * 29.53059 * 24;
  const lagTimeMinutes = Math.max(0, Math.floor(modPos(moonRA - sunRA, 360) * 4));

  const arcv = moonAlt - sunAlt;
  const w = Math.max(0, 0.27245 * hp * (1 - Math.cos(rad(elongation))) * 60);
  const arcvReq = 11.8371 - 6.3226 * w + 0.7319 * w ** 2 - 0.1018 * w ** 3;
  const q = (arcv - arcvReq) / 10;

  let code = 'F';
  let desc = 'Below Astronomical Threshold (Class F)';
  if (moonAlt < 0) { code = 'F'; desc = 'Invisible (Below Horizon)'; }
  else if (elongation < 7) { code = 'E'; desc = 'Invisible (Below 7° Danjon Limit)'; }
  else if (q > 0.216) { code = 'A'; desc = 'Easily Visible to Naked Eye (Class A)'; }
  else if (q > -0.06) { code = 'B'; desc = 'Visible to Naked Eye under Clear Skies (Class B)'; }
  else if (q > -0.16) { code = 'C'; desc = 'May Require Binoculars or Optical Aid (Class C)'; }
  else if (q > -0.232) { code = 'D'; desc = 'Visible with Astronomical Telescope Only (Class D)'; }
  else if (q > -0.293) { code = 'E'; desc = 'Not Visible with Conventional Telescope (Class E)'; }

  return {
    altitude: Math.round(moonAlt * 100) / 100,
    azimuth: Math.round(moonAz * 100) / 100,
    elongation: Math.round(elongation * 100) / 100,
    illumination: Math.round(illumination * 10) / 10,
    moonAgeHours: Math.round(moonAgeHours * 10) / 10,
    lagTimeMinutes,
    visibilityCode: code,
    visibilityDescription: desc,
    sunsetStr: formatDecimalHour(localSunset),
    moonsetStr: formatDecimalHour(localSunset + lagTimeMinutes / 60)
  };
}

export function calculatePrayerTimes({ year, month, day, lat, lon, altMeters = 0, methodKey = 'kemenag', asrMethod = 'standard', highLat = 'angleBased', tzHours }) {
  const mCfg = PRAYER_METHODS[methodKey] || PRAYER_METHODS.kemenag;
  const safeLat = clamp(lat, -89.9, 89.9);
  const safeLon = clamp(lon, -180, 180);
  const latR = rad(safeLat);
  const safeAlt = Math.max(0, altMeters);
  const tz = typeof tzHours === 'number' ? tzHours : -new Date(year, month - 1, day, 12).getTimezoneOffset() / 60;

  const dipDeg = 0.0347 * Math.sqrt(safeAlt);
  const press = 1013.25 * Math.pow(Math.max(0.1, 1 - 0.0000225577 * safeAlt), 5.25588);
  const refrArcmin = 34 * (press / 1013.25);
  const sunsetDep = refrArcmin / 60 + 16 / 60 + dipDeg;

  const solarEph = (jdVal) => {
    const d = jdVal - 2451545;
    const g = rad(modPos(357.529 + 0.98560028 * d, 360));
    const q = modPos(280.459 + 0.98564736 * d, 360);
    const l = rad(modPos(q + 1.915 * Math.sin(g) + 0.02 * Math.sin(2 * g), 360));
    const eps = rad(23.439 - 0.00000036 * d);
    const ra = modPos(deg(Math.atan2(Math.cos(eps) * Math.sin(l), Math.cos(l))), 360);
    let qRa = q - ra;
    if (qRa > 180) qRa -= 360;
    if (qRa < -180) qRa += 360;
    return { decRad: Math.asin(Math.sin(eps) * Math.sin(l)), eqMin: qRa * 4 };
  };

  const noonEph = solarEph(julianDay(year, month, day, 12));
  const dhuhr = 12 - safeLon / 15 - noonEph.eqMin / 60 + tz + 1.5 / 60;

  const solveHA = (altDeg, estHr) => {
    const eph = solarEph(julianDay(year, month, day, estHr - tz));
    const cosProd = Math.cos(latR) * Math.cos(eph.decRad);
    if (Math.abs(cosProd) < 1e-6) return NaN;
    const cosH = (Math.sin(rad(altDeg)) - Math.sin(latR) * Math.sin(eph.decRad)) / cosProd;
    return cosH >= -1 && cosH <= 1 ? deg(Math.acos(cosH)) : NaN;
  };

  const sunHA = solveHA(-sunsetDep, 6);
  const sunrise = Number.isNaN(sunHA) ? dhuhr - 6 : dhuhr - (solveHA(-sunsetDep, dhuhr - sunHA / 15) || sunHA) / 15;
  const sunset = Number.isNaN(sunHA) ? dhuhr + 6 : dhuhr + (solveHA(-sunsetDep, dhuhr + sunHA / 15) || sunHA) / 15;

  const fajrAlt = -(mCfg.fajr + dipDeg);
  const fajrHA0 = solveHA(fajrAlt, 4.5);
  let fajr;
  if (Number.isNaN(fajrHA0)) {
    const nightLen = 24 - (sunset - sunrise);
    if (highLat === 'middleOfNight') fajr = sunrise - nightLen / 2;
    else if (highLat === 'oneSeventh') fajr = sunrise - nightLen / 7;
    else if (highLat === 'angleBased') fajr = sunrise - (mCfg.fajr / 60) * nightLen;
    else fajr = sunrise - 1.5;
  } else {
    fajr = dhuhr - (solveHA(fajrAlt, dhuhr - fajrHA0 / 15) || fajrHA0) / 15;
  }

  const shadow = asrMethod === 'hanafi' ? 2 : 1;
  const asrEph = solarEph(julianDay(year, month, day, dhuhr + 3.25 - tz));
  const asrAlt = deg(Math.atan(1 / (shadow + Math.tan(Math.abs(latR - asrEph.decRad)))));
  const asrHA0 = solveHA(asrAlt, dhuhr + 3.25);
  const asr = Number.isNaN(asrHA0) ? dhuhr + 3 : dhuhr + (solveHA(asrAlt, dhuhr + asrHA0 / 15) || asrHA0) / 15;

  let isha;
  if (mCfg.fixedIshaMin > 0) {
    isha = sunset + mCfg.fixedIshaMin / 60;
  } else {
    const ishaAlt = -(mCfg.isha + dipDeg);
    const ishaHA0 = solveHA(ishaAlt, 19.5);
    if (Number.isNaN(ishaHA0)) {
      const nightLen = 24 - (sunset - sunrise);
      if (highLat === 'middleOfNight') isha = sunset + nightLen / 2;
      else if (highLat === 'oneSeventh') isha = sunset + nightLen / 7;
      else if (highLat === 'angleBased') isha = sunset + (mCfg.isha / 60) * nightLen;
      else isha = sunset + 1.5;
    } else {
      isha = dhuhr + (solveHA(ishaAlt, dhuhr + ishaHA0 / 15) || ishaHA0) / 15;
    }
  }

  const imsak = fajr - 10 / 60;
  const nightDur = modPos(fajr + 24 - sunset, 24);
  const midnight = modPos(sunset + nightDur / 2, 24);
  const lastThird = modPos(sunset + (nightDur * 2) / 3, 24);

  return {
    rawHours: { imsak, fajr, sunrise, dhuhr, asr, sunset, maghrib: sunset, isha },
    imsak: formatDecimalHour(imsak),
    fajr: formatDecimalHour(fajr),
    sunrise: formatDecimalHour(sunrise),
    dhuhr: formatDecimalHour(dhuhr),
    asr: formatDecimalHour(asr),
    sunset: formatDecimalHour(sunset),
    maghrib: formatDecimalHour(sunset),
    isha: formatDecimalHour(isha),
    midnight: formatDecimalHour(midnight),
    lastThird: formatDecimalHour(lastThird),
    dipDeg: Math.round(dipDeg * 1000) / 1000,
    refractionArcmin: Math.round(refrArcmin * 10) / 10
  };
}

export function calculateQibla(lat, lon) {
  const kLat = rad(21.422487);
  const kLon = rad(39.826206);
  const l1 = rad(clamp(lat, -90, 90));
  const o1 = rad(clamp(lon, -180, 180));
  const dLon = kLon - o1;
  const bearing = modPos(deg(Math.atan2(Math.sin(dLon), Math.cos(l1) * Math.tan(kLat) - Math.sin(l1) * Math.cos(dLon))), 360);
  const dLat = kLat - l1;
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(l1) * Math.cos(kLat) * Math.sin(dLon / 2) ** 2;
  const distanceKm = 6371 * 2 * Math.atan2(Math.sqrt(Math.max(0, a)), Math.sqrt(Math.max(0, 1 - a)));
  const cardinals = ['N', 'NNE', 'NE', 'ENE', 'E', 'ESE', 'SE', 'SSE', 'S', 'SSW', 'SW', 'WSW', 'W', 'WNW', 'NW', 'NNW'];
  const cardinal = cardinals[Math.floor((bearing + 11.25) / 22.5) % 16];
  return {
    bearingDegrees: Math.round(bearing * 10) / 10,
    distanceKm: Math.round(distanceKm),
    distanceMiles: Math.round(distanceKm * 0.621371),
    cardinal
  };
}
