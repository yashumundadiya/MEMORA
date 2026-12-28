(() => {
  'use strict';

  const STORAGE_KEY = 'memora_web_vault_v1';
  const THEME_KEY = 'memora_web_theme';
  const VIDEO_ID_RE = /^[a-zA-Z0-9_-]{11}$/;

  const DEFAULT_COLLECTIONS = [
    { id: 1, name: 'Family Moments', description: 'Warm gatherings, quiet Sunday dinners, and home.', coverImage: 'assets/img_collection_family.jpg', createdAt: Date.now() - 5000 },
    { id: 2, name: 'Travel Diaries', description: 'Coastal drives, sunsets, and places that stayed with you.', coverImage: 'assets/img_collection_travel.jpg', createdAt: Date.now() - 4000 },
    { id: 3, name: 'College Memories', description: 'Late-night talks, campus walks, and unforgettable chapters.', coverImage: 'assets/img_onboarding_moments.jpg', createdAt: Date.now() - 3000 },
    { id: 4, name: '2026 Memories', description: 'The highlights, small joys, and milestones of this year.', coverImage: 'assets/img_hero_vault.jpg', createdAt: Date.now() - 2000 },
    { id: 5, name: 'Special People', description: 'Birthdays, letters, and moments shared with loved ones.', coverImage: 'assets/img_onboarding_moments.jpg', createdAt: Date.now() - 1000 }
  ];

  const CATEGORY_KEYWORDS = {
    travel: ['trip', 'travel', 'flight', 'beach', 'mountain', 'road', 'vacation', 'hotel', 'sunset', 'coast'],
    family: ['mom', 'dad', 'home', 'family', 'dinner', 'holiday', 'parents', 'sister', 'brother'],
    college: ['college', 'university', 'campus', 'dorm', 'exam', 'graduation', 'semester'],
    special: ['birthday', 'anniversary', 'celebrate', 'milestone', 'love', 'forever', 'wedding']
  };

  let state = {
    collections: [],
    memories: [],
    activeTab: 'timeline',
    typeFilter: 'ALL',
    collectionFilter: null,
    sortOrder: 'NEWEST',
    searchQuery: '',
    calYear: new Date().getFullYear(),
    calMonth: new Date().getMonth(),
    calDay: new Date().getDate(),
    detailMemoryId: null,
    uploadedPhotoDataUrl: null
  };

  // Safe DOM element builder (avoids innerHTML with user data)
  function el(tag, attrs = {}, children = []) {
    const node = document.createElement(tag);
    Object.entries(attrs).forEach(([k, v]) => {
      if (v === null || v === undefined) return;
      if (k === 'className') node.className = v;
      else if (k === 'textContent') node.textContent = v;
      else if (k.startsWith('on') && typeof v === 'function') node.addEventListener(k.slice(2).toLowerCase(), v);
      else node.setAttribute(k, String(v));
    });
    const list = Array.isArray(children) ? children : [children];
    list.forEach(c => {
      if (c === null || c === undefined) return;
      node.appendChild(typeof c === 'string' ? document.createTextNode(c) : c);
    });
    return node;
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && Array.isArray(parsed.collections) && Array.isArray(parsed.memories)) {
          state.collections = parsed.collections;
          state.memories = parsed.memories;
          return;
        }
      }
    } catch (_) {}
    state.collections = DEFAULT_COLLECTIONS.map(c => ({ ...c }));
    state.memories = [];
    saveState();
  }

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({
        app: 'MEMORA',
        version: 1,
        exportedAt: Date.now(),
        collections: state.collections,
        memories: state.memories
      }));
    } catch (_) {
      showToast('Browser storage is full. Try exporting your backup.');
    }
  }

  function resolveCoverPath(raw) {
    if (!raw) return 'assets/img_hero_vault.jpg';
    if (raw.startsWith('res://')) return `assets/${raw.slice(6)}.jpg`;
    if (raw.startsWith('assets/') || raw.startsWith('data:image/') || raw.startsWith('https://')) return raw;
    return 'assets/img_hero_vault.jpg';
  }

  function extractYouTubeId(rawUrl) {
    if (!rawUrl) return null;
    try {
      const u = new URL(rawUrl.trim());
      const host = u.hostname.toLowerCase().replace(/^www\./, '').replace(/^m\./, '');
      let id = null;
      if (host === 'youtu.be') {
        id = u.pathname.split('/').filter(Boolean)[0] || null;
      } else if (host === 'youtube.com' || host === 'youtube-nocookie.com') {
        const parts = u.pathname.split('/').filter(Boolean);
        if (u.pathname === '/watch') id = u.searchParams.get('v');
        else if (parts.length >= 2 && ['embed', 'shorts', 'live', 'v'].includes(parts[0])) id = parts[1];
        else id = u.searchParams.get('v');
      }
      return id && VIDEO_ID_RE.test(id) ? id : null;
    } catch (_) {
      return null;
    }
  }

  function youtubeThumb(url) {
    const id = extractYouTubeId(url);
    return id ? `https://img.youtube.com/vi/${id}/hqdefault.jpg` : null;
  }

  function isCapsuleLocked(mem) {
    return Boolean(mem.capsuleUnlockDate && mem.capsuleUnlockDate > Date.now());
  }

  function formatShortDate(ms) {
    return new Date(ms).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' });
  }

  function toDateInputValue(ms) {
    const d = new Date(ms);
    const pad = n => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
  }

  function fromDateInputValue(str) {
    if (!str) return Date.now();
    const [y, m, d] = str.split('-').map(Number);
    return new Date(y, (m || 1) - 1, d || 1, 12, 0, 0).getTime();
  }

  function dateKey(ms) {
    const d = new Date(ms);
    return `${d.getFullYear()}-${d.getMonth() + 1}-${d.getDate()}`;
  }

  function isOnThisDay(ms) {
    const m = new Date(ms);
    const now = new Date();
    return m.getMonth() === now.getMonth() && m.getDate() === now.getDate() && m.getFullYear() < now.getFullYear();
  }

  function bucketFor(ms) {
    const m = new Date(ms);
    const now = new Date();
    if (m.getFullYear() < now.getFullYear()) return 'Previous Years';
    const startToday = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
    const startMem = new Date(m.getFullYear(), m.getMonth(), m.getDate()).getTime();
    const diffDays = Math.round((startToday - startMem) / 86400000);
    if (diffDays === 0) return 'Today';
    if (diffDays === 1) return 'Yesterday';
    if (diffDays >= 2 && diffDays <= 6) return 'This Week';
    if (m.getMonth() === now.getMonth()) return 'This Month';
    return 'Previous Years';
  }

  function typeLabel(t) {
    return { PHOTO: 'Photo', VIDEO: 'Video', YOUTUBE: 'YouTube', NOTE: 'Note', SPECIAL_DATE: 'Special Date' }[t] || 'Memory';
  }

  function getCollectionName(id) {
    const found = state.collections.find(c => Number(c.id) === Number(id));
    return found ? found.name : null;
  }

  function suggestCollection(title, desc, location, tagsText) {
    const haystack = `${title} ${desc} ${location} ${tagsText}`.toLowerCase();
    if (!haystack.trim()) return null;
    let best = null;
    let bestScore = 0;
    for (const col of state.collections) {
      const name = col.name.toLowerCase();
      let score = 0;
      name.split(/[\s_-]+/).filter(w => w.length >= 3).forEach(w => {
        if (haystack.includes(w)) score += 3;
      });
      Object.entries(CATEGORY_KEYWORDS).forEach(([bucket, words]) => {
        if (name.includes(bucket)) {
          words.forEach(w => { if (haystack.includes(w)) score += 2; });
        }
      });
      if (score > bestScore) { bestScore = score; best = col; }
    }
    return best;
  }

  function showToast(msg) {
    const toast = document.getElementById('toast');
    toast.textContent = msg;
    toast.classList.remove('hidden');
    clearTimeout(showToast._t);
    showToast._t = setTimeout(() => toast.classList.add('hidden'), 2800);
  }

  // Theme
  function initTheme() {
    const saved = localStorage.getItem(THEME_KEY);
    const theme = saved || (window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light');
    applyTheme(theme);
    document.getElementById('themeToggle').addEventListener('click', () => {
      const next = document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark';
      applyTheme(next);
      localStorage.setItem(THEME_KEY, next);
    });
  }

  function applyTheme(theme) {
    document.documentElement.dataset.theme = theme;
    document.getElementById('themeIcon').textContent = theme === 'dark' ? '☀' : '☾';
  }

  // Sample Memories
  function loadSampleMemories() {
    const now = Date.now();
    const daysAgo = d => now - d * 86400000;
    const yearsAgo = y => {
      const d = new Date(now);
      d.setFullYear(d.getFullYear() - y);
      return d.getTime();
    };
    const daysAhead = d => now + d * 86400000;
    const findCol = kw => state.collections.find(c => c.name.toLowerCase().includes(kw))?.id || null;

    const samples = [
      {
        id: nextId(state.memories),
        title: 'Golden Hour Along the Coast',
        description: 'We pulled over along the cliffside road just before sunset. The wind smelled like salt and wild sage, and nobody checked their phone for an hour.',
        mediaType: 'PHOTO',
        mediaUri: 'res://img_collection_travel',
        youtubeUrl: null,
        memoryDate: daysAgo(0),
        dateCreated: now,
        location: 'Pacific Coast Highway',
        collectionId: findCol('travel'),
        isFavourite: true,
        tagsText: 'travel, sunset, roadtrip',
        capsuleUnlockDate: null
      },
      {
        id: nextId(state.memories) + 1,
        title: 'Sunday Tea & Wildflowers',
        description: 'Slow morning at the wooden table with warm chamomile tea, homemade toast, and stories that stretched into the afternoon.',
        mediaType: 'PHOTO',
        mediaUri: 'res://img_collection_family',
        youtubeUrl: null,
        memoryDate: daysAgo(1),
        dateCreated: now,
        location: 'Home Kitchen',
        collectionId: findCol('family'),
        isFavourite: true,
        tagsText: 'family, home, cozy',
        capsuleUnlockDate: null
      },
      {
        id: nextId(state.memories) + 2,
        title: 'Quiet Notes from My Journal',
        description: 'Some seasons move fast, so I want to remember how peaceful this week felt — opening the window early and celebrating small wins.',
        mediaType: 'NOTE',
        mediaUri: 'res://img_hero_vault',
        youtubeUrl: null,
        memoryDate: daysAgo(4),
        dateCreated: now,
        location: 'Desk by the Window',
        collectionId: findCol('2026'),
        isFavourite: false,
        tagsText: 'journal, gratitude, 2026',
        capsuleUnlockDate: null
      },
      {
        id: nextId(state.memories) + 3,
        title: 'Film Camera & Old Albums',
        description: 'Found a roll of undeveloped film tucked inside my college backpack. Looking through those candid prints brought back every laugh immediately.',
        mediaType: 'PHOTO',
        mediaUri: 'res://img_onboarding_moments',
        youtubeUrl: null,
        memoryDate: yearsAgo(1),
        dateCreated: now,
        location: 'Campus Library Lawn',
        collectionId: findCol('college'),
        isFavourite: true,
        tagsText: 'college, film, nostalgia',
        capsuleUnlockDate: null
      },
      {
        id: nextId(state.memories) + 4,
        title: 'Letter to My Future Self',
        description: 'When this capsule opens next year, remember your promise to slow down, travel somewhere new, and call the people you love more often.',
        mediaType: 'NOTE',
        mediaUri: 'res://img_onboarding_moments',
        youtubeUrl: null,
        memoryDate: now,
        dateCreated: now,
        location: 'MEMORA Vault',
        collectionId: findCol('2026'),
        isFavourite: false,
        tagsText: 'capsule, future, reflection',
        capsuleUnlockDate: daysAhead(180)
      }
    ];
    state.memories = [...samples, ...state.memories];
    saveState();
    renderVault();
    showToast('Sample memories added to your browser vault');
  }

  function nextId(arr) {
    return arr.reduce((max, item) => Math.max(max, Number(item.id) || 0), 0) + 1;
  }

  // Rendering
  function renderVault() {
    document.getElementById('vaultGreetingDate').textContent = new Date().toLocaleDateString(undefined, {
      weekday: 'long', month: 'long', day: 'numeric'
    });
    document.getElementById('vaultCountSummary').textContent =
      `${state.memories.length} ${state.memories.length === 1 ? 'memory' : 'memories'} · ${state.collections.length} collections`;

    renderOnThisDay();

    const filterBar = document.getElementById('vaultFilterBar');
    filterBar.classList.toggle('hidden', !['timeline', 'favourites'].includes(state.activeTab));

    const colBanner = document.getElementById('activeCollectionBanner');
    if (state.collectionFilter !== null && state.activeTab === 'timeline') {
      colBanner.classList.remove('hidden');
      document.getElementById('activeCollectionText').textContent =
        `Showing collection: ${getCollectionName(state.collectionFilter) || 'Selected'}`;
    } else {
      colBanner.classList.add('hidden');
    }

    const host = document.getElementById('vaultContent');
    host.innerHTML = '';

    if (state.activeTab === 'timeline') renderTimelineView(host, false);
    else if (state.activeTab === 'favourites') renderTimelineView(host, true);
    else if (state.activeTab === 'collections') renderCollectionsView(host);
    else if (state.activeTab === 'calendar') renderCalendarView(host);
    else if (state.activeTab === 'capsules') renderCapsulesView(host);
    else if (state.activeTab === 'insights') renderInsightsView(host);
  }

  function renderOnThisDay() {
    const otd = state.memories.filter(m => isOnThisDay(m.memoryDate));
    const banner = document.getElementById('onThisDayContainer');
    banner.innerHTML = '';
    if (!otd.length) {
      banner.classList.add('hidden');
      return;
    }
    banner.classList.remove('hidden');
    const first = otd[0];
    const years = new Date().getFullYear() - new Date(first.memoryDate).getFullYear();
    banner.appendChild(el('div', {}, [
      el('div', { style: 'font-size:0.76rem;text-transform:uppercase;letter-spacing:0.08em;opacity:0.85;', textContent: `On This Day · ${years} ${years === 1 ? 'year' : 'years'} ago` }),
      el('strong', { style: 'font-family:var(--font-display);font-size:1.25rem;', textContent: first.title })
    ]));
    banner.appendChild(el('button', {
      type: 'button',
      className: 'btn btn-sm',
      style: 'background:rgba(255,255,255,0.9);color:#292724;',
      textContent: 'Revisit Memory',
      onClick: () => openDetailModal(first.id)
    }));
  }

  function getFilteredMemories(favOnly) {
    const q = state.searchQuery.trim().toLowerCase();
    return state.memories.filter(m => {
      if (favOnly && !m.isFavourite) return false;
      if (state.typeFilter !== 'ALL' && m.mediaType !== state.typeFilter) return false;
      if (!favOnly && state.collectionFilter !== null && Number(m.collectionId) !== Number(state.collectionFilter)) return false;
      if (!q) return true;
      const colName = getCollectionName(m.collectionId) || '';
      return [m.title, m.description, m.location, m.tagsText, colName, formatShortDate(m.memoryDate)]
        .join(' ').toLowerCase().includes(q);
    }).sort((a, b) => {
      if (state.sortOrder === 'OLDEST') return a.memoryDate - b.memoryDate;
      if (state.sortOrder === 'TITLE') return a.title.localeCompare(b.title);
      return b.memoryDate - a.memoryDate;
    });
  }

  function buildMemoryCard(mem) {
    const locked = isCapsuleLocked(mem);
    const thumb = el('div', { className: locked ? 'memory-thumb memory-thumb-capsule' : 'memory-thumb' });

    if (locked) {
      thumb.appendChild(el('span', { style: 'font-size:1.6rem;', textContent: '🔒' }));
      thumb.appendChild(el('span', { textContent: `Opens ${formatShortDate(mem.capsuleUnlockDate)}` }));
    } else {
      const imgUrl = mem.mediaType === 'YOUTUBE'
        ? (mem.thumbnailUri ? resolveCoverPath(mem.thumbnailUri) : youtubeThumb(mem.youtubeUrl))
        : (mem.mediaUri ? resolveCoverPath(mem.mediaUri) : null);
      if (imgUrl) {
        thumb.appendChild(el('img', { src: imgUrl, alt: mem.title, loading: 'lazy' }));
      } else {
        thumb.appendChild(el('span', { style: 'font-size:2rem;opacity:0.55;', textContent: mem.mediaType === 'NOTE' ? '✎' : '✦' }));
      }
      thumb.appendChild(el('span', { className: 'memory-type-pill', textContent: typeLabel(mem.mediaType) }));
      thumb.appendChild(el('button', {
        type: 'button',
        className: `memory-fav-btn${mem.isFavourite ? ' is-fav' : ''}`,
        'aria-label': mem.isFavourite ? 'Remove favourite' : 'Add favourite',
        textContent: mem.isFavourite ? '♥' : '♡',
        onClick: (e) => {
          e.stopPropagation();
          mem.isFavourite = !mem.isFavourite;
          saveState();
          renderVault();
        }
      }));
    }

    const colName = getCollectionName(mem.collectionId);
    const metaText = colName ? `${formatShortDate(mem.memoryDate)} · ${colName}` : formatShortDate(mem.memoryDate);

    return el('article', {
      className: 'memory-card',
      onClick: () => openDetailModal(mem.id)
    }, [
      thumb,
      el('div', { className: 'memory-card-body' }, [
        el('div', { className: 'memory-card-title', textContent: mem.title }),
        el('div', { className: 'memory-card-meta', textContent: metaText }),
        (!locked && mem.description) ? el('div', { className: 'memory-card-desc', textContent: mem.description }) : null
      ])
    ]);
  }

  function renderTimelineView(host, favOnly) {
    const list = getFilteredMemories(favOnly);
    if (!list.length) {
      host.appendChild(el('div', { className: 'empty-state' }, [
        el('h3', { textContent: favOnly ? 'No Favourites Yet' : 'Your Story Starts Here' }),
        el('p', { textContent: favOnly ? 'Tap the heart on any cherished memory to keep it close in this quiet corner.' : 'Add your first photo, YouTube link, or journal reflection — or explore with sample memories.' }),
        el('div', { style: 'display:flex;gap:0.6rem;justify-content:center;flex-wrap:wrap;' }, [
          el('button', { type: 'button', className: 'btn btn-primary', textContent: '+ Add Memory', onClick: () => openMemoryModal(null) }),
          !favOnly ? el('button', { type: 'button', className: 'btn btn-outline', textContent: 'Load Sample Memories', onClick: loadSampleMemories }) : null
        ])
      ]));
      return;
    }

    if (state.sortOrder === 'TITLE' || favOnly) {
      const grid = el('div', { className: 'memory-grid' });
      list.forEach(m => grid.appendChild(buildMemoryCard(m)));
      host.appendChild(grid);
      return;
    }

    const order = ['Today', 'Yesterday', 'This Week', 'This Month', 'Previous Years'];
    const grouped = {};
    list.forEach(m => {
      const b = bucketFor(m.memoryDate);
      if (!grouped[b]) grouped[b] = [];
      grouped[b].push(m);
    });
    order.forEach(bucket => {
      const items = grouped[bucket];
      if (!items || !items.length) return;
      host.appendChild(el('h3', { className: 'bucket-title', textContent: bucket }));
      const grid = el('div', { className: 'memory-grid' });
      items.forEach(m => grid.appendChild(buildMemoryCard(m)));
      host.appendChild(grid);
    });
  }

  function renderCollectionsView(host) {
    if (!state.collections.length) {
      host.appendChild(el('div', { className: 'empty-state' }, [
        el('h3', { textContent: 'No Collections Yet' }),
        el('p', { textContent: 'Create chapters like Travel Diaries, Family Moments, or College Memories.' }),
        el('button', { type: 'button', className: 'btn btn-primary', textContent: '+ Create Collection', onClick: openCollectionModal })
      ]));
      return;
    }
    const grid = el('div', { className: 'collections-grid' });
    state.collections.forEach(col => {
      const count = state.memories.filter(m => Number(m.collectionId) === Number(col.id)).length;
      grid.appendChild(el('button', {
        type: 'button',
        className: 'collection-card',
        onClick: () => {
          state.collectionFilter = col.id;
          setActiveTab('timeline');
        }
      }, [
        el('img', { src: resolveCoverPath(col.coverImage), alt: col.name }),
        el('div', { className: 'collection-overlay' }, [
          el('span', { className: 'collection-count', textContent: `${count} ${count === 1 ? 'memory' : 'memories'}` }),
          el('strong', { style: 'font-family:var(--font-display);font-size:1.25rem;', textContent: col.name }),
          col.description ? el('span', { style: 'font-size:0.8rem;opacity:0.88;', textContent: col.description }) : null
        ])
      ]));
    });
    host.appendChild(grid);
  }

  function renderCalendarView(host) {
    const byDay = {};
    state.memories.forEach(m => {
      const k = dateKey(m.memoryDate);
      if (!byDay[k]) byDay[k] = [];
      byDay[k].push(m);
    });

    const firstWeekday = new Date(state.calYear, state.calMonth, 1).getDay();
    const daysInMonth = new Date(state.calYear, state.calMonth + 1, 0).getDate();
    const monthTitle = new Date(state.calYear, state.calMonth, 1).toLocaleDateString(undefined, { month: 'long', year: 'numeric' });

    const card = el('div', { className: 'calendar-card' }, [
      el('div', { className: 'calendar-header' }, [
        el('button', { type: 'button', className: 'icon-btn', textContent: '‹', onClick: () => {
          if (state.calMonth === 0) { state.calMonth = 11; state.calYear--; } else state.calMonth--;
          state.calDay = 1;
          renderVault();
        } }),
        el('h3', { textContent: monthTitle }),
        el('button', { type: 'button', className: 'icon-btn', textContent: '›', onClick: () => {
          if (state.calMonth === 11) { state.calMonth = 0; state.calYear++; } else state.calMonth++;
          state.calDay = 1;
          renderVault();
        } })
      ]),
      el('div', { className: 'calendar-weekdays' }, ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'].map(d => el('span', { textContent: d })))
    ]);

    const grid = el('div', { className: 'calendar-grid' });
    for (let i = 0; i < firstWeekday; i++) grid.appendChild(el('div'));
    for (let day = 1; day <= daysInMonth; day++) {
      const k = `${state.calYear}-${state.calMonth + 1}-${day}`;
      const hasMem = Boolean(byDay[k]);
      const isSel = day === state.calDay;
      grid.appendChild(el('button', {
        type: 'button',
        className: `cal-day${hasMem ? ' has-memory' : ''}${isSel ? ' selected' : ''}`,
        onClick: () => { state.calDay = day; renderVault(); }
      }, [
        el('span', { textContent: String(day) }),
        (hasMem && !isSel) ? el('span', { className: 'cal-dot' }) : null
      ]));
    }
    card.appendChild(grid);
    host.appendChild(card);

    const selKey = `${state.calYear}-${state.calMonth + 1}-${state.calDay}`;
    const dayMemories = byDay[selKey] || [];
    host.appendChild(el('h3', { className: 'bucket-title', textContent: formatShortDate(new Date(state.calYear, state.calMonth, state.calDay).getTime()) }));
    if (!dayMemories.length) {
      host.appendChild(el('p', { className: 'muted', textContent: 'No memories recorded on this date.' }));
    } else {
      const mg = el('div', { className: 'memory-grid' });
      dayMemories.forEach(m => mg.appendChild(buildMemoryCard(m)));
      host.appendChild(mg);
    }
  }

  function renderCapsulesView(host) {
    const caps = state.memories.filter(m => m.capsuleUnlockDate).sort((a, b) => a.capsuleUnlockDate - b.capsuleUnlockDate);
    if (!caps.length) {
      host.appendChild(el('div', { className: 'empty-state' }, [
        el('h3', { textContent: 'No Time Capsules Yet' }),
        el('p', { textContent: 'Seal a heartfelt letter or memory until a future date.' }),
        el('button', { type: 'button', className: 'btn btn-primary', textContent: 'Create a Time Capsule', onClick: () => openMemoryModal(null, true) })
      ]));
      return;
    }
    const mg = el('div', { className: 'memory-grid' });
    caps.forEach(m => mg.appendChild(buildMemoryCard(m)));
    host.appendChild(mg);
  }

  function renderInsightsView(host) {
    const total = state.memories.length;
    const photos = state.memories.filter(m => m.mediaType === 'PHOTO').length;
    const yt = state.memories.filter(m => m.mediaType === 'YOUTUBE').length;
    const notes = state.memories.filter(m => m.mediaType === 'NOTE').length;
    const dates = state.memories.filter(m => m.mediaType === 'SPECIAL_DATE').length;
    const favs = state.memories.filter(m => m.isFavourite).length;
    const caps = state.memories.filter(m => m.capsuleUnlockDate).length;

    host.appendChild(el('div', { className: 'stats-hero-row' }, [
      el('div', { className: 'stat-tile' }, [el('div', { className: 'stat-tile-value', textContent: String(total) }), el('div', { className: 'stat-tile-label', textContent: 'Total Memories' })]),
      el('div', { className: 'stat-tile' }, [el('div', { className: 'stat-tile-value', textContent: String(state.collections.length) }), el('div', { className: 'stat-tile-label', textContent: 'Collections' })]),
      el('div', { className: 'stat-tile' }, [el('div', { className: 'stat-tile-value', textContent: String(favs) }), el('div', { className: 'stat-tile-label', textContent: 'Favourites' })]),
      el('div', { className: 'stat-tile' }, [el('div', { className: 'stat-tile-value', textContent: String(caps) }), el('div', { className: 'stat-tile-label', textContent: 'Time Capsules' })])
    ]));

    const denom = Math.max(1, total);
    const panel = el('div', { className: 'stats-panel' }, [
      el('h3', { textContent: 'Memory Breakdown' }),
      ...[
        ['Photos', photos],
        ['YouTube Links', yt],
        ['Notes & Stories', notes],
        ['Special Dates', dates]
      ].map(([label, val]) => el('div', {}, [
        el('div', { className: 'bar-row-head' }, [el('span', { textContent: label }), el('strong', { textContent: String(val) })]),
        el('div', { className: 'bar-track' }, [el('div', { className: 'bar-fill', style: `width:${Math.round((val / denom) * 100)}%` })])
      ]))
    ]);
    host.appendChild(panel);
  }

  // Modals
  function syncModalFields() {
    const type = document.getElementById('memType').value;
    document.getElementById('photoFieldGroup').classList.toggle('hidden', type === 'YOUTUBE');
    document.getElementById('youtubeFieldGroup').classList.toggle('hidden', type !== 'YOUTUBE');
    const isCap = document.getElementById('memCapsuleToggle').checked;
    document.getElementById('capsuleDateGroup').classList.toggle('hidden', !isCap);
  }

  function populateCollectionSelect(selectedId) {
    const sel = document.getElementById('memCollection');
    sel.innerHTML = '';
    sel.appendChild(el('option', { value: '', textContent: 'No Collection' }));
    state.collections.forEach(c => {
      const opt = el('option', { value: String(c.id), textContent: c.name });
      if (selectedId !== null && selectedId !== undefined && Number(selectedId) === Number(c.id)) opt.selected = true;
      sel.appendChild(opt);
    });
  }

  function updateSmartSuggestion() {
    const colSel = document.getElementById('memCollection').value;
    const bar = document.getElementById('smartSuggestionBar');
    if (colSel) { bar.classList.add('hidden'); return; }
    const suggestion = suggestCollection(
      document.getElementById('memTitle').value,
      document.getElementById('memDescription').value,
      document.getElementById('memLocation').value,
      document.getElementById('memTags').value
    );
    if (!suggestion) { bar.classList.add('hidden'); return; }
    bar.classList.remove('hidden');
    document.getElementById('smartSuggestionText').textContent = `Suggested collection: ${suggestion.name}`;
    document.getElementById('applySuggestionBtn').onclick = () => {
      document.getElementById('memCollection').value = String(suggestion.id);
      bar.classList.add('hidden');
    };
  }

  function openMemoryModal(mem, defaultCapsule = false) {
    state.uploadedPhotoDataUrl = mem ? mem.mediaUri : null;
    document.getElementById('memoryModalTitle').textContent = mem ? 'Edit Memory' : 'Preserve a Memory';
    document.getElementById('memId').value = mem ? String(mem.id) : '';
    document.getElementById('memType').value = mem ? mem.mediaType : 'PHOTO';
    document.getElementById('memTitle').value = mem ? mem.title : '';
    document.getElementById('memDescription').value = mem ? mem.description : '';
    document.getElementById('memYoutubeUrl').value = mem?.youtubeUrl || '';
    document.getElementById('memDate').value = toDateInputValue(mem ? mem.memoryDate : Date.now());
    document.getElementById('memLocation').value = mem?.location || '';
    document.getElementById('memTags').value = mem?.tagsText || '';
    document.getElementById('memFavourite').checked = Boolean(mem?.isFavourite);
    document.getElementById('memCapsuleToggle').checked = Boolean(mem?.capsuleUnlockDate || defaultCapsule);
    document.getElementById('memCapsuleDate').value = toDateInputValue(
      mem?.capsuleUnlockDate || (Date.now() + 30 * 86400000)
    );
    document.getElementById('memPhotoInput').value = '';
    const previewWrap = document.getElementById('memPhotoPreviewWrap');
    if (mem?.mediaUri && mem.mediaType !== 'YOUTUBE') {
      document.getElementById('memPhotoPreview').src = resolveCoverPath(mem.mediaUri);
      previewWrap.classList.remove('hidden');
    } else {
      previewWrap.classList.add('hidden');
    }
    document.getElementById('ytDetectHint').textContent = '';
    populateCollectionSelect(mem?.collectionId ?? null);
    syncModalFields();
    updateSmartSuggestion();
    document.getElementById('memoryModal').classList.remove('hidden');
  }

  function openCollectionModal() {
    document.getElementById('colName').value = '';
    document.getElementById('colDesc').value = '';
    document.getElementById('collectionModal').classList.remove('hidden');
  }

  function openDetailModal(id) {
    const mem = state.memories.find(m => Number(m.id) === Number(id));
    if (!mem) return;
    state.detailMemoryId = mem.id;
    const locked = isCapsuleLocked(mem);

    document.getElementById('detailBadge').textContent = locked ? 'Sealed Time Capsule' : typeLabel(mem.mediaType);
    document.getElementById('detailFavBtn').textContent = mem.isFavourite ? '♥' : '♡';
    document.getElementById('detailEditBtn').classList.toggle('hidden', locked);

    const body = document.getElementById('detailBody');
    body.innerHTML = '';

    if (locked) {
      const days = Math.max(0, Math.ceil((mem.capsuleUnlockDate - Date.now()) / 86400000));
      body.appendChild(el('div', { className: 'empty-state' }, [
        el('div', { style: 'font-size:2.4rem;margin-bottom:0.5rem;', textContent: '🔒' }),
        el('h3', { textContent: mem.title }),
        el('p', { textContent: `Sealed until ${formatShortDate(mem.capsuleUnlockDate)} (${days} ${days === 1 ? 'day' : 'days'} remaining).` }),
        el('button', {
          type: 'button',
          className: 'btn btn-primary',
          textContent: 'Open Capsule Early',
          onClick: () => {
            mem.capsuleUnlockDate = null;
            saveState();
            renderVault();
            openDetailModal(mem.id);
            showToast('Time Capsule unlocked');
          }
        })
      ]));
    } else {
      if (mem.mediaType === 'YOUTUBE' && mem.youtubeUrl) {
        const ytId = extractYouTubeId(mem.youtubeUrl);
        if (ytId) {
          body.appendChild(el('iframe', {
            className: 'yt-frame',
            src: `https://www.youtube-nocookie.com/embed/${ytId}?rel=0`,
            title: mem.title,
            allow: 'accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture',
            allowfullscreen: 'true'
          }));
          body.appendChild(el('a', {
            href: `https://www.youtube.com/watch?v=${encodeURIComponent(ytId)}`,
            target: '_blank',
            rel: 'noopener noreferrer',
            className: 'btn btn-outline btn-sm',
            style: 'justify-self:start;',
            textContent: 'Open in YouTube ↗'
          }));
        }
        body.appendChild(el('div', {
          className: 'notice-box',
          textContent: 'Unlisted does not mean private — anyone with this link may watch or share it. Saving a link does not download or permanently preserve the video.'
        }));
      } else if (mem.mediaUri) {
        body.appendChild(el('img', {
          className: 'detail-media-img',
          src: resolveCoverPath(mem.mediaUri),
          alt: mem.title
        }));
      }

      body.appendChild(el('h2', { id: 'detailTitle', textContent: mem.title }));
      const meta = [formatShortDate(mem.memoryDate)];
      if (mem.location) meta.push(mem.location);
      const colName = getCollectionName(mem.collectionId);
      if (colName) meta.push(colName);
      body.appendChild(el('div', { className: 'detail-meta-row' }, meta.map(txt => el('span', { textContent: txt }))));

      if (mem.description) {
        body.appendChild(el('div', { className: 'detail-story', textContent: mem.description }));
      }
      const tags = (mem.tagsText || '').split(',').map(t => t.trim()).filter(Boolean);
      if (tags.length) {
        body.appendChild(el('div', { className: 'tag-row' }, tags.map(t => el('span', { className: 'tag-pill', textContent: `#${t}` }))));
      }
    }
    document.getElementById('detailModal').classList.remove('hidden');
  }

  function setActiveTab(tab) {
    state.activeTab = tab;
    document.querySelectorAll('.vault-tab').forEach(b => {
      const active = b.dataset.tab === tab;
      b.classList.toggle('active', active);
      b.setAttribute('aria-selected', String(active));
    });
    renderVault();
  }

  function bindEvents() {
    document.querySelectorAll('.vault-tab').forEach(btn => {
      btn.addEventListener('click', () => setActiveTab(btn.dataset.tab));
    });

    document.querySelectorAll('#typeFilterChips .chip').forEach(chip => {
      chip.addEventListener('click', () => {
        state.typeFilter = chip.dataset.filter;
        document.querySelectorAll('#typeFilterChips .chip').forEach(c => c.classList.toggle('active', c === chip));
        renderVault();
      });
    });

    document.getElementById('searchInput').addEventListener('input', e => {
      state.searchQuery = e.target.value;
      renderVault();
    });

    document.getElementById('sortSelect').addEventListener('change', e => {
      state.sortOrder = e.target.value;
      renderVault();
    });

    document.getElementById('clearCollectionFilterBtn').addEventListener('click', () => {
      state.collectionFilter = null;
      renderVault();
    });

    document.getElementById('addMemoryBtn').addEventListener('click', () => openMemoryModal(null));
    document.getElementById('addCollectionBtn').addEventListener('click', openCollectionModal);
    document.getElementById('loadSamplesBtn').addEventListener('click', loadSampleMemories);
    document.getElementById('heroSampleBtn').addEventListener('click', () => {
      if (!state.memories.length) loadSampleMemories();
      document.getElementById('vault').scrollIntoView({ behavior: 'smooth' });
    });

    document.getElementById('clearVaultBtn').addEventListener('click', () => {
      if (!confirm('Clear all memories stored in this browser vault?')) return;
      state.memories = [];
      state.collections = DEFAULT_COLLECTIONS.map(c => ({ ...c }));
      state.collectionFilter = null;
      saveState();
      renderVault();
      showToast('Browser vault cleared');
    });

    // Export JSON compatible with Android BackupManager
    document.getElementById('exportJsonBtn').addEventListener('click', () => {
      const payload = JSON.stringify({
        app: 'MEMORA',
        version: 1,
        exportedAt: Date.now(),
        collections: state.collections,
        memories: state.memories
      }, null, 2);
      const blob = new Blob([payload], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = el('a', { href: url, download: 'memora_backup.json' });
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
      showToast(`Exported ${state.memories.length} memories`);
    });

    // Import JSON from Android or Web backup
    document.getElementById('importJsonBtn').addEventListener('click', () => {
      document.getElementById('importJsonInput').click();
    });
    document.getElementById('importJsonInput').addEventListener('change', async e => {
      const file = e.target.files?.[0];
      if (!file) return;
      try {
        const text = await file.text();
        const data = JSON.parse(text);
        if (data.app !== 'MEMORA' || !Array.isArray(data.memories)) {
          throw new Error('Not a MEMORA backup file');
        }
        const colMap = {};
        let newCols = 0;
        (data.collections || []).forEach(c => {
          const match = state.collections.find(ec => ec.name.toLowerCase() === String(c.name).toLowerCase());
          if (match) colMap[c.id] = match.id;
          else {
            const nid = nextId(state.collections);
            state.collections.push({
              id: nid,
              name: String(c.name),
              description: String(c.description || ''),
              coverImage: c.coverImage || 'assets/img_hero_vault.jpg',
              createdAt: c.createdAt || Date.now()
            });
            colMap[c.id] = nid;
            newCols++;
          }
        });
        let newMems = 0;
        data.memories.forEach(m => {
          state.memories.unshift({
            id: nextId(state.memories),
            title: String(m.title || 'Untitled Memory'),
            description: String(m.description || ''),
            mediaType: m.mediaType || 'NOTE',
            mediaUri: m.mediaUri || null,
            youtubeUrl: m.youtubeUrl || null,
            thumbnailUri: m.thumbnailUri || null,
            dateCreated: m.dateCreated || Date.now(),
            memoryDate: m.memoryDate || Date.now(),
            location: m.location || null,
            collectionId: m.collectionId != null ? (colMap[m.collectionId] ?? null) : null,
            isFavourite: Boolean(m.isFavourite),
            tagsText: String(m.tagsText || ''),
            capsuleUnlockDate: m.capsuleUnlockDate || null
          });
          newMems++;
        });
        saveState();
        renderVault();
        showToast(`Imported ${newMems} memories & ${newCols} new collections`);
      } catch (err) {
        showToast(`Import failed: ${err.message}`);
      }
      e.target.value = '';
    });

    function closeModal(modalId) {
      document.getElementById(modalId).classList.add('hidden');
      if (modalId === 'detailModal') {
        // Clear iframe so embedded YouTube playback stops immediately
        document.getElementById('detailBody').innerHTML = '';
      }
    }

    // Modal close buttons, backdrop click & Escape key
    document.querySelectorAll('[data-close-modal]').forEach(btn => {
      btn.addEventListener('click', () => closeModal(btn.dataset.closeModal));
    });
    document.querySelectorAll('.modal-backdrop').forEach(bd => {
      bd.addEventListener('click', e => { if (e.target === bd) closeModal(bd.id); });
    });
    document.addEventListener('keydown', e => {
      if (e.key !== 'Escape') return;
      document.querySelectorAll('.modal-backdrop:not(.hidden)').forEach(bd => closeModal(bd.id));
    });

    // Memory form interactions
    document.getElementById('memType').addEventListener('change', syncModalFields);
    document.getElementById('memCapsuleToggle').addEventListener('change', syncModalFields);
    ['memTitle', 'memDescription', 'memLocation', 'memTags', 'memCollection'].forEach(id => {
      document.getElementById(id).addEventListener('input', updateSmartSuggestion);
    });
    document.getElementById('memYoutubeUrl').addEventListener('input', e => {
      const id = extractYouTubeId(e.target.value);
      document.getElementById('ytDetectHint').textContent = !e.target.value.trim()
        ? ''
        : (id ? `Video ID recognized: ${id}` : 'Please enter a valid youtube.com or youtu.be URL.');
    });
    document.getElementById('memPhotoInput').addEventListener('change', e => {
      const file = e.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        state.uploadedPhotoDataUrl = String(reader.result);
        document.getElementById('memPhotoPreview').src = state.uploadedPhotoDataUrl;
        document.getElementById('memPhotoPreviewWrap').classList.remove('hidden');
      };
      reader.readAsDataURL(file);
    });

    document.getElementById('memoryForm').addEventListener('submit', e => {
      e.preventDefault();
      const idRaw = document.getElementById('memId').value;
      const type = document.getElementById('memType').value;
      const ytUrl = document.getElementById('memYoutubeUrl').value.trim();
      if (type === 'YOUTUBE' && !extractYouTubeId(ytUrl)) {
        showToast('Enter a valid YouTube or youtu.be URL');
        return;
      }
      const colRaw = document.getElementById('memCollection').value;
      const isCap = document.getElementById('memCapsuleToggle').checked;
      const existing = idRaw ? state.memories.find(m => Number(m.id) === Number(idRaw)) : null;
      const record = {
        id: idRaw ? Number(idRaw) : nextId(state.memories),
        title: document.getElementById('memTitle').value.trim(),
        description: document.getElementById('memDescription').value.trim(),
        mediaType: type,
        mediaUri: type === 'YOUTUBE' ? null : (state.uploadedPhotoDataUrl || null),
        youtubeUrl: type === 'YOUTUBE' ? ytUrl : null,
        thumbnailUri: type === 'YOUTUBE' ? (existing?.thumbnailUri || null) : null,
        dateCreated: existing?.dateCreated || Date.now(),
        memoryDate: fromDateInputValue(document.getElementById('memDate').value),
        location: document.getElementById('memLocation').value.trim() || null,
        collectionId: colRaw ? Number(colRaw) : null,
        isFavourite: document.getElementById('memFavourite').checked,
        tagsText: document.getElementById('memTags').value.split(',').map(t => t.trim().replace(/^#/, '')).filter(Boolean).join(', '),
        capsuleUnlockDate: isCap ? fromDateInputValue(document.getElementById('memCapsuleDate').value) : null
      };
      if (idRaw) {
        state.memories = state.memories.map(m => Number(m.id) === record.id ? record : m);
      } else {
        state.memories.unshift(record);
      }
      saveState();
      document.getElementById('memoryModal').classList.add('hidden');
      renderVault();
      showToast(idRaw ? 'Memory updated' : 'Memory preserved');
    });

    document.getElementById('collectionForm').addEventListener('submit', e => {
      e.preventDefault();
      state.collections.unshift({
        id: nextId(state.collections),
        name: document.getElementById('colName').value.trim(),
        description: document.getElementById('colDesc').value.trim(),
        coverImage: document.getElementById('colCover').value,
        createdAt: Date.now()
      });
      saveState();
      document.getElementById('collectionModal').classList.add('hidden');
      renderVault();
      showToast('Collection created');
    });

    document.getElementById('detailFavBtn').addEventListener('click', () => {
      const mem = state.memories.find(m => Number(m.id) === Number(state.detailMemoryId));
      if (!mem) return;
      mem.isFavourite = !mem.isFavourite;
      saveState();
      renderVault();
      openDetailModal(mem.id);
    });
    document.getElementById('detailEditBtn').addEventListener('click', () => {
      const mem = state.memories.find(m => Number(m.id) === Number(state.detailMemoryId));
      closeModal('detailModal');
      if (mem) openMemoryModal(mem);
    });
    document.getElementById('detailDeleteBtn').addEventListener('click', () => {
      if (!confirm('Permanently delete this memory from your browser vault?')) return;
      state.memories = state.memories.filter(m => Number(m.id) !== Number(state.detailMemoryId));
      saveState();
      closeModal('detailModal');
      renderVault();
      showToast('Memory removed');
    });
  }

  initTheme();
  loadState();
  bindEvents();
  renderVault();
})();
