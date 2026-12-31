(function () {
  'use strict';

  // Fallback mock when previewed in desktop browser outside Android WebView
  var N = window.Native || {
    load: function () { return localStorage.getItem('swagat_settings') || '{}'; },
    save: function (j) { localStorage.setItem('swagat_settings', j); },
    consumeWelcome: function () { return false; },
    play: function () {},
    stop: function () {},
    pickPhoto: function () { alert('Photo picker is available on Android device.'); },
    pickAudio: function () { alert('Audio picker is available on Android device.'); },
    pickSpin: function () { alert('360 photo picker is available on Android device.'); },
    spin: function () { return '[]'; },
    removeSpin: function () {},
    photo: function () { return ''; },
    hasAudio: function () { return false; },
    removePhoto: function () {},
    removeAudio: function () {},
    apps: function () {
      return JSON.stringify([
        { n: 'Google Maps', p: 'com.google.android.apps.maps', c: 'Maps' },
        { n: 'Spotify', p: 'com.spotify.music', c: 'Music' },
        { n: 'Phone', p: 'com.android.dialer', c: 'Phone' },
        { n: 'YouTube Music', p: 'com.google.android.apps.youtube.music', c: 'YTMusic' }
      ]);
    },
    icon: function () { return ''; },
    openApp: function (p) { alert('Launching ' + p + ' (Android)'); },
    open: function (what) { console.log('Open:', what); },
    media: function (action) { console.log('Media:', action); },
    isHome: function () { return false; },
    setHome: function () {},
    editing: function () {},
    is24h: function () { return false; },
    version: function () { return '2.0-ignis'; }
  };

  var D = {
    name: 'Imran',
    message: '{greeting}, {name}. Welcome back!',
    sound: 'chime_voice',
    carSub: 'MARUTI SUZUKI',
    carName: 'RITZ',
    plate: '',
    welcomeGap: 1,
    askedHome: false,
    saverAfter: 120,
    saverMessage: 'Hello {name}.',
    byeMessage: 'Bye {name}, see you soon.',
    tripStart: Date.now()
  };

  var OPTS = {
    sound: { chime_voice: 'Chime + voice', voice: 'Voice', cabin: 'Flight style', chime: 'Chime', audio: 'My audio', off: 'Off' },
    welcomeGap: { 0: 0, 1: 1, 5: 5, 30: 30 },
    saverAfter: { 0: 0, 30: 30, 120: 120, 300: 300 }
  };

  var S = {}, saved = {}, k, photo = N.photo(), timers = [], idle, mode = '', paused = false;
  var spin = JSON.parse(N.spin() || '[]'), fi = 0, dragX = null;

  try { saved = JSON.parse(N.load()) || {}; } catch (e) {}
  for (k in D) S[k] = saved.hasOwnProperty(k) ? saved[k] : D[k];

  function $(i) { return document.getElementById(i); }
  function save() { N.save(JSON.stringify(S)); }
  function esc(s) { return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/"/g, '&quot;'); }
  function greeting() {
    var h = new Date().getHours();
    return h >= 4 && h < 12 ? 'Good morning' : h >= 12 && h < 17 ? 'Good afternoon' : 'Good evening';
  }
  function fill(t) {
    return String(t).replace(/\{name\}/g, function () { return S.name; }).replace(/\{greeting\}/g, greeting());
  }

  // Silver Maruti Suzuki Ritz SVG with Black Spoiler & Black Wheel Caps
  function ritzSvg() {
    return '<svg viewBox="0 0 640 310" xmlns="http://www.w3.org/2000/svg">' +
      '<defs>' +
        '<linearGradient id="silverBody" x1="0" y1="0" x2="0" y2="1">' +
          '<stop offset="0%" stop-color="#e5e9f0"/>' +
          '<stop offset="42%" stop-color="#b4bcc8"/>' +
          '<stop offset="78%" stop-color="#7c8594"/>' +
          '<stop offset="100%" stop-color="#4e5561"/>' +
        '</linearGradient>' +
        '<linearGradient id="glassGrad" x1="0" y1="0" x2="1" y2="1">' +
          '<stop offset="0%" stop-color="#2c3442"/>' +
          '<stop offset="100%" stop-color="#0f131a"/>' +
        '</linearGradient>' +
        '<radialGradient id="headlightGlow" cx="0.5" cy="0.5" r="0.5">' +
          '<stop offset="0%" stop-color="#ffffff" stop-opacity="0.95"/>' +
          '<stop offset="100%" stop-color="#93c5fd" stop-opacity="0"/>' +
        '</radialGradient>' +
      '</defs>' +
      // Ground shadow
      '<ellipse cx="320" cy="264" rx="235" ry="22" fill="rgba(0,0,0,0.85)"/>' +
      // Glossy Black Rear Roof Spoiler
      '<path d="M472 78 L528 72 L536 86 L486 92 Z" fill="#111318" stroke="#2d323d" stroke-width="1.5"/>' +
      // Main Silver Ritz Hatchback Body
      '<path d="M98 188 Q94 148 132 132 L195 118 L248 74 Q274 60 326 60 L432 62 Q478 64 504 108 L528 152 Q540 164 538 194 L528 214 Q520 222 496 222 L120 222 Q98 220 98 188 Z" fill="url(#silverBody)"/>' +
      // Windows
      '<path d="M210 120 L254 78 Q276 68 322 68 L322 122 Z" fill="url(#glassGrad)"/>' +
      '<path d="M334 68 L422 70 Q456 72 478 106 L486 122 L334 122 Z" fill="url(#glassGrad)"/>' +
      // Door crease & body line
      '<path d="M185 152 L485 138" stroke="#646d7a" stroke-width="2" fill="none" opacity="0.7"/>' +
      '<path d="M185 194 L475 188" stroke="#474e59" stroke-width="2.5" fill="none" opacity="0.6"/>' +
      // Front Grille & Suzuki-style emblem
      '<path d="M98 164 L132 162 L138 186 L102 188 Z" fill="#14171f"/>' +
      '<circle cx="116" cy="174" r="4" fill="#d1d5db"/>' +
      // Headlight
      '<path d="M114 140 Q142 132 168 140 L152 154 L112 152 Z" fill="#e0f2fe"/>' +
      '<ellipse cx="136" cy="145" rx="22" ry="12" fill="url(#headlightGlow)"/>' +
      // Rear Taillight
      '<path d="M510 124 L530 144 L524 166 L504 156 Z" fill="#ef4444"/>' +
      // Front Wheel + Matte Black Wheel Cap
      '<g transform="translate(184,218)">' +
        '<circle r="40" fill="#0d0f13"/>' +
        '<circle r="27" fill="#181b22" stroke="#374151" stroke-width="2"/>' +
        '<circle r="19" fill="#111318"/>' +
        '<circle r="6" fill="#2d333f"/>' +
        '<path d="M0-22 L0 22 M-22 0 L22 0 M-15-15 L15 15 M-15 15 L15-15" stroke="#262b35" stroke-width="3"/>' +
      '</g>' +
      // Rear Wheel + Matte Black Wheel Cap
      '<g transform="translate(454,218)">' +
        '<circle r="40" fill="#0d0f13"/>' +
        '<circle r="27" fill="#181b22" stroke="#374151" stroke-width="2"/>' +
        '<circle r="19" fill="#111318"/>' +
        '<circle r="6" fill="#2d333f"/>' +
        '<path d="M0-22 L0 22 M-22 0 L22 0 M-15-15 L15 15 M-15 15 L15-15" stroke="#262b35" stroke-width="3"/>' +
      '</g>' +
    '</svg>';
  }

  function car() {
    if (spin.length) {
      return '<img class="spin" alt="My car 360" src="' + spin[fi % spin.length] + '">';
    }
    if (photo) {
      return '<img alt="My car" src="' + photo + '">';
    }
    return ritzSvg();
  }

  function toArabicDigits(s) {
    return String(s).replace(/\d/g, function (d) { return '٠١٢٣٤٥٦٧٨٩'[d]; });
  }

  function tick() {
    var d = new Date(), h = d.getHours(), m = ('0' + d.getMinutes()).slice(-2);
    var tStr = toArabicDigits((N.is24h() ? h : (h % 12 || 12)) + ':' + m);
    $('clock').textContent = tStr;
    if (mode === 'saver') $('sClock').textContent = tStr;
  }

  function home() {
    $('homeCar').innerHTML = car();
    $('carSub').textContent = S.carSub || 'MARUTI SUZUKI';
    $('carName').textContent = S.carName || 'RITZ';
    tick();
  }

  function arm() {
    clearTimeout(idle);
    if (!paused && !mode && S.saverAfter > 0 && $('settings').className.indexOf('hidden') > 0 && $('drawer').className.indexOf('hidden') > 0) {
      idle = setTimeout(saver, S.saverAfter * 1000);
    }
  }

  function later(ms, f) { timers.push(setTimeout(f, ms)); }
  function end() {
    timers.forEach(clearTimeout);
    timers = [];
    mode = '';
    $('show').className = 'overlay hidden';
    arm();
  }

  function openOverlay(type, head, sub) {
    end();
    clearTimeout(idle);
    mode = type;
    $('showCar').innerHTML = car();
    $('head').textContent = head;
    $('sub').textContent = sub;
    $('sClock').textContent = '';
    $('show').className = 'overlay ' + type;
  }

  function panel(id) {
    end();
    N.stop();
    ['settings', 'drawer'].forEach(function (p) { $(p).classList.toggle('hidden', p !== id); });
    N.editing(id === 'settings');
    if (!id) home();
    arm();
  }

  function welcome() {
    panel('');
    S.tripStart = Date.now();
    save();
    var line = fill(S.message);
    openOverlay('welcome dim', line, S.carSub + ' ' + S.carName);
    mode = 'welcome';
    later(250, function () {
      $('show').classList.remove('dim');
      N.play(S.sound, S.sound === 'cabin' ? 'Welcome aboard, Captain ' + S.name + '. Please fasten your seat belt.' : line);
    });
    later(5500, end);
  }

  function saver() {
    openOverlay('saver', S.name, 'Tap to return');
    tick();
    if (S.saverMessage) N.play('voice', fill(S.saverMessage));
  }

  function sync() {
    Array.prototype.forEach.call(document.querySelectorAll('[data-key]'), function (e) {
      var key = e.getAttribute('data-key');
      if (e.tagName === 'INPUT') { e.value = S[key] || ''; return; }
      e.innerHTML = Object.keys(OPTS[key]).map(function (v) {
        return '<div class="btn' + (String(S[key]) === v ? ' on' : '') + '" data-val="' + v + '">' + (key === 'sound' ? OPTS[key][v] : v) + '</div>';
      }).join('');
    });
    $('info').textContent = 'My audio: ' + (N.hasAudio() ? 'added' : 'none') + ' | Home screen: ' + (N.isHome() ? 'on' : 'off') + ' | Swagat ' + N.version();
  }

  function apps() {
    var list = JSON.parse(N.apps() || '[]');
    panel('drawer');
    $('grid').innerHTML = list.map(function (a, i) {
      return '<div class="tile" data-app="' + i + '"><img alt="" src="' + N.icon(a.p, a.c) + '"><span>' + esc(a.n) + '</span></div>';
    }).join('');
    $('grid').onclick = function (e) {
      var t = e.target.closest('[data-app]');
      if (t) {
        var a = list[t.getAttribute('data-app')];
        panel('');
        N.openApp(a.p, a.c);
      }
    };
  }

  var ACT = {
    settings: function () { panel('settings'); sync(); },
    done: function () { if (!S.name) S.name = D.name; save(); panel(''); },
    close: function () { panel(''); },
    apps: apps,
    preview: welcome,
    audio: function () { N.pickAudio(); },
    spin: function () { N.pickSpin(); },
    nospin: function () { N.removeSpin(); spin = []; home(); },
    noaudio: function () { N.removeAudio(); if (S.sound === 'audio') S.sound = D.sound; save(); sync(); },
    photo: function () { N.pickPhoto(); },
    nophoto: function () { N.removePhoto(); photo = ''; home(); },
    home: function () { N.setHome(!N.isHome()); sync(); },
    android: function () { N.open('android'); }
  };

  document.addEventListener('click', function (e) {
    var el = e.target.closest('[data-do],[data-open],[data-media],[data-val]');
    if (!el) return;
    arm();
    if (el.hasAttribute('data-do')) {
      var act = el.getAttribute('data-do');
      if (ACT[act]) ACT[act]();
    } else if (el.hasAttribute('data-open')) {
      document.querySelectorAll('.nav-item').forEach(function (n) { n.classList.remove('active'); });
      if (el.classList.contains('nav-item')) el.classList.add('active');
      N.open(el.getAttribute('data-open'));
    } else if (el.hasAttribute('data-media')) {
      N.media(el.getAttribute('data-media'));
    } else if (el.hasAttribute('data-val')) {
      var p = el.closest('[data-key]');
      if (p) {
        var key = p.getAttribute('data-key');
        var v = el.getAttribute('data-val');
        S[key] = isNaN(Number(v)) ? v : Number(v);
        save();
        sync();
      }
    }
  });

  document.addEventListener('input', function (e) {
    if (e.target.hasAttribute('data-key')) {
      S[e.target.getAttribute('data-key')] = e.target.value;
      save();
    }
  });

  $('homeCar').addEventListener('click', welcome);
  $('show').addEventListener('click', end);

  home();
  setInterval(tick, 10000);
  if (N.consumeWelcome()) welcome();
  arm();
})();
