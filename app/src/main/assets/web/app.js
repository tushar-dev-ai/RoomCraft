(() => {
  'use strict';

  const STORAGE_KEY = 'roomcraft_web_state_v1';
  const STUDIO_DRAFT_KEY = 'roomcraft_web_studio_draft_v1';
  const WIZARD_DRAFT_KEY = 'roomcraft_web_wizard_draft_v1';
  const GENESIS_HASH = '0'.repeat(64);
  const ARCHIVE_DAYS = 90;

  const LIMITS = {
    projects: 50,
    ideas: 100,
    dailyWrites: 150,
    furniture: 40,
  };

  const COUNTRIES = [
    { code: 'US', label: 'United States', currency: 'USD', rate: 1.0, locale: 'en-US' },
    { code: 'GB', label: 'United Kingdom', currency: 'GBP', rate: 0.79, locale: 'en-GB' },
    { code: 'EU', label: 'Europe', currency: 'EUR', rate: 0.92, locale: 'de-DE' },
    { code: 'IN', label: 'India', currency: 'INR', rate: 84.0, locale: 'en-IN' },
    { code: 'JP', label: 'Japan', currency: 'JPY', rate: 154.0, locale: 'ja-JP' },
    { code: 'CA', label: 'Canada', currency: 'CAD', rate: 1.38, locale: 'en-CA' },
    { code: 'AU', label: 'Australia', currency: 'AUD', rate: 1.53, locale: 'en-AU' },
  ];

  const ROOM_TYPES = ['LIVING', 'BEDROOM', 'KITCHEN', 'DINING', 'OFFICE', 'STUDIO'];
  const STYLE_PRESETS = [
    { key: 'JAPANDI', label: 'Japandi', wallHex: '#F7F5F0', floor: '#E2CCA9' },
    { key: 'ORGANIC_MODERN', label: 'Organic', wallHex: '#EDE6DA', floor: '#E4DDD1' },
    { key: 'SCANDINAVIAN', label: 'Nordic', wallHex: '#F5F7F6', floor: '#E2CCA9' },
    { key: 'TERRACOTTA_WARM', label: 'Terracotta', wallHex: '#EFE0D6', floor: '#C98A6C' },
    { key: 'MID_CENTURY', label: 'Mid-Century', wallHex: '#F1ECE3', floor: '#8F6B4E' },
  ];

  const WALL_SWATCHES = ['#F7F5F0', '#EDE6DA', '#E3E8E2', '#EFE0D6', '#F1ECE3', '#DCD7CE'];
  const PIECE_SWATCHES = ['#DDD3C4', '#B85D3B', '#8FA592', '#A77D52', '#6C8292', '#3E3832', '#DFB870'];

  const FURNITURE_CATALOG = [
    { kind: 'SOFA', label: 'Sofa', w: 2.2, d: 0.95, hex: '#D9CFC1', cost: 1450 },
    { kind: 'ARMCHAIR', label: 'Armchair', w: 0.85, d: 0.85, hex: '#B85D3B', cost: 520 },
    { kind: 'COFFEE_TABLE', label: 'Coffee Table', w: 1.2, d: 0.65, hex: '#B08963', cost: 480 },
    { kind: 'RUG', label: 'Area Rug', w: 2.8, d: 1.9, hex: '#A3B3A1', cost: 390 },
    { kind: 'BED', label: 'Queen Bed', w: 1.65, d: 2.05, hex: '#8FA592', cost: 1250 },
    { kind: 'DINING_TABLE', label: 'Dining Table', w: 1.8, d: 0.95, hex: '#A77D52', cost: 1100 },
    { kind: 'DESK', label: 'Work Desk', w: 1.4, d: 0.65, hex: '#9C7A56', cost: 540 },
    { kind: 'ISLAND', label: 'Island', w: 2.1, d: 0.95, hex: '#C7A479', cost: 2100 },
    { kind: 'PLANT', label: 'Olive Tree', w: 0.6, d: 0.6, hex: '#5F7E62', cost: 140 },
    { kind: 'LAMP', label: 'Floor Lamp', w: 0.45, d: 0.45, hex: '#DFB870', cost: 210 },
  ];

  const INSPIRATIONS = [
    {
      key: 'japandi_living',
      title: 'Arched Limewash Lounge',
      subtitle: 'Low linen sofa, sculpted oak table & arched daylight',
      roomType: 'LIVING',
      style: 'JAPANDI',
      image: 'images/living-japandi.jpg',
      width: 5.4,
      length: 4.2,
      wallHex: '#F7F5F0',
      floorHex: '#E2CCA9',
      budget: 3850,
      palette: ['#F7F5F0', '#D9CFC1', '#B85D3B', '#5F7E62'],
      furniture: [
        { uid: 'p1', kind: 'RUG', label: 'Jute Rug', x: 1.3, y: 1.15, w: 2.8, d: 1.9, rot: 0, hex: '#C9B99F', cost: 390 },
        { uid: 'p2', kind: 'SOFA', label: 'Linen Sofa', x: 1.6, y: 0.75, w: 2.25, d: 0.92, rot: 0, hex: '#DDD3C4', cost: 1450 },
        { uid: 'p3', kind: 'COFFEE_TABLE', label: 'Oak Table', x: 2.1, y: 1.95, w: 1.2, d: 0.65, rot: 0, hex: '#B08963', cost: 480 },
        { uid: 'p4', kind: 'ARMCHAIR', label: 'Bouclé Chair', x: 0.55, y: 2.1, w: 0.85, d: 0.85, rot: 35, hex: '#B85D3B', cost: 520 },
        { uid: 'p5', kind: 'PLANT', label: 'Olive Tree', x: 4.35, y: 0.55, w: 0.6, d: 0.6, rot: 0, hex: '#5F7E62', cost: 140 },
        { uid: 'p6', kind: 'LAMP', label: 'Paper Lamp', x: 0.55, y: 0.6, w: 0.45, d: 0.45, rot: 0, hex: '#E7C582', cost: 210 },
      ],
    },
    {
      key: 'terracotta_kitchen',
      title: 'Fluted Oak & Zellige Kitchen',
      subtitle: 'Warm terracotta tile, honed travertine & brushed brass',
      roomType: 'KITCHEN',
      style: 'TERRACOTTA_WARM',
      image: 'images/kitchen-terracotta.jpg',
      width: 5.0,
      length: 3.8,
      wallHex: '#EFE0D6',
      floorHex: '#C98A6C',
      budget: 6400,
      palette: ['#EFE0D6', '#B85D3B', '#C7A479', '#C28E36'],
      furniture: [
        { uid: 'k1', kind: 'ISLAND', label: 'Oak Island', x: 1.45, y: 1.45, w: 2.1, d: 0.95, rot: 0, hex: '#C7A479', cost: 2100 },
        { uid: 'k2', kind: 'DINING_TABLE', label: 'Breakfast Nook', x: 3.4, y: 2.35, w: 1.2, d: 0.8, rot: 90, hex: '#A77D52', cost: 1100 },
        { uid: 'k3', kind: 'PLANT', label: 'Herb Planter', x: 4.05, y: 0.45, w: 0.55, d: 0.55, rot: 0, hex: '#5F7E62', cost: 140 },
      ],
    },
    {
      key: 'sage_bedroom',
      title: 'Sage Linen Sanctuary',
      subtitle: 'Pale oak bed, woven bouclé bench & lantern glow',
      roomType: 'BEDROOM',
      style: 'SCANDINAVIAN',
      image: 'images/bedroom-sage.jpg',
      width: 4.4,
      length: 3.8,
      wallHex: '#E3E8E2',
      floorHex: '#E2CCA9',
      budget: 2950,
      palette: ['#E3E8E2', '#8FA592', '#D7B78E', '#F7F5F0'],
      furniture: [
        { uid: 'b1', kind: 'RUG', label: 'Wool Rug', x: 0.8, y: 1.1, w: 2.8, d: 2.0, rot: 0, hex: '#DFD8CA', cost: 390 },
        { uid: 'b2', kind: 'BED', label: 'Oak Queen Bed', x: 1.38, y: 0.35, w: 1.65, d: 2.05, rot: 0, hex: '#8FA592', cost: 1250 },
        { uid: 'b3', kind: 'LAMP', label: 'Paper Lantern', x: 3.45, y: 1.25, w: 0.45, d: 0.45, rot: 0, hex: '#EAD092', cost: 210 },
      ],
    },
    {
      key: 'open_studio',
      title: 'Sunlit Open-Plan Loft',
      subtitle: 'Flowing living, dining & sleeping zones on herringbone oak',
      roomType: 'STUDIO',
      style: 'ORGANIC_MODERN',
      image: 'images/hero-studio.jpg',
      width: 7.4,
      length: 5.4,
      wallHex: '#EDE6DA',
      floorHex: '#D7B78E',
      budget: 8200,
      palette: ['#EDE6DA', '#4F6D5A', '#C7A479', '#32302E'],
      furniture: [
        { uid: 's1', kind: 'RUG', label: 'Sage Rug', x: 0.55, y: 0.65, w: 2.8, d: 2.0, rot: 0, hex: '#8FA592', cost: 390 },
        { uid: 's2', kind: 'SOFA', label: 'Bouclé Sofa', x: 0.85, y: 0.85, w: 2.2, d: 0.92, rot: 0, hex: '#E7DFD2', cost: 1450 },
        { uid: 's3', kind: 'ISLAND', label: 'Kitchen Bar', x: 3.85, y: 1.35, w: 0.95, d: 2.1, rot: 0, hex: '#9C7856', cost: 2100 },
        { uid: 's4', kind: 'BED', label: 'Loft Bed', x: 5.25, y: 0.6, w: 1.65, d: 2.0, rot: 0, hex: '#7C917D', cost: 1250 },
        { uid: 's5', kind: 'DINING_TABLE', label: 'Dining Nook', x: 1.15, y: 3.65, w: 1.5, d: 0.95, rot: 0, hex: '#A77D52', cost: 1100 },
        { uid: 's6', kind: 'DESK', label: 'Studio Desk', x: 5.2, y: 3.85, w: 1.4, d: 0.65, rot: 0, hex: '#8A715A', cost: 540 },
      ],
    },
  ];

  const TOUR_STEPS = [
    { badge: 'STUDIO · 1/4', title: 'Welcome to RoomCraft Web', body: 'Drag furniture directly on the floor plan, switch between 2D Plan, Styled, and Isometric 3D views, and track live budget totals.' },
    { badge: 'COMMAND · 2/4', title: 'Press Ctrl+K anytime', body: 'Open the command palette from any view to jump straight to rooms, toggle units, switch country currency, or run archive cleanup.' },
    { badge: 'WORKFLOW · 3/4', title: 'Search, filter & bulk edit', body: 'Filter layouts by room type, style, starred, or archived state. Use Select mode to star, archive, or delete multiple rooms together.' },
    { badge: 'TRUST · 4/4', title: 'Signed links & audit chain', body: 'Generate 60-minute signed share URLs, check link safety, monitor quotas, and verify the tamper-evident SHA-256 activity log.' },
  ];

  const APPROVED_HOSTS = new Set([
    'roomcraft.app', 'share.roomcraft.app', 'firebase.google.com', 'googleapis.com', 'android.com',
  ]);

  const EPHEMERAL_SIGNING_KEY = (() => {
    const k = 'roomcraft_web_hmac_secret';
    let s = localStorage.getItem(k);
    if (!s) {
      const bytes = new Uint8Array(24);
      if (window.crypto && crypto.getRandomValues) crypto.getRandomValues(bytes);
      s = Array.from(bytes).map((b) => b.toString(16).padStart(2, '0')).join('');
      localStorage.setItem(k, s);
    }
    return s;
  })();

  function defaultState() {
    const now = Date.now();
    return {
      profile: { name: 'Designer', unitSystem: 'METRIC', country: 'US' },
      projects: [
        {
          id: 'proj_japandi_1',
          name: 'Arched Limewash Lounge',
          roomType: 'LIVING',
          style: 'JAPANDI',
          width: 5.4,
          length: 4.2,
          wallHex: '#F7F5F0',
          floorHex: '#E2CCA9',
          favorite: true,
          archived: false,
          notes: 'Soft north-facing daylight with oak joinery.',
          updatedAt: now - 3600 * 1000 * 4,
          furniture: structuredClone(INSPIRATIONS[0].furniture),
        },
        {
          id: 'proj_loft_2',
          name: 'Sunlit Open-Plan Loft',
          roomType: 'STUDIO',
          style: 'ORGANIC_MODERN',
          width: 7.4,
          length: 5.4,
          wallHex: '#EDE6DA',
          floorHex: '#D7B78E',
          favorite: false,
          archived: false,
          notes: 'Zoning living, dining, and loft sleep area.',
          updatedAt: now - 3600 * 1000 * 24 * 3,
          furniture: structuredClone(INSPIRATIONS[3].furniture),
        },
      ],
      savedIdeas: ['japandi_living'],
      auditLogs: [],
      dailyWrites: { date: todayIso(), count: 0 },
      completedJobs: 1,
      coalescedReads: 0,
      tourDone: false,
    };
  }

  function todayIso() {
    return new Date().toISOString().slice(0, 10);
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return defaultState();
      const parsed = JSON.parse(raw);
      return { ...defaultState(), ...parsed };
    } catch {
      return defaultState();
    }
  }

  function saveState() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  }

  async function sha256Hex(text) {
    if (window.crypto && crypto.subtle) {
      const data = new TextEncoder().encode(text);
      const buf = await crypto.subtle.digest('SHA-256', data);
      return Array.from(new Uint8Array(buf)).map((b) => b.toString(16).padStart(2, '0')).join('');
    }
    // Lightweight fallback hash for restricted non-secure contexts
    let h = 2166136261;
    for (let i = 0; i < text.length; i++) {
      h ^= text.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return (h >>> 0).toString(16).padStart(64, '0');
  }

  let state = loadState();
  let liveEvents = [];
  let activeRoute = 'site';
  let activeFilters = { search: '', roomType: null, style: null, starred: false, archived: false };
  let ideasTab = 'curated';
  let ideasCategory = null;
  let selectionMode = false;
  let selectedIds = new Set();

  // Studio runtime state
  let studioDraft = null;
  let studioViewMode = 'STYLED';
  let studioSnap = true;
  let selectedPieceUid = null;
  let undoStack = [];
  let redoStack = [];
  let draggingUid = null;
  let dragOffset = { x: 0, y: 0 };

  // Wizard state
  let wizardDraft = loadWizardDraft();
  let tourIndex = 0;

  // Marketing website state
  let sitePreviewKey = INSPIRATIONS[0].key;
  let sitePreviewMode = 'STYLED';
  let billingCycle = 'MONTHLY';

  const PLANS = [
    {
      id: 'starter',
      badge: 'Free Forever',
      name: 'Starter',
      monthlyUsd: 0,
      desc: 'Plan single rooms or your apartment right in the browser.',
      features: [
        '2D Plan, Styled & Iso 3D views',
        'Up to 10 saved room layouts',
        'Autosaved browser drafts',
        'Ctrl+K command palette',
      ],
      cta: 'Start Free',
      featured: false,
      run: () => navigate('home'),
    },
    {
      id: 'studio_pro',
      badge: 'Most Popular',
      name: 'Studio Pro',
      monthlyUsd: 12,
      desc: 'For homeowners renovating multiple rooms and independent stylists.',
      features: [
        'Up to 50 active & archived layouts',
        '60-min expiring signed share links',
        '7-region currency & date formatting',
        'Hash-chained activity log & Trust Center',
      ],
      cta: 'Try in Web Studio',
      featured: true,
      run: () => navigate('home'),
    },
    {
      id: 'teams',
      badge: 'Studios & Firms',
      name: 'Teams',
      monthlyUsd: 32,
      desc: 'Multi-region hosting and cloud team workflows when you deploy.',
      features: [
        'Shared client blueprint archives',
        'Admin gateway & device session controls',
        'Priority job pools & live event stream',
        'Dedicated static + cloud deployment guide',
      ],
      cta: 'Join Release Updates',
      featured: false,
      run: () => scrollToSiteSection('earlyAccessSection'),
    },
  ];

  function loadWizardDraft() {
    try {
      const raw = localStorage.getItem(WIZARD_DRAFT_KEY);
      if (raw) return JSON.parse(raw);
    } catch {}
    return { step: 0, name: '', roomType: 'LIVING', style: 'JAPANDI', width: 5.2, length: 4.0, wallHex: '#F7F5F0', notes: '' };
  }

  function persistWizardDraft() {
    localStorage.setItem(WIZARD_DRAFT_KEY, JSON.stringify(wizardDraft));
  }

  function currentCountry() {
    return COUNTRIES.find((c) => c.code === state.profile.country) || COUNTRIES[0];
  }

  function formatMoney(usd) {
    const c = currentCountry();
    return new Intl.NumberFormat(c.locale, {
      style: 'currency',
      currency: c.currency,
      maximumFractionDigits: 0,
    }).format(Math.round(Number(usd || 0) * c.rate));
  }

  function formatDate(ms) {
    const c = currentCountry();
    return new Intl.DateTimeFormat(c.locale, { dateStyle: 'medium' }).format(new Date(ms));
  }

  function formatDateTime(ms) {
    const c = currentCountry();
    return new Intl.DateTimeFormat(c.locale, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(ms));
  }

  function formatDims(w, l) {
    if (state.profile.unitSystem === 'METRIC') return `${w.toFixed(1)} × ${l.toFixed(1)} m`;
    return `${(w * 3.28084).toFixed(1)} × ${(l * 3.28084).toFixed(1)} ft`;
  }

  function formatArea(w, l) {
    const sqm = w * l;
    if (state.profile.unitSystem === 'METRIC') return `${sqm.toFixed(1)} m²`;
    return `${Math.round(sqm * 10.7639)} ft²`;
  }

  function estimateBudget(furniture) {
    return (furniture || []).reduce((sum, item) => sum + (item.cost || 450), 0);
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(showToast._t);
    showToast._t = setTimeout(() => el.classList.add('hidden'), 2600);
  }

  function pushEvent(category, message) {
    liveEvents.unshift({ category, message, ts: Date.now() });
    liveEvents = liveEvents.slice(0, 20);
    state.completedJobs += 1;
    renderLiveEvents();
  }

  function consumeQuota() {
    if (state.dailyWrites.date !== todayIso()) {
      state.dailyWrites = { date: todayIso(), count: 0 };
    }
    if (state.dailyWrites.count >= LIMITS.dailyWrites) {
      showToast(`Daily save limit reached (${LIMITS.dailyWrites}/day)`);
      return false;
    }
    state.dailyWrites.count += 1;
    return true;
  }

  async function appendAudit(eventType, summary) {
    const prevHash = state.auditLogs.length ? state.auditLogs[0].entryHash : GENESIS_HASH;
    const seq = state.auditLogs.length ? state.auditLogs[0].seq + 1 : 1;
    const entryHash = await sha256Hex(`${prevHash}|web|${eventType}|${summary}|${seq}`);
    state.auditLogs.unshift({ seq, eventType, summary, prevHash, entryHash, ts: Date.now() });
    state.auditLogs = state.auditLogs.slice(0, 60);
    saveState();
    pushEvent('Audit', summary);
    if (activeRoute === 'security') renderSecurity();
  }

  async function verifyAuditChain() {
    if (!state.auditLogs.length) return true;
    const asc = [...state.auditLogs].sort((a, b) => a.seq - b.seq);
    let expectedPrev = asc[0].seq === 1 ? GENESIS_HASH : null;
    for (const e of asc) {
      if (expectedPrev && e.prevHash !== expectedPrev) return false;
      const hash = await sha256Hex(`${e.prevHash}|web|${e.eventType}|${e.summary}|${e.seq}`);
      if (hash !== e.entryHash) return false;
      expectedPrev = e.entryHash;
    }
    return true;
  }

  function validateExternalUrl(raw) {
    try {
      const url = new URL(raw.trim());
      if (url.protocol !== 'https:') return { ok: false, reason: 'Blocked: only HTTPS links are allowed.' };
      if (url.username || url.password) return { ok: false, reason: 'Blocked: embedded credentials are not allowed.' };
      const host = url.hostname.toLowerCase();
      if (host === 'localhost' || /^(\d{1,3}\.){3}\d{1,3}$/.test(host) || host.includes(':')) {
        return { ok: false, reason: 'Blocked: private or IP-literal hosts are not permitted.' };
      }
      const allowed = [...APPROVED_HOSTS].some((d) => host === d || host.endsWith(`.${d}`));
      if (!allowed) return { ok: false, reason: `Blocked: "${host}" is not on the approved HTTPS allowlist.` };
      return { ok: true, reason: `Approved secure link (${host})` };
    } catch {
      return { ok: false, reason: 'Invalid URL format.' };
    }
  }

  async function createSignedShareLink(projectId, ttlMinutes = 60) {
    const exp = Date.now() + ttlMinutes * 60 * 1000;
    const payload = `${projectId}|${exp}`;
    const sig = (await sha256Hex(`${EPHEMERAL_SIGNING_KEY}|${payload}`)).slice(0, 32);
    return `https://share.roomcraft.app/plan?id=${encodeURIComponent(projectId)}&exp=${exp}&sig=${sig}`;
  }

  async function verifySignedShareLink(raw) {
    try {
      const url = new URL(raw.trim());
      if (url.protocol !== 'https:' || url.hostname !== 'share.roomcraft.app') {
        return { ok: false, reason: 'Not a RoomCraft signed share link.' };
      }
      const id = url.searchParams.get('id');
      const exp = Number(url.searchParams.get('exp'));
      const sig = url.searchParams.get('sig');
      if (!id || !exp || !sig) return { ok: false, reason: 'Missing signature parameters.' };
      if (Date.now() > exp) return { ok: false, reason: 'Link has expired.' };
      const expected = (await sha256Hex(`${EPHEMERAL_SIGNING_KEY}|${id}|${exp}`)).slice(0, 32);
      if (sig !== expected) return { ok: false, reason: 'Invalid signature — link may be altered.' };
      const mins = Math.max(1, Math.round((exp - Date.now()) / 60000));
      return { ok: true, reason: `Valid signed link (expires in ~${mins} min)` };
    } catch {
      return { ok: false, reason: 'Invalid signed link URL.' };
    }
  }

  function clearEl(el) {
    while (el.firstChild) el.removeChild(el.firstChild);
  }

  function el(tag, attrs = {}, children = []) {
    const node = document.createElement(tag);
    Object.entries(attrs).forEach(([k, v]) => {
      if (k === 'className') node.className = v;
      else if (k === 'text') node.textContent = v;
      else if (k.startsWith('on') && typeof v === 'function') node.addEventListener(k.slice(2).toLowerCase(), v);
      else node.setAttribute(k, v);
    });
    children.forEach((c) => c && node.appendChild(c));
    return node;
  }

  // Routing via hash deep links
  function navigate(route, pushHash = true) {
    if (route === 'create') {
      openCreateWizard();
      return;
    }
    if (route === 'palette') {
      openPalette();
      return;
    }
    if (route.startsWith('studio/')) {
      const id = route.slice('studio/'.length);
      const proj = state.projects.find((p) => p.id === id);
      if (proj) {
        openProjectInStudio(proj);
        activeRoute = 'studio';
      } else {
        activeRoute = 'home';
      }
    } else {
      activeRoute = ['site', 'home', 'ideas', 'security', 'profile', 'studio'].includes(route) ? route : 'site';
    }
    if (pushHash) window.location.hash = activeRoute === 'studio' && studioDraft ? `#studio/${studioDraft.id}` : `#${activeRoute}`;
    renderRoute();
  }

  function renderRoute() {
    document.getElementById('viewSite').classList.toggle('hidden', activeRoute !== 'site');
    document.getElementById('viewApp').classList.toggle('hidden', activeRoute === 'site');

    ['Home', 'Studio', 'Ideas', 'Security', 'Profile'].forEach((name) => {
      const tab = document.getElementById(`tab${name}`);
      if (tab) tab.classList.toggle('hidden', activeRoute !== name.toLowerCase());
    });

    document.querySelectorAll('.nav-btn[data-route]').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.route === activeRoute);
    });
    const bottomNav = document.getElementById('mobileBottomNav');
    if (bottomNav) {
      bottomNav.classList.toggle('hidden', activeRoute === 'site');
      bottomNav.querySelectorAll('.mb-nav-btn[data-route]').forEach((btn) => {
        btn.classList.toggle('active', btn.dataset.route === activeRoute);
      });
    }

    if (activeRoute === 'site') renderSiteShowcase();
    if (activeRoute === 'home') renderHome();
    if (activeRoute === 'studio') renderStudio();
    if (activeRoute === 'ideas') renderIdeas();
    if (activeRoute === 'security') renderSecurity();
    if (activeRoute === 'profile') renderProfile();
  }

  function closeMobileDrawer() {
    const drawer = document.getElementById('mobileNavDrawer');
    const btn = document.getElementById('mobileMenuBtn');
    if (drawer) drawer.classList.add('hidden');
    if (btn) btn.setAttribute('aria-expanded', 'false');
  }

  function scrollToSiteSection(sectionId) {
    closeMobileDrawer();
    if (activeRoute !== 'site') {
      navigate('site');
      setTimeout(() => {
        const target = document.getElementById(sectionId);
        if (target) target.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }, 60);
    } else {
      const target = document.getElementById(sectionId);
      if (target) target.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  }

  // Marketing showcase, live preview & pricing
  function renderSiteShowcase() {
    const grid = document.getElementById('siteShowcaseGrid');
    clearEl(grid);
    INSPIRATIONS.forEach((insp) => {
      const dots = el('div', { className: 'palette-dots' },
        insp.palette.map((hex) => el('span', { className: 'palette-dot', style: `background:${hex};` }))
      );
      const btn = el('button', {
        className: 'btn btn-outline',
        text: 'Try in Web Studio',
        onClick: () => createFromInspiration(insp),
      });
      const card = el('article', { className: 'showcase-card' }, [
        el('img', { src: insp.image, alt: insp.title }),
        el('div', { className: 'showcase-body' }, [
          el('span', { className: 'eyebrow', text: insp.roomType }),
          el('h3', { text: insp.title, style: 'font-size:19px;' }),
          el('p', { className: 'project-sub', text: insp.subtitle }),
          el('div', { style: 'display:flex; justify-content:space-between; align-items:center; margin:4px 0;' }, [
            el('span', { className: 'project-highlight', text: formatMoney(insp.budget) }),
            dots,
          ]),
          btn,
        ]),
      ]);
      grid.appendChild(card);
    });
    renderSitePreview();
    renderSitePricing();
    const badge = document.getElementById('footerLocaleBadge');
    if (badge) {
      const c = currentCountry();
      badge.textContent = `${c.code} · ${c.currency}`;
    }
  }

  function renderSitePreview() {
    const canvas = document.getElementById('sitePreviewCanvas');
    if (!canvas) return;
    const insp = INSPIRATIONS.find((i) => i.key === sitePreviewKey) || INSPIRATIONS[0];
    document.getElementById('sitePreviewTag').textContent = `${insp.style.replace('_', ' ')} · ${insp.roomType}`;
    document.getElementById('sitePreviewTitle').textContent = insp.title;
    document.getElementById('sitePreviewDesc').textContent = insp.subtitle;
    document.getElementById('sitePreviewBudget').textContent = formatMoney(insp.budget);

    document.querySelectorAll('#heroPreviewModes button[data-pmode]').forEach((b) => {
      b.classList.toggle('active', b.dataset.pmode === sitePreviewMode);
    });

    const presetRow = document.getElementById('sitePreviewPresets');
    clearEl(presetRow);
    INSPIRATIONS.forEach((item) => {
      presetRow.appendChild(el('button', {
        className: `chip ${item.key === sitePreviewKey ? 'active' : ''}`,
        text: item.title.split(' ').slice(0, 2).join(' '),
        onClick: () => {
          sitePreviewKey = item.key;
          renderSitePreview();
        },
      }));
    });

    drawRoomScene(canvas, insp, sitePreviewMode, null);
  }

  function renderSitePricing() {
    const sel = document.getElementById('siteCountrySelect');
    if (sel && !sel.options.length) {
      COUNTRIES.forEach((c) => {
        const opt = el('option', { value: c.code, text: `${c.label} (${c.currency})` });
        sel.appendChild(opt);
      });
    }
    if (sel) sel.value = state.profile.country;

    const monthlyBtn = document.getElementById('billingMonthlyBtn');
    const yearlyBtn = document.getElementById('billingYearlyBtn');
    if (monthlyBtn) monthlyBtn.classList.toggle('active', billingCycle === 'MONTHLY');
    if (yearlyBtn) yearlyBtn.classList.toggle('active', billingCycle === 'YEARLY');

    const grid = document.getElementById('pricingGrid');
    if (!grid) return;
    clearEl(grid);
    PLANS.forEach((plan) => {
      const priceUsd = billingCycle === 'YEARLY' ? Math.round(plan.monthlyUsd * 0.8) : plan.monthlyUsd;
      const list = el('ul', { className: 'check-list' }, plan.features.map((f) => el('li', { text: f })));
      grid.appendChild(el('article', { className: `price-card ${plan.featured ? 'featured' : ''}` }, [
        el('span', { className: 'eyebrow', text: plan.badge }),
        el('h3', { text: plan.name, style: 'font-size:24px;' }),
        el('div', { className: 'price-amount' }, [
          document.createTextNode(priceUsd === 0 ? formatMoney(0) : formatMoney(priceUsd)),
          el('span', { text: priceUsd === 0 ? ' / forever' : (billingCycle === 'YEARLY' ? ' / mo · billed yearly' : ' / mo') }),
        ]),
        el('p', { className: 'project-sub', text: plan.desc, style: 'font-size:13px;' }),
        list,
        el('button', {
          className: `btn ${plan.featured ? 'btn-primary' : 'btn-outline'}`,
          text: plan.cta,
          style: 'margin-top:auto;',
          onClick: plan.run,
        }),
      ]));
    });
  }

  function createFromInspiration(insp) {
    if (state.projects.length >= LIMITS.projects) {
      showToast(`Layout limit reached (${LIMITS.projects} max)`);
      return;
    }
    if (!consumeQuota()) return;
    const proj = {
      id: `proj_${Date.now().toString(36)}`,
      name: insp.title,
      roomType: insp.roomType,
      style: insp.style,
      width: insp.width,
      length: insp.length,
      wallHex: insp.wallHex,
      floorHex: insp.floorHex,
      favorite: false,
      archived: false,
      notes: insp.subtitle,
      updatedAt: Date.now(),
      furniture: structuredClone(insp.furniture),
    };
    state.projects.unshift(proj);
    saveState();
    appendAudit('PROJECT_CREATED', `Created "${proj.name}" from blueprint`);
    openProjectInStudio(proj);
    navigate(`studio/${proj.id}`);
  }

  // Home Dashboard
  function renderHome() {
    document.getElementById('homeGreeting').textContent = `Hello, ${state.profile.name.split(' ')[0] || 'Designer'}`;
    document.getElementById('homeUnitBtn').textContent = state.profile.unitSystem === 'METRIC' ? 'm²' : 'ft²';
    document.getElementById('bulkToggleBtn').textContent = selectionMode ? 'Done' : 'Select';

    // Autosaved draft restore banner
    const savedDraft = getStoredStudioDraft();
    const banner = document.getElementById('restoreDraftBanner');
    banner.classList.toggle('hidden', !savedDraft);
    if (savedDraft) {
      document.getElementById('restoreDraftLabel').textContent = `${savedDraft.name} (${savedDraft.furniture.length} pcs)`;
    }

    // Materialized Summary
    const active = state.projects.filter((p) => !p.archived);
    const archived = state.projects.filter((p) => p.archived);
    const areaSqm = active.reduce((s, p) => s + p.width * p.length, 0);
    const totalBudget = active.reduce((s, p) => s + estimateBudget(p.furniture), 0);

    const metrics = document.getElementById('summaryMetrics');
    clearEl(metrics);
    [
      ['Active Layouts', String(active.length)],
      ['Planned Area', state.profile.unitSystem === 'METRIC' ? `${areaSqm.toFixed(0)} m²` : `${Math.round(areaSqm * 10.7639)} ft²`],
      ['Est. Total Budget', formatMoney(totalBudget)],
    ].forEach(([label, val]) => {
      metrics.appendChild(el('div', { className: 'stat-card' }, [
        el('div', { className: 'stat-label', text: label }),
        el('div', { className: 'stat-value', text: val }),
      ]));
    });

    // Filter chips
    const chips = document.getElementById('homeFilterChips');
    clearEl(chips);
    const addChip = (label, isActive, onClick) => {
      chips.appendChild(el('button', { className: `chip ${isActive ? 'active' : ''}`, text: label, onClick }));
    };
    addChip(`Active (${active.length})`, !activeFilters.archived, () => { activeFilters.archived = false; selectedIds.clear(); renderHome(); });
    addChip(`Archived (${archived.length})`, activeFilters.archived, () => { activeFilters.archived = true; selectedIds.clear(); renderHome(); });
    addChip('★ Starred', activeFilters.starred, () => { activeFilters.starred = !activeFilters.starred; renderHome(); });
    ROOM_TYPES.forEach((rt) => addChip(rt, activeFilters.roomType === rt, () => {
      activeFilters.roomType = activeFilters.roomType === rt ? null : rt;
      renderHome();
    }));

    // Bulk bar
    const bulkBar = document.getElementById('bulkActionBar');
    bulkBar.classList.toggle('hidden', !selectionMode || selectedIds.size === 0);
    document.getElementById('bulkCountLabel').textContent = `${selectedIds.size} selected`;
    document.getElementById('bulkArchiveBtn').textContent = activeFilters.archived ? 'Restore' : 'Archive';

    const q = activeFilters.search.trim().toLowerCase();
    const list = state.projects.filter((p) =>
      p.archived === activeFilters.archived &&
      (!activeFilters.starred || p.favorite) &&
      (!activeFilters.roomType || p.roomType === activeFilters.roomType) &&
      (!q || p.name.toLowerCase().includes(q) || p.roomType.toLowerCase().includes(q) || p.style.toLowerCase().includes(q))
    );

    const grid = document.getElementById('projectsGrid');
    clearEl(grid);
    if (!list.length) {
      grid.appendChild(el('div', { className: 'panel-card' }, [
        el('h3', { text: 'No layouts match these filters' }),
        el('p', { className: 'project-sub', text: 'Create a new room or reset your filter chips to see saved layouts.' }),
        el('button', {
          className: 'btn btn-outline',
          text: 'Reset Filters',
          onClick: () => {
            activeFilters = { search: '', roomType: null, style: null, starred: false, archived: false };
            document.getElementById('homeSearchInput').value = '';
            renderHome();
          },
        }),
      ]));
      return;
    }

    list.forEach((proj) => {
      const selected = selectedIds.has(proj.id);
      const mini = el('canvas', { className: 'mini-plan', width: '156', height: '156' });
      drawMiniPlan(mini, proj);

      const card = el('article', {
        className: `project-card ${selected ? 'selected' : ''}`,
        onClick: () => {
          if (selectionMode) {
            if (selected) selectedIds.delete(proj.id); else selectedIds.add(proj.id);
            renderHome();
          } else {
            openProjectInStudio(proj);
            navigate(`studio/${proj.id}`);
          }
        },
      }, [
        el('div', { className: 'project-card-top' }, [
          mini,
          el('div', { className: 'project-meta' }, [
            el('h3', { text: proj.name }),
            el('div', { className: 'project-sub', text: `${proj.roomType} · ${proj.style}` }),
            el('div', { className: 'project-highlight', text: `${formatArea(proj.width, proj.length)} · ${formatMoney(estimateBudget(proj.furniture))}` }),
            el('div', { className: 'project-sub', text: `${formatDate(proj.updatedAt)} · ${proj.furniture.length} pcs` }),
          ]),
        ]),
        el('div', { className: 'card-actions' }, [
          el('span', { className: 'project-sub', text: selectionMode ? (selected ? '✓ Selected' : 'Tap to select') : 'Click to edit' }),
          el('div', { className: 'nav-actions' }, [
            el('button', {
              className: 'icon-btn',
              'data-tooltip': proj.favorite ? 'Remove star' : 'Star layout',
              text: proj.favorite ? '★' : '☆',
              onClick: (e) => {
                e.stopPropagation();
                proj.favorite = !proj.favorite;
                proj.updatedAt = Date.now();
                saveState();
                renderHome();
              },
            }),
            el('button', {
              className: 'icon-btn',
              'data-tooltip': proj.archived ? 'Restore layout' : 'Archive layout',
              text: proj.archived ? '↺' : '▣',
              onClick: (e) => {
                e.stopPropagation();
                proj.archived = !proj.archived;
                proj.updatedAt = Date.now();
                saveState();
                appendAudit('PROJECT_ARCHIVED', `${proj.archived ? 'Archived' : 'Restored'} "${proj.name}"`);
                renderHome();
              },
            }),
            el('button', {
              className: 'icon-btn danger',
              'data-tooltip': 'Delete layout',
              text: '✕',
              onClick: (e) => {
                e.stopPropagation();
                state.projects = state.projects.filter((p) => p.id !== proj.id);
                saveState();
                appendAudit('PROJECT_DELETED', `Deleted "${proj.name}"`);
                renderHome();
              },
            }),
          ]),
        ]),
      ]);
      grid.appendChild(card);
    });
  }

  function drawMiniPlan(canvas, proj) {
    const ctx = canvas.getContext('2d');
    const pad = 16;
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    const scale = Math.min((canvas.width - pad * 2) / proj.width, (canvas.height - pad * 2) / proj.length);
    const rw = proj.width * scale;
    const rl = proj.length * scale;
    const ox = (canvas.width - rw) / 2;
    const oy = (canvas.height - rl) / 2;
    ctx.fillStyle = proj.floorHex || '#E2CCA9';
    ctx.fillRect(ox, oy, rw, rl);
    ctx.strokeStyle = '#3E3832';
    ctx.lineWidth = 4;
    ctx.strokeRect(ox, oy, rw, rl);
    (proj.furniture || []).forEach((f) => {
      ctx.save();
      ctx.translate(ox + (f.x + f.w / 2) * scale, oy + (f.y + f.d / 2) * scale);
      ctx.rotate(((f.rot || 0) * Math.PI) / 180);
      ctx.fillStyle = f.hex || '#DDD3C4';
      ctx.fillRect((-f.w * scale) / 2, (-f.d * scale) / 2, f.w * scale, f.d * scale);
      ctx.restore();
    });
  }

  // Studio Canvas
  function getStoredStudioDraft() {
    try {
      const raw = localStorage.getItem(STUDIO_DRAFT_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch { return null; }
  }

  function autosaveStudioDraft() {
    if (studioDraft && studioDraft.dirty) {
      localStorage.setItem(STUDIO_DRAFT_KEY, JSON.stringify(studioDraft));
    }
  }

  function openProjectInStudio(proj) {
    studioDraft = { ...structuredClone(proj), dirty: false };
    selectedPieceUid = null;
    undoStack = [];
    redoStack = [];
    localStorage.removeItem(STUDIO_DRAFT_KEY);
  }

  function pushUndo() {
    if (!studioDraft) return;
    undoStack.push(structuredClone(studioDraft.furniture));
    if (undoStack.length > 25) undoStack.shift();
    redoStack = [];
  }

  function renderStudio() {
    if (!studioDraft) {
      if (state.projects.length) openProjectInStudio(state.projects[0]);
      else { navigate('home'); return; }
    }
    document.getElementById('studioTitle').textContent = studioDraft.name;
    document.getElementById('studioSubtitle').textContent = `${studioDraft.roomType} · Est. ${formatMoney(estimateBudget(studioDraft.furniture))}${studioDraft.dirty ? ' · Draft' : ''}`;
    document.getElementById('studioDimBadge').textContent = formatDims(studioDraft.width, studioDraft.length);
    document.getElementById('saveStudioBtn').textContent = studioDraft.dirty ? 'Save *' : 'Saved';
    document.getElementById('studioNotesInput').value = studioDraft.notes || '';
    document.getElementById('toggleStudioArchiveBtn').textContent = studioDraft.archived ? 'Restore Layout' : 'Archive Layout';
    document.getElementById('undoBtn').disabled = !undoStack.length;
    document.getElementById('redoBtn').disabled = !redoStack.length;
    document.getElementById('snapToggleBtn').classList.toggle('active', studioSnap);
    document.getElementById('snapToggleBtn').textContent = `Snap: ${studioSnap ? 'On' : 'Off'}`;

    document.querySelectorAll('.segmented button[data-mode]').forEach((b) => {
      b.classList.toggle('active', b.dataset.mode === studioViewMode);
    });

    // Selected piece panel
    const selBox = document.getElementById('selectedPieceBox');
    const sel = studioDraft.furniture.find((f) => f.uid === selectedPieceUid);
    selBox.classList.toggle('hidden', !sel);
    if (sel) {
      document.getElementById('selectedPieceLabel').textContent = sel.label;
      document.getElementById('selectedPieceDims').textContent = `${formatDims(sel.w, sel.d)} · ${sel.rot || 0}°`;
      const sw = document.getElementById('pieceSwatches');
      clearEl(sw);
      PIECE_SWATCHES.forEach((hex) => {
        sw.appendChild(el('button', {
          className: `swatch ${sel.hex.toLowerCase() === hex.toLowerCase() ? 'active' : ''}`,
          style: `background:${hex};`,
          onClick: () => { pushUndo(); sel.hex = hex; studioDraft.dirty = true; autosaveStudioDraft(); renderStudio(); },
        }));
      });
    }

    // Catalog
    const cat = document.getElementById('catalogGrid');
    clearEl(cat);
    FURNITURE_CATALOG.forEach((item) => {
      cat.appendChild(el('button', {
        className: 'catalog-btn',
        onClick: () => {
          if (studioDraft.furniture.length >= LIMITS.furniture) {
            showToast(`Max ${LIMITS.furniture} items per room`);
            return;
          }
          pushUndo();
          const uid = `f_${Date.now().toString(36)}`;
          studioDraft.furniture.push({
            uid, kind: item.kind, label: item.label,
            x: Math.max(0.1, (studioDraft.width - item.w) / 2),
            y: Math.max(0.1, (studioDraft.length - item.d) / 2),
            w: Math.min(item.w, studioDraft.width - 0.2),
            d: Math.min(item.d, studioDraft.length - 0.2),
            rot: 0, hex: item.hex, cost: item.cost,
          });
          selectedPieceUid = uid;
          studioDraft.dirty = true;
          autosaveStudioDraft();
          renderStudio();
        },
      }, [
        el('strong', { text: item.label }),
        el('span', { className: 'project-sub', text: formatMoney(item.cost) }),
      ]));
    });

    // Wall swatches
    const wSw = document.getElementById('wallSwatches');
    clearEl(wSw);
    WALL_SWATCHES.forEach((hex) => {
      wSw.appendChild(el('button', {
        className: `swatch ${studioDraft.wallHex.toLowerCase() === hex.toLowerCase() ? 'active' : ''}`,
        style: `background:${hex};`,
        onClick: () => { studioDraft.wallHex = hex; studioDraft.dirty = true; autosaveStudioDraft(); renderStudio(); },
      }));
    });

    drawStudioCanvas();
  }

  function getRoomTransform(canvas) {
    const pad = 42;
    const scale = Math.min((canvas.width - pad * 2) / studioDraft.width, (canvas.height - pad * 2) / studioDraft.length);
    const ox = (canvas.width - studioDraft.width * scale) / 2;
    const oy = (canvas.height - studioDraft.length * scale) / 2;
    return { scale, ox, oy };
  }

  function drawStudioCanvas() {
    const canvas = document.getElementById('studioCanvas');
    if (!canvas || !studioDraft) return;
    drawRoomScene(canvas, studioDraft, studioViewMode, selectedPieceUid);
  }

  function drawRoomScene(canvas, room, mode, highlightUid) {
    const ctx = canvas.getContext('2d');
    ctx.clearRect(0, 0, canvas.width, canvas.height);

    // Warm drafting backdrop
    ctx.fillStyle = mode === 'PLAN' ? '#f9f8f5' : '#efe9df';
    ctx.fillRect(0, 0, canvas.width, canvas.height);

    const pad = 42;
    const scale = Math.min((canvas.width - pad * 2) / room.width, (canvas.height - pad * 2) / room.length);
    const ox = (canvas.width - room.width * scale) / 2;
    const oy = (canvas.height - room.length * scale) / 2;
    const rw = room.width * scale;
    const rl = room.length * scale;

    if (mode === 'ISOMETRIC') {
      const cx = canvas.width / 2;
      const cy = canvas.height / 2 + 24;
      const s = Math.min(canvas.width, canvas.height) / (Math.max(room.width, room.length) * 2.1);
      const iso = (x, y, z = 0) => ({
        px: cx + (x - y) * s * 0.86,
        py: cy + (x + y) * s * 0.45 - (room.width + room.length) * s * 0.14 - z * s,
      });

      // Floor diamond
      ctx.beginPath();
      const p0 = iso(0, 0), p1 = iso(room.width, 0), p2 = iso(room.width, room.length), p3 = iso(0, room.length);
      ctx.moveTo(p0.px, p0.py); ctx.lineTo(p1.px, p1.py); ctx.lineTo(p2.px, p2.py); ctx.lineTo(p3.px, p3.py); ctx.closePath();
      ctx.fillStyle = room.floorHex || '#E2CCA9'; ctx.fill();
      ctx.strokeStyle = '#3e3832'; ctx.lineWidth = 2; ctx.stroke();

      // Back walls
      const wh = 1.6;
      const t0 = iso(0, 0, wh), t1 = iso(room.width, 0, wh), t3 = iso(0, room.length, wh);
      ctx.beginPath(); ctx.moveTo(p0.px, p0.py); ctx.lineTo(p1.px, p1.py); ctx.lineTo(t1.px, t1.py); ctx.lineTo(t0.px, t0.py); ctx.closePath();
      ctx.fillStyle = room.wallHex; ctx.fill(); ctx.stroke();
      ctx.beginPath(); ctx.moveTo(p0.px, p0.py); ctx.lineTo(p3.px, p3.py); ctx.lineTo(t3.px, t3.py); ctx.lineTo(t0.px, t0.py); ctx.closePath();
      ctx.fillStyle = '#ddd6ca'; ctx.fill(); ctx.stroke();

      // Extruded pieces
      room.furniture.forEach((f) => {
        const h = f.kind === 'RUG' ? 0.03 : f.kind === 'PLANT' ? 1.0 : 0.65;
        const a = iso(f.x, f.y), b = iso(f.x + f.w, f.y), c = iso(f.x + f.w, f.y + f.d), d = iso(f.x, f.y + f.d);
        const at = iso(f.x, f.y, h), bt = iso(f.x + f.w, f.y, h), ct = iso(f.x + f.w, f.y + f.d, h), dt = iso(f.x, f.y + f.d, h);
        ctx.fillStyle = f.hex; ctx.strokeStyle = 'rgba(0,0,0,0.28)'; ctx.lineWidth = 1.2;
        ctx.beginPath(); ctx.moveTo(d.px, d.py); ctx.lineTo(c.px, c.py); ctx.lineTo(ct.px, ct.py); ctx.lineTo(dt.px, dt.py); ctx.closePath(); ctx.fill(); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(b.px, b.py); ctx.lineTo(c.px, c.py); ctx.lineTo(ct.px, ct.py); ctx.lineTo(bt.px, bt.py); ctx.closePath(); ctx.fill(); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(at.px, at.py); ctx.lineTo(bt.px, bt.py); ctx.lineTo(ct.px, ct.py); ctx.lineTo(dt.px, dt.py); ctx.closePath(); ctx.fill(); ctx.stroke();
      });
      return;
    }

    // 2D Floor
    ctx.fillStyle = mode === 'PLAN' ? '#ffffff' : (room.floorHex || '#E2CCA9');
    ctx.fillRect(ox, oy, rw, rl);

    // Subtle grid
    ctx.strokeStyle = mode === 'PLAN' ? 'rgba(52,66,82,0.12)' : 'rgba(62,56,50,0.09)';
    ctx.lineWidth = 1;
    for (let x = 0; x <= room.width; x += 0.5) {
      ctx.beginPath(); ctx.moveTo(ox + x * scale, oy); ctx.lineTo(ox + x * scale, oy + rl); ctx.stroke();
    }
    for (let y = 0; y <= room.length; y += 0.5) {
      ctx.beginPath(); ctx.moveTo(ox, oy + y * scale); ctx.lineTo(ox + rw, oy + y * scale); ctx.stroke();
    }

    // Walls
    ctx.strokeStyle = mode === 'PLAN' ? '#243447' : '#3e3832';
    ctx.lineWidth = 8;
    ctx.strokeRect(ox, oy, rw, rl);

    // Furniture
    room.furniture.forEach((f) => {
      const fx = ox + (f.x + f.w / 2) * scale;
      const fy = oy + (f.y + f.d / 2) * scale;
      ctx.save();
      ctx.translate(fx, fy);
      ctx.rotate(((f.rot || 0) * Math.PI) / 180);
      if (mode === 'STYLED') {
        ctx.shadowColor = 'rgba(0,0,0,0.16)';
        ctx.shadowBlur = 10;
        ctx.shadowOffsetY = 4;
      }
      ctx.fillStyle = mode === 'PLAN' ? '#eef3f8' : f.hex;
      ctx.fillRect((-f.w * scale) / 2, (-f.d * scale) / 2, f.w * scale, f.d * scale);
      ctx.shadowColor = 'transparent';
      ctx.strokeStyle = f.uid === highlightUid ? '#b75c30' : (mode === 'PLAN' ? '#243447' : 'rgba(0,0,0,0.28)');
      ctx.lineWidth = f.uid === highlightUid ? 3 : 1.5;
      ctx.strokeRect((-f.w * scale) / 2, (-f.d * scale) / 2, f.w * scale, f.d * scale);
      ctx.fillStyle = '#24211e';
      ctx.font = '600 12px "Plus Jakarta Sans", sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(f.label, 0, 0);
      ctx.restore();
    });
  }

  function pointerToMeters(e, canvas) {
    const rect = canvas.getBoundingClientRect();
    const cx = ((e.clientX - rect.left) / rect.width) * canvas.width;
    const cy = ((e.clientY - rect.top) / rect.height) * canvas.height;
    const { scale, ox, oy } = getRoomTransform(canvas);
    return { x: (cx - ox) / scale, y: (cy - oy) / scale };
  }

  function setupCanvasInteractions() {
    const canvas = document.getElementById('studioCanvas');
    canvas.addEventListener('pointerdown', (e) => {
      if (!studioDraft || studioViewMode === 'ISOMETRIC') return;
      const pt = pointerToMeters(e, canvas);
      const hit = [...studioDraft.furniture].reverse().find((f) => pt.x >= f.x && pt.x <= f.x + f.w && pt.y >= f.y && pt.y <= f.y + f.d);
      selectedPieceUid = hit ? hit.uid : null;
      if (hit) {
        pushUndo();
        draggingUid = hit.uid;
        dragOffset = { x: pt.x - hit.x, y: pt.y - hit.y };
        canvas.setPointerCapture(e.pointerId);
      }
      renderStudio();
    });
    canvas.addEventListener('pointermove', (e) => {
      if (!draggingUid || !studioDraft) return;
      const f = studioDraft.furniture.find((i) => i.uid === draggingUid);
      if (!f) return;
      const pt = pointerToMeters(e, canvas);
      let nx = pt.x - dragOffset.x;
      let ny = pt.y - dragOffset.y;
      if (studioSnap) {
        nx = Math.round(nx * 4) / 4;
        ny = Math.round(ny * 4) / 4;
      }
      f.x = Math.max(0, Math.min(studioDraft.width - f.w, nx));
      f.y = Math.max(0, Math.min(studioDraft.length - f.d, ny));
      studioDraft.dirty = true;
      drawStudioCanvas();
    });
    canvas.addEventListener('pointerup', () => {
      if (draggingUid) {
        draggingUid = null;
        autosaveStudioDraft();
        renderStudio();
      }
    });
  }

  // Ideas Archive
  function renderIdeas() {
    document.getElementById('ideasCuratedTab').classList.toggle('active', ideasTab === 'curated');
    document.getElementById('ideasSavedTab').classList.toggle('active', ideasTab === 'saved');
    document.getElementById('ideasSavedTab').textContent = `Saved (${state.savedIdeas.length})`;

    const chips = document.getElementById('ideasFilterChips');
    clearEl(chips);
    if (ideasTab === 'curated') {
      [null, 'LIVING', 'KITCHEN', 'BEDROOM', 'STUDIO'].forEach((cat) => {
        chips.appendChild(el('button', {
          className: `chip ${ideasCategory === cat ? 'active' : ''}`,
          text: cat || 'All',
          onClick: () => { ideasCategory = cat; renderIdeas(); },
        }));
      });
    }

    const items = ideasTab === 'curated'
      ? INSPIRATIONS.filter((i) => !ideasCategory || i.roomType === ideasCategory)
      : INSPIRATIONS.filter((i) => state.savedIdeas.includes(i.key));

    const grid = document.getElementById('ideasGrid');
    clearEl(grid);
    if (!items.length) {
      grid.appendChild(el('div', { className: 'panel-card' }, [
        el('h3', { text: 'No saved ideas yet' }),
        el('p', { className: 'project-sub', text: 'Bookmark any look in Curated to save it here.' }),
      ]));
      return;
    }
    items.forEach((insp) => {
      const saved = state.savedIdeas.includes(insp.key);
      grid.appendChild(el('article', { className: 'showcase-card' }, [
        el('img', { src: insp.image, alt: insp.title }),
        el('div', { className: 'showcase-body' }, [
          el('div', { style: 'display:flex; justify-content:space-between; align-items:center;' }, [
            el('span', { className: 'eyebrow', text: `${insp.roomType} · ${formatArea(insp.width, insp.length)}` }),
            el('button', {
              className: 'icon-btn',
              'data-tooltip': saved ? 'Remove bookmark' : 'Save idea',
              text: saved ? '♥' : '♡',
              onClick: () => {
                if (saved) state.savedIdeas = state.savedIdeas.filter((k) => k !== insp.key);
                else if (state.savedIdeas.length < LIMITS.ideas) state.savedIdeas.push(insp.key);
                saveState();
                renderIdeas();
              },
            }),
          ]),
          el('h3', { text: insp.title, style: 'font-size:19px;' }),
          el('p', { className: 'project-sub', text: insp.subtitle }),
          el('div', { style: 'display:flex; justify-content:space-between; align-items:center; margin-top:4px;' }, [
            el('strong', { className: 'project-highlight', text: formatMoney(insp.budget) }),
            el('button', { className: 'btn btn-primary', text: 'Try Layout', onClick: () => createFromInspiration(insp) }),
          ]),
        ]),
      ]));
    });
  }

  // Security & Reliability Center
  function renderLiveEvents() {
    const elList = document.getElementById('liveEventList');
    if (!elList) return;
    clearEl(elList);
    liveEvents.slice(0, 6).forEach((ev) => {
      elList.appendChild(el('div', { className: 'list-item' }, [
        el('div', {}, [
          el('strong', { text: ev.category, style: 'font-size:12px;' }),
          el('div', { className: 'project-sub', text: ev.message }),
        ]),
        el('span', { className: 'project-sub', text: formatDateTime(ev.ts) }),
      ]));
    });
  }

  async function renderSecurity() {
    const intact = await verifyAuditChain();
    const pill = document.getElementById('auditIntegrityPill');
    pill.className = `status-pill ${intact ? 'ok' : 'bad'}`;
    pill.textContent = intact ? '✓ Activity Chain Intact' : '⚠ Check Chain';
    document.getElementById('poolMetricsText').textContent = `Jobs completed: ${state.completedJobs} · Coalesced reads: ${state.coalescedReads}`;
    document.getElementById('currentSessionMeta').textContent = `Active · ${formatDateTime(Date.now())}`;
    renderLiveEvents();

    const logs = document.getElementById('auditLogList');
    clearEl(logs);
    if (!state.auditLogs.length) {
      logs.appendChild(el('p', { className: 'project-sub', text: 'Actions you perform will appear here in a hash-chained log.' }));
    } else {
      state.auditLogs.slice(0, 15).forEach((entry) => {
        logs.appendChild(el('div', { className: 'list-item' }, [
          el('div', {}, [
            el('strong', { text: `${entry.eventType} — ${entry.summary}` }),
            el('div', { className: 'project-sub mono', text: `#${entry.seq} · ${entry.entryHash.slice(0, 12)}… · ${formatDateTime(entry.ts)}` }),
          ]),
          el('span', { className: 'status-pill ok', text: 'Immutable' }),
        ]));
      });
    }
  }

  // Profile & Quotas
  function renderProfile() {
    document.getElementById('profileNameInput').value = state.profile.name;
    document.getElementById('unitMetricChip').classList.toggle('active', state.profile.unitSystem === 'METRIC');
    document.getElementById('unitImperialChip').classList.toggle('active', state.profile.unitSystem === 'IMPERIAL');

    const cRow = document.getElementById('countryChips');
    clearEl(cRow);
    COUNTRIES.forEach((c) => {
      cRow.appendChild(el('button', {
        className: `chip ${state.profile.country === c.code ? 'active' : ''}`,
        text: `${c.code} · ${c.currency}`,
        onClick: () => {
          state.profile.country = c.code;
          saveState();
          showToast(`Region set to ${c.label} (${c.currency})`);
          renderProfile();
        },
      }));
    });
    document.getElementById('localePreviewText').textContent = `Preview: ${formatMoney(3850)} · ${formatDate(Date.now())}`;

    const writesUsed = state.dailyWrites.date === todayIso() ? state.dailyWrites.count : 0;
    const quotaBox = document.getElementById('quotaBarsContainer');
    clearEl(quotaBox);
    [
      ['Layouts', state.projects.length, LIMITS.projects],
      ['Saved Boards', state.savedIdeas.length, LIMITS.ideas],
      ['Daily Saves', writesUsed, LIMITS.dailyWrites],
    ].forEach(([label, used, max]) => {
      quotaBox.appendChild(el('div', {}, [
        el('div', { style: 'display:flex; justify-content:space-between; font-size:13px; margin-bottom:4px;' }, [
          el('span', { text: label }),
          el('strong', { text: `${used} / ${max}` }),
        ]),
        el('div', { className: 'progress-track' }, [
          el('div', { className: 'progress-fill', style: `width:${Math.min(100, (used / max) * 100)}%;` }),
        ]),
      ]));
    });
  }

  // 3-Step Create Room Wizard
  function openCreateWizard() {
    document.getElementById('createModal').classList.remove('hidden');
    renderWizardStep();
  }

  function renderWizardStep() {
    const names = ['Basics', 'Size & Style', 'Review & Advanced'];
    document.getElementById('wizardStepSubtitle').textContent = `Step ${wizardDraft.step + 1} of 3 · ${names[wizardDraft.step]} (autosaved)`;
    document.getElementById('wizardProgressBar').style.width = `${((wizardDraft.step + 1) / 3) * 100}%`;
    document.getElementById('wizardBackBtn').style.visibility = wizardDraft.step > 0 ? 'visible' : 'hidden';
    document.getElementById('wizardNextBtn').textContent = wizardDraft.step < 2 ? 'Next' : 'Create & Open Studio';

    const body = document.getElementById('wizardBody');
    clearEl(body);
    if (wizardDraft.step === 0) {
      const nameInput = el('input', {
        className: 'input',
        placeholder: 'e.g. Sunlit Corner Lounge',
        maxlength: '80',
        value: wizardDraft.name,
        onInput: (e) => { wizardDraft.name = e.target.value; persistWizardDraft(); },
      });
      const rRow = el('div', { className: 'chip-row' },
        ROOM_TYPES.map((rt) => el('button', {
          className: `chip ${wizardDraft.roomType === rt ? 'active' : ''}`,
          text: rt,
          onClick: () => { wizardDraft.roomType = rt; persistWizardDraft(); renderWizardStep(); },
        }))
      );
      body.append(el('label', { className: 'project-sub', text: 'Room Name' }, [nameInput]), el('div', { className: 'project-sub', text: 'Room Type' }), rRow);
    } else if (wizardDraft.step === 1) {
      const sRow = el('div', { className: 'chip-row' },
        STYLE_PRESETS.map((sp) => el('button', {
          className: `chip ${wizardDraft.style === sp.key ? 'active' : ''}`,
          text: sp.label,
          onClick: () => { wizardDraft.style = sp.key; wizardDraft.wallHex = sp.wallHex; persistWizardDraft(); renderWizardStep(); },
        }))
      );
      const dims = el('div', { className: 'project-highlight', text: `${formatDims(wizardDraft.width, wizardDraft.length)} · ${formatArea(wizardDraft.width, wizardDraft.length)}` });
      const wRange = el('input', { type: 'range', min: '2.4', max: '14', step: '0.2', value: wizardDraft.width, onInput: (e) => { wizardDraft.width = Number(e.target.value); dims.textContent = `${formatDims(wizardDraft.width, wizardDraft.length)} · ${formatArea(wizardDraft.width, wizardDraft.length)}`; persistWizardDraft(); } });
      const lRange = el('input', { type: 'range', min: '2.4', max: '14', step: '0.2', value: wizardDraft.length, onInput: (e) => { wizardDraft.length = Number(e.target.value); dims.textContent = `${formatDims(wizardDraft.width, wizardDraft.length)} · ${formatArea(wizardDraft.width, wizardDraft.length)}`; persistWizardDraft(); } });
      body.append(el('div', { className: 'project-sub', text: 'Design Style' }), sRow, dims, el('label', { className: 'project-sub', text: 'Width (m)' }, [wRange]), el('label', { className: 'project-sub', text: 'Length (m)' }, [lRange]));
    } else {
      const advBody = el('div', { className: 'hidden', style: 'display:flex; flex-direction:column; gap:10px; margin-top:8px;' }, [
        el('div', { className: 'swatch-row' }, WALL_SWATCHES.map((hex) => el('button', {
          className: `swatch ${wizardDraft.wallHex === hex ? 'active' : ''}`,
          style: `background:${hex};`,
          onClick: () => { wizardDraft.wallHex = hex; persistWizardDraft(); renderWizardStep(); },
        }))),
        el('textarea', {
          className: 'textarea', rows: '3', maxlength: '600', placeholder: 'Optional private notes…',
          value: wizardDraft.notes,
          onInput: (e) => { wizardDraft.notes = e.target.value; persistWizardDraft(); },
        }),
      ]);
      const toggle = el('button', {
        className: 'disclosure-toggle',
        text: 'Advanced Options ▾',
        onClick: () => advBody.classList.toggle('hidden'),
      });
      body.append(
        el('div', { className: 'list-item' }, [
          el('div', {}, [
            el('strong', { text: wizardDraft.name.trim() || `${wizardDraft.roomType} Plan` }),
            el('div', { className: 'project-sub', text: `${wizardDraft.roomType} · ${wizardDraft.style} · ${formatDims(wizardDraft.width, wizardDraft.length)}` }),
          ]),
        ]),
        toggle,
        advBody,
      );
    }
  }

  // Ctrl+K Command Palette
  function openPalette() {
    document.getElementById('paletteModal').classList.remove('hidden');
    const inp = document.getElementById('paletteSearchInput');
    inp.value = '';
    renderPaletteList('');
    setTimeout(() => inp.focus(), 40);
  }

  function buildPaletteActions() {
    return [
      { title: 'Create New Room', sub: 'Open 3-step room wizard', cat: 'Create', run: () => openCreateWizard() },
      { title: 'Go to Website', sub: 'Marketing overview page', cat: 'Navigate', run: () => navigate('site') },
      { title: 'Go to Workspace', sub: 'Search, filter & bulk edit rooms', cat: 'Navigate', run: () => navigate('home') },
      { title: 'Go to Ideas Archive', sub: 'Curated interior blueprints', cat: 'Navigate', run: () => navigate('ideas') },
      { title: 'Go to Security & Reliability', sub: 'Signed links, pools & audit log', cat: 'Security', run: () => navigate('security') },
      { title: 'Go to Profile & Limits', sub: 'Country, currency & quotas', cat: 'Profile', run: () => navigate('profile') },
      { title: 'Toggle Units (m² / ft²)', sub: 'Switch metric and imperial', cat: 'Action', run: () => { state.profile.unitSystem = state.profile.unitSystem === 'METRIC' ? 'IMPERIAL' : 'METRIC'; saveState(); renderRoute(); } },
      { title: 'Replay Onboarding Tour', sub: 'Show feature walkthrough', cat: 'Help', run: () => openTour() },
      ...state.projects.slice(0, 8).map((p) => ({
        title: p.name, sub: `${p.roomType} · ${formatMoney(estimateBudget(p.furniture))}`, cat: p.archived ? 'Archived' : 'Room',
        run: () => { openProjectInStudio(p); navigate(`studio/${p.id}`); },
      })),
    ];
  }

  function renderPaletteList(query) {
    const q = query.trim().toLowerCase();
    const list = document.getElementById('paletteList');
    clearEl(list);
    buildPaletteActions()
      .filter((a) => !q || a.title.toLowerCase().includes(q) || a.sub.toLowerCase().includes(q) || a.cat.toLowerCase().includes(q))
      .forEach((a) => {
        list.appendChild(el('button', {
          className: 'palette-item',
          onClick: () => { document.getElementById('paletteModal').classList.add('hidden'); a.run(); },
        }, [
          el('div', {}, [el('strong', { text: a.title }), el('div', { className: 'project-sub', text: a.sub })]),
          el('span', { className: 'eyebrow', text: a.cat }),
        ]));
      });
  }

  // Onboarding Tour
  function openTour() {
    tourIndex = 0;
    document.getElementById('tourModal').classList.remove('hidden');
    renderTour();
  }

  function renderTour() {
    const s = TOUR_STEPS[tourIndex];
    document.getElementById('tourBadge').textContent = s.badge;
    document.getElementById('tourTitle').textContent = s.title;
    document.getElementById('tourBody').textContent = s.body;
    document.getElementById('tourBackBtn').style.visibility = tourIndex > 0 ? 'visible' : 'hidden';
    document.getElementById('tourNextBtn').textContent = tourIndex < TOUR_STEPS.length - 1 ? 'Next' : 'Get Started';
  }

  function closeTour() {
    state.tourDone = true;
    saveState();
    document.getElementById('tourModal').classList.add('hidden');
  }

  // Wire listeners
  function bindEvents() {
    document.querySelectorAll('[data-route]').forEach((b) => b.addEventListener('click', () => { closeMobileDrawer(); navigate(b.dataset.route); }));
    document.querySelectorAll('[data-scroll]').forEach((b) => b.addEventListener('click', () => scrollToSiteSection(b.dataset.scroll)));
    document.getElementById('mobileMenuBtn').addEventListener('click', () => {
      const drawer = document.getElementById('mobileNavDrawer');
      const open = drawer.classList.toggle('hidden') === false;
      document.getElementById('mobileMenuBtn').setAttribute('aria-expanded', String(open));
    });
    document.getElementById('brandHome').addEventListener('click', (e) => { e.preventDefault(); closeMobileDrawer(); navigate('site'); });
    ['topLaunchBtn', 'heroLaunchBtn', 'ctaLaunchBtn'].forEach((id) => document.getElementById(id).addEventListener('click', () => navigate('home')));
    document.getElementById('heroTourBtn').addEventListener('click', openTour);

    // Website live preview & pricing controls
    document.querySelectorAll('#heroPreviewModes button[data-pmode]').forEach((b) => {
      b.addEventListener('click', () => { sitePreviewMode = b.dataset.pmode; renderSitePreview(); });
    });
    document.getElementById('sitePreviewEditBtn').addEventListener('click', () => {
      const insp = INSPIRATIONS.find((i) => i.key === sitePreviewKey) || INSPIRATIONS[0];
      createFromInspiration(insp);
    });
    document.getElementById('siteCountrySelect').addEventListener('change', (e) => {
      state.profile.country = e.target.value;
      saveState();
      renderSiteShowcase();
    });
    document.getElementById('billingMonthlyBtn').addEventListener('click', () => { billingCycle = 'MONTHLY'; renderSitePricing(); });
    document.getElementById('billingYearlyBtn').addEventListener('click', () => { billingCycle = 'YEARLY'; renderSitePricing(); });
    document.getElementById('newsletterForm').addEventListener('submit', (e) => {
      e.preventDefault();
      const input = document.getElementById('newsletterEmail');
      const status = document.getElementById('newsletterStatus');
      const email = input.value.trim();
      if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        status.textContent = 'Please enter a valid email address.';
        return;
      }
      localStorage.setItem('roomcraft_web_updates_email', email);
      input.value = '';
      status.textContent = 'Saved locally in this browser preview. Connect a mailing backend when hosting to collect live sign-ups.';
    });

    document.getElementById('openPaletteBtn').addEventListener('click', openPalette);
    document.getElementById('homePaletteBtn').addEventListener('click', openPalette);
    document.getElementById('closePaletteBtn').addEventListener('click', () => document.getElementById('paletteModal').classList.add('hidden'));
    document.getElementById('paletteSearchInput').addEventListener('input', (e) => renderPaletteList(e.target.value));

    document.addEventListener('keydown', (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        const modal = document.getElementById('paletteModal');
        if (modal.classList.contains('hidden')) openPalette(); else modal.classList.add('hidden');
      } else if (e.key === 'Escape') {
        document.getElementById('paletteModal').classList.add('hidden');
        document.getElementById('createModal').classList.add('hidden');
      }
    });

    // Home controls
    document.getElementById('homeUnitBtn').addEventListener('click', () => {
      state.profile.unitSystem = state.profile.unitSystem === 'METRIC' ? 'IMPERIAL' : 'METRIC';
      saveState(); renderHome();
    });
    document.getElementById('homeSearchInput').addEventListener('input', (e) => { activeFilters.search = e.target.value; renderHome(); });
    document.getElementById('newRoomBtn').addEventListener('click', openCreateWizard);
    document.getElementById('bulkToggleBtn').addEventListener('click', () => { selectionMode = !selectionMode; if (!selectionMode) selectedIds.clear(); renderHome(); });
    document.getElementById('bulkStarBtn').addEventListener('click', () => {
      state.projects.forEach((p) => { if (selectedIds.has(p.id)) p.favorite = true; });
      appendAudit('BULK_ACTION', `Starred ${selectedIds.size} layouts`);
      selectedIds.clear(); selectionMode = false; saveState(); renderHome();
    });
    document.getElementById('bulkArchiveBtn').addEventListener('click', () => {
      const target = !activeFilters.archived;
      state.projects.forEach((p) => { if (selectedIds.has(p.id)) p.archived = target; });
      appendAudit('BULK_ACTION', `${target ? 'Archived' : 'Restored'} ${selectedIds.size} layouts`);
      selectedIds.clear(); selectionMode = false; saveState(); renderHome();
    });
    document.getElementById('bulkDeleteBtn').addEventListener('click', () => {
      const count = selectedIds.size;
      state.projects = state.projects.filter((p) => !selectedIds.has(p.id));
      appendAudit('BULK_ACTION', `Deleted ${count} layouts`);
      selectedIds.clear(); selectionMode = false; saveState(); renderHome();
    });
    document.getElementById('restoreDraftBtn').addEventListener('click', () => {
      const d = getStoredStudioDraft();
      if (d) { studioDraft = d; selectedPieceUid = null; navigate(`studio/${d.id}`); }
    });
    document.getElementById('discardDraftBtn').addEventListener('click', () => { localStorage.removeItem(STUDIO_DRAFT_KEY); renderHome(); });

    // Studio controls
    document.getElementById('studioBackBtn').addEventListener('click', () => navigate('home'));
    document.querySelectorAll('.segmented button[data-mode]').forEach((b) => b.addEventListener('click', () => { studioViewMode = b.dataset.mode; renderStudio(); }));
    document.getElementById('snapToggleBtn').addEventListener('click', () => { studioSnap = !studioSnap; renderStudio(); });
    document.getElementById('undoBtn').addEventListener('click', () => { if (!undoStack.length) return; redoStack.push(structuredClone(studioDraft.furniture)); studioDraft.furniture = undoStack.pop(); studioDraft.dirty = true; renderStudio(); });
    document.getElementById('redoBtn').addEventListener('click', () => { if (!redoStack.length) return; undoStack.push(structuredClone(studioDraft.furniture)); studioDraft.furniture = redoStack.pop(); studioDraft.dirty = true; renderStudio(); });
    document.getElementById('shrinkPieceBtn').addEventListener('click', () => adjustPiece(-0.15));
    document.getElementById('enlargePieceBtn').addEventListener('click', () => adjustPiece(0.15));
    document.getElementById('rotatePieceBtn').addEventListener('click', () => { const f = studioDraft.furniture.find((i) => i.uid === selectedPieceUid); if (f) { pushUndo(); f.rot = ((f.rot || 0) + 45) % 360; studioDraft.dirty = true; renderStudio(); } });
    document.getElementById('duplicatePieceBtn').addEventListener('click', () => { const f = studioDraft.furniture.find((i) => i.uid === selectedPieceUid); if (f && studioDraft.furniture.length < LIMITS.furniture) { pushUndo(); const copy = { ...f, uid: `f_${Date.now().toString(36)}`, x: Math.min(studioDraft.width - f.w, f.x + 0.35), y: Math.min(studioDraft.length - f.d, f.y + 0.35) }; studioDraft.furniture.push(copy); selectedPieceUid = copy.uid; studioDraft.dirty = true; renderStudio(); } });
    document.getElementById('deletePieceBtn').addEventListener('click', () => { pushUndo(); studioDraft.furniture = studioDraft.furniture.filter((i) => i.uid !== selectedPieceUid); selectedPieceUid = null; studioDraft.dirty = true; renderStudio(); });
    document.getElementById('deselectPieceBtn').addEventListener('click', () => { selectedPieceUid = null; renderStudio(); });
    document.getElementById('studioAdvancedToggle').addEventListener('click', () => {
      const body = document.getElementById('studioAdvancedBody');
      body.classList.toggle('hidden');
      document.getElementById('studioAdvancedArrow').textContent = body.classList.contains('hidden') ? '▾' : '▴';
    });
    document.getElementById('studioNotesInput').addEventListener('input', (e) => { studioDraft.notes = e.target.value; studioDraft.dirty = true; autosaveStudioDraft(); });
    document.getElementById('toggleStudioArchiveBtn').addEventListener('click', () => { studioDraft.archived = !studioDraft.archived; studioDraft.dirty = true; renderStudio(); });
    document.getElementById('saveStudioBtn').addEventListener('click', () => {
      if (!consumeQuota()) return;
      const idx = state.projects.findIndex((p) => p.id === studioDraft.id);
      const saved = { ...structuredClone(studioDraft), dirty: false, updatedAt: Date.now() };
      if (idx >= 0) state.projects[idx] = saved; else state.projects.unshift(saved);
      studioDraft.dirty = false;
      localStorage.removeItem(STUDIO_DRAFT_KEY);
      saveState();
      appendAudit('PROJECT_UPDATED', `Saved "${saved.name}"`);
      showToast('Layout saved');
      renderStudio();
    });
    document.getElementById('shareSignedBtn').addEventListener('click', async () => {
      const link = await createSignedShareLink(studioDraft.id);
      if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(link).catch(() => {});
      document.getElementById('safeLinkInput').value = link;
      appendAudit('SHARE_LINK_CREATED', `Created 60-min signed link for "${studioDraft.name}"`);
      showToast('Signed 60-min link created (copied)');
    });

    // Ideas
    document.getElementById('ideasCuratedTab').addEventListener('click', () => { ideasTab = 'curated'; renderIdeas(); });
    document.getElementById('ideasSavedTab').addEventListener('click', () => { ideasTab = 'saved'; renderIdeas(); });

    // Security
    document.getElementById('checkLinkBtn').addEventListener('click', async () => {
      const val = document.getElementById('safeLinkInput').value.trim();
      const res = val.includes('share.roomcraft.app/plan') ? await verifySignedShareLink(val) : validateExternalUrl(val);
      const out = document.getElementById('safeLinkResult');
      out.textContent = res.reason;
      out.style.color = res.ok ? 'var(--secondary)' : 'var(--danger)';
      if (!res.ok) appendAudit('LINK_BLOCKED', 'Blocked unsafe link check');
    });
    document.getElementById('generateDemoSignedBtn').addEventListener('click', async () => {
      const id = state.projects[0]?.id || 'demo';
      document.getElementById('safeLinkInput').value = await createSignedShareLink(id);
      showToast('Sample signed share link generated');
    });
    document.getElementById('archiveStaleBtn').addEventListener('click', () => {
      const cutoff = Date.now() - ARCHIVE_DAYS * 86400000;
      let count = 0;
      state.projects.forEach((p) => { if (!p.archived && p.updatedAt < cutoff) { p.archived = true; count++; } });
      saveState();
      showToast(count ? `Archived ${count} inactive layout(s)` : 'No layouts older than 90 days');
      renderSecurity();
    });

    // Profile
    document.getElementById('unitMetricChip').addEventListener('click', () => { state.profile.unitSystem = 'METRIC'; saveState(); renderProfile(); });
    document.getElementById('unitImperialChip').addEventListener('click', () => { state.profile.unitSystem = 'IMPERIAL'; saveState(); renderProfile(); });
    document.getElementById('saveProfileBtn').addEventListener('click', () => {
      state.profile.name = document.getElementById('profileNameInput').value.trim() || 'Designer';
      saveState();
      appendAudit('PREFERENCES_UPDATED', `Updated preferences (${state.profile.unitSystem})`);
      showToast('Preferences saved');
    });
    document.getElementById('replayTourBtn').addEventListener('click', openTour);

    // Wizard
    document.getElementById('closeCreateModalBtn').addEventListener('click', () => document.getElementById('createModal').classList.add('hidden'));
    document.getElementById('wizardBackBtn').addEventListener('click', () => { if (wizardDraft.step > 0) { wizardDraft.step--; persistWizardDraft(); renderWizardStep(); } });
    document.getElementById('wizardNextBtn').addEventListener('click', () => {
      if (wizardDraft.step < 2) {
        wizardDraft.step++;
        persistWizardDraft();
        renderWizardStep();
      } else {
        if (!consumeQuota()) return;
        const preset = STYLE_PRESETS.find((s) => s.key === wizardDraft.style) || STYLE_PRESETS[0];
        const proj = {
          id: `proj_${Date.now().toString(36)}`,
          name: wizardDraft.name.trim() || `${wizardDraft.roomType} Plan`,
          roomType: wizardDraft.roomType,
          style: wizardDraft.style,
          width: wizardDraft.width,
          length: wizardDraft.length,
          wallHex: wizardDraft.wallHex || preset.wallHex,
          floorHex: preset.floor,
          favorite: false,
          archived: false,
          notes: wizardDraft.notes || '',
          updatedAt: Date.now(),
          furniture: [
            { uid: `f1_${Date.now().toString(36)}`, kind: 'RUG', label: 'Area Rug', x: Math.max(0.2, wizardDraft.width / 2 - 1.3), y: Math.max(0.2, wizardDraft.length / 2 - 0.9), w: Math.min(2.6, wizardDraft.width - 0.4), d: Math.min(1.8, wizardDraft.length - 0.4), rot: 0, hex: '#C9B99F', cost: 390 },
            { uid: `f2_${Date.now().toString(36)}`, kind: 'SOFA', label: 'Sofa', x: Math.max(0.25, wizardDraft.width / 2 - 1.1), y: Math.max(0.3, wizardDraft.length / 2 - 0.8), w: Math.min(2.2, wizardDraft.width - 0.5), d: 0.92, rot: 0, hex: '#DDD3C4', cost: 1450 },
          ],
        };
        state.projects.unshift(proj);
        localStorage.removeItem(WIZARD_DRAFT_KEY);
        wizardDraft = loadWizardDraft();
        saveState();
        document.getElementById('createModal').classList.add('hidden');
        appendAudit('PROJECT_CREATED', `Created "${proj.name}"`);
        openProjectInStudio(proj);
        navigate(`studio/${proj.id}`);
      }
    });

    // Tour
    document.getElementById('tourSkipBtn').addEventListener('click', closeTour);
    document.getElementById('tourBackBtn').addEventListener('click', () => { if (tourIndex > 0) { tourIndex--; renderTour(); } });
    document.getElementById('tourNextBtn').addEventListener('click', () => { if (tourIndex < TOUR_STEPS.length - 1) { tourIndex++; renderTour(); } else closeTour(); });

    window.addEventListener('hashchange', () => {
      const h = (window.location.hash || '#site').slice(1);
      navigate(h, false);
    });
  }

  function adjustPiece(delta) {
    const f = studioDraft?.furniture.find((i) => i.uid === selectedPieceUid);
    if (!f) return;
    pushUndo();
    f.w = Math.max(0.4, Math.min(studioDraft.width - 0.1, f.w + delta));
    f.d = Math.max(0.4, Math.min(studioDraft.length - 0.1, f.d + delta * 0.7));
    f.x = Math.min(f.x, studioDraft.width - f.w);
    f.y = Math.min(f.y, studioDraft.length - f.d);
    studioDraft.dirty = true;
    autosaveStudioDraft();
    renderStudio();
  }

  // Init
  setupCanvasInteractions();
  bindEvents();
  const initialHash = (window.location.hash || '#site').slice(1);
  navigate(initialHash, false);
  if (!state.auditLogs.length) appendAudit('SIGN_IN', 'Started RoomCraft Web Studio');

  // Register offline service worker only when served over HTTPS or localhost (never file://).
  if ('serviceWorker' in navigator && (window.location.protocol === 'https:' || window.location.hostname === 'localhost')) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    });
  }
})();
