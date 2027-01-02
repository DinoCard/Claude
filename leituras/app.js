'use strict';
const KEY = 'leituras.v1';
const DEF_REMINDER = { enabled: false, time: '20:00', lastNotified: null };
const $ = (s, r = document) => r.querySelector(s);
const iso = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const today = () => iso(new Date());
const uid = () => Math.random().toString(36).slice(2, 10) + Date.now().toString(36);

const HOSTED = !!window.LEITURAS_HOSTED; // versão publicada como página: sem rede externa, câmera, downloads diretos ou service worker
const DEF_GOALS = { on: false, unit: 'min', daily: 30, weekly: 210 };
let state = load();
let tab = 'reading';
let editingId = null;

function norm(s) { return { books: s.books, log: s.log || [], goal: s.goal || 12, medals: s.medals || null, goals: { ...DEF_GOALS, ...(s.goals || {}) }, reminder: { ...DEF_REMINDER, ...(s.reminder || {}) } }; }
function load() {
  try {
    const s = JSON.parse(localStorage.getItem(KEY));
    if (s && Array.isArray(s.books)) return norm(s);
  } catch (e) { /* ignora */ }
  return { books: [], log: [], goal: 12, medals: null, goals: { ...DEF_GOALS }, reminder: { ...DEF_REMINDER } };
}
function save() {
  try { localStorage.setItem(KEY, JSON.stringify(state)); } catch (e) { /* armazenamento indisponível */ }
  pushRemote();
}

// ---- armazenamento na conta (versão publicada) ----
let remote = null, pushTimer = 0, writing = false, dirty = false;
const setSync = t => { const n = $('#sync'); if (n) n.textContent = t; };
function pushRemote() {
  if (!remote) return;
  dirty = true; clearTimeout(pushTimer);
  pushTimer = setTimeout(flushRemote, 500);
}
async function flushRemote() {
  if (writing) return;
  writing = true;
  try {
    while (dirty) {
      dirty = false;
      await remote.set({ state: JSON.parse(JSON.stringify(state)), updatedAt: Date.now() });
    }
    setSync('☁️ Salvo na sua conta');
  } catch (e) { setSync('⚠️ Não consegui salvar na conta agora; os dados continuam neste navegador.'); }
  finally { writing = false; }
}
async function initRemote() {
  if (!HOSTED) return;
  setSync('Salvo só neste navegador');
  if (!window.claude || !claude.use) return;
  try {
    const [db, user] = await Promise.all([claude.use('db'), claude.use('user')]);
    const id = user && await user.id();
    if (!db || !id) return;
    const ref = db.doc(`data/users/${id}/leituras`);
    const snap = await new Promise((res, rej) => {
      let un = null;
      const t = setTimeout(() => { if (un) un(); rej(new Error('timeout')); }, 10000);
      un = ref.onSnapshot(sn => { if (!sn.metadata.fromCache) { clearTimeout(t); un && un(); res(sn); } }, e => { clearTimeout(t); rej(e); });
    });
    const saved = snap.exists && snap.data().state;
    if (saved && Array.isArray(saved.books)) {
      state = norm(saved); normalizeQueue();
      try { localStorage.setItem(KEY, JSON.stringify(state)); } catch (e) { /* ok */ }
      remote = ref; render();
      setSync('☁️ Salvo na sua conta');
    } else {
      remote = ref;
      if (state.books.length || state.log.length) pushRemote(); // migra o que já existia neste navegador
      else setSync('☁️ Salvo na sua conta');
    }
  } catch (e) { setSync('Salvo só neste navegador (conta indisponível)'); }
}

// ---- diálogo de aviso/confirmação interno (confirm/alert são bloqueados na página publicada) ----
function ask(msg, { confirm: yes = true } = {}) {
  return new Promise(res => {
    const d = $('#ask');
    $('#ask-msg').textContent = msg;
    $('#ask-no').hidden = !yes;
    const done = v => { d.close(); res(v); };
    $('#ask-yes').onclick = () => done(true);
    $('#ask-no').onclick = () => done(false);
    d.oncancel = () => res(false);
    d.showModal();
  });
}

// ---- gravar arquivo ----
let canDownload = !HOSTED;
async function saveFile(filename, data, mime) {
  if (HOSTED) {
    try {
      const dl = await claude.use('downloads');
      if (!dl) return ask('Download indisponível nesta visualização.', { confirm: false });
      await dl.save({ filename, data });
    } catch (e) { if (!e || e.code !== 'declined') ask('Não foi possível salvar o arquivo.', { confirm: false }); }
    return;
  }
  const a = el('a', { href: URL.createObjectURL(new Blob([data], { type: mime })), download: filename });
  a.click(); URL.revokeObjectURL(a.href);
}

function el(tag, props = {}, ...kids) {
  const n = document.createElement(tag);
  for (const [k, v] of Object.entries(props)) {
    if (k === 'class') n.className = v;
    else if (k.startsWith('on')) n.addEventListener(k.slice(2), v);
    else n[k] = v;
  }
  for (const k of kids.flat()) if (k != null) n.append(k.nodeType ? k : document.createTextNode(k));
  return n;
}

const pct = b => (b.totalPages > 0 ? Math.min(100, Math.round((b.currentPage / b.totalPages) * 100)) : 0);
const stars = n => '★'.repeat(n || 0) + '☆'.repeat(5 - (n || 0));
const fmtDate = d => (d ? d.split('-').reverse().join('/') : '');

const queue = () => state.books.filter(b => b.status === 'want')
  .sort((a, b) => (a.order ?? 1e9) - (b.order ?? 1e9) || (a.addedAt || '').localeCompare(b.addedAt || ''));
const normalizeQueue = () => queue().forEach((b, i) => { b.order = i; });
function moveInQueue(b, to) {
  const q = queue().filter(x => x !== b);
  q.splice(Math.max(0, Math.min(q.length, to)), 0, b);
  q.forEach((x, i) => { x.order = i; });
  save(); render();
}

const coverUrl = (id, size = 'M') => `https://covers.openlibrary.org/b/id/${id}-${size}.jpg`;
let pickedCover = null, pickedCoverUrl = null;

const note = t => $('#results').replaceChildren(el('p', { class: 'meta' }, t));
function searchBooks() {
  const q = form.elements.title.value.trim();
  if (!q) return note('Digite um título primeiro.');
  runSearch('text', q);
}
function searchAuthor() {
  const a = form.elements.author.value.trim();
  if (!a) return note('Digite o nome do autor primeiro.');
  runSearch('author', a);
}
function searchIsbn() {
  const isbn = $('#isbn').value.replace(/[^0-9Xx]/g, '');
  if (isbn.length !== 10 && isbn.length !== 13) return note('ISBN inválido: use 10 ou 13 dígitos.');
  runSearch('isbn', isbn, true);
}

let stream = null, scanTimer = null;
function stopScan() {
  clearInterval(scanTimer);
  if (stream) stream.getTracks().forEach(t => t.stop());
  stream = null; $('#scan').hidden = true;
}
async function startScan() {
  if (!('BarcodeDetector' in window) || !navigator.mediaDevices) return note('Este navegador não lê código de barras. Digite o ISBN (ou use o Chrome no Android).');
  try { stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } }); }
  catch (e) { return note('Sem acesso à câmera. Digite o ISBN manualmente.'); }
  const v = $('#video'); v.srcObject = stream; await v.play();
  $('#scan').hidden = false;
  const det = new BarcodeDetector({ formats: ['ean_13'] });
  scanTimer = setInterval(async () => {
    try {
      const codes = await det.detect(v);
      if (codes.length) { stopScan(); $('#isbn').value = codes[0].rawValue; searchIsbn(); }
    } catch (e) { /* tenta no próximo quadro */ }
  }, 300);
}

const safeImg = u => {
  u = String(u || '').replace(/^http:/, 'https:');
  if (/^data:image\/jpeg;base64,[A-Za-z0-9+/=]+$/.test(u) && u.length < 60000) return u;
  return /^https:\/\/[^\s"'<>]+$/.test(u) ? u : null;
};
const gbKey = () => { try { return localStorage.getItem('leituras.gbkey') || ''; } catch (e) { return ''; } };
let gbLimited = false; // o Google Livros recusou por limite de consultas
let srcStatus = {};
function track(name, p) {
  p.then(v => { const o = srcStatus[name]; if (!o || o.ok) srcStatus[name] = { ok: true, n: (o ? o.n : 0) + v.length }; },
    e => { srcStatus[name] = { ok: false, why: (e && e.why) || 'indisponível' }; });
  return p;
}
async function searchGoogleBooks(q, { lang = '', max = 6, start = 0 } = {}) {
  const key = gbKey();
  const r = await fetch(`https://www.googleapis.com/books/v1/volumes?maxResults=${max}&startIndex=${start}&printType=books${lang ? '&langRestrict=' + lang : ''}${key ? '&key=' + encodeURIComponent(key) : ''}&q=` + encodeURIComponent(q));
  if (!r.ok) {
    let info = {};
    try { info = (await r.json()).error || {}; } catch (e) { /* sem corpo */ }
    const reason = String((info.errors && info.errors[0] && info.errors[0].reason) || info.status || r.status);
    const msg = String(info.message || '');
    let why;
    if (/API key not valid|keyInvalid|API_KEY_INVALID|badRequest/i.test(reason + msg) && key) why = 'chave inválida (confira se foi colada inteira)';
    else if (/accessNotConfigured|SERVICE_DISABLED|has not been used|is disabled/i.test(reason + msg)) why = 'Books API não ativada neste projeto';
    else if (/referer|API_KEY_HTTP_REFERRER|API_KEY_SERVICE_BLOCKED|blocked/i.test(reason + msg)) why = 'chave com restrição que bloqueia o app';
    else if (r.status === 429 || /quota|rateLimit|dailyLimit/i.test(reason + msg)) { gbLimited = true; why = key ? 'limite de consultas da sua chave' : 'limite de consultas (sem chave)'; }
    else why = `erro ${r.status}` + (reason && reason !== String(r.status) ? ` (${reason})` : '');
    const err = new Error('limit'); err.why = why; throw err;
  }
  return ((await r.json()).items || []).map(it => it.volumeInfo || {}).filter(v => v.title).map(v => {
    const img = safeImg(v.imageLinks && (v.imageLinks.thumbnail || v.imageLinks.smallThumbnail));
    return { title: v.subtitle && v.title.length < 40 ? `${v.title}: ${v.subtitle}` : v.title, authors: v.authors || [], pages: v.pageCount || 0, coverUrl: img, thumb: img, genre: guessGenre(v.categories), lang: v.language || '', isbns: (v.industryIdentifiers || []).map(i => i.identifier) };
  });
}
// BrasilAPI: junta CBL, Mercado Editorial, Open Library e Google Livros; só aceita ISBN.
async function searchBrasilApi(isbn) {
  const r = await fetch('https://brasilapi.com.br/api/isbn/v1/' + isbn);
  if (r.status === 404) return [];
  if (!r.ok) throw new Error(r.status);
  const v = await r.json();
  if (!v || !v.title) return [];
  const img = safeImg(v.cover_url);
  return [{ title: v.subtitle && v.title.length < 40 ? `${v.title}: ${v.subtitle}` : v.title, authors: Array.isArray(v.authors) ? v.authors : [], pages: Number(v.page_count) || 0, coverUrl: img, thumb: img, genre: guessGenre(v.subjects), lang: 'pt', isbns: [v.isbn] }];
}
// Brasil: grupos de registro de ISBN 85 e 65 (978-85-… e 978-65-…).
const isBrIsbn = v => /^97(8)(85|65)/.test(String(v || '').replace(/[^0-9]/g, ''));
const isBr = d => (d.isbns || []).some(isBrIsbn);
const norm1 = t => String(t || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();
// Tira marcas de edição ("edição especial", "capa dura", "box"…) que atrapalham a busca.
function cleanQuery(v) {
  return v.replace(/[(\[][^)\]]*[)\]]/g, ' ')
    .replace(/\b(edi[cç][aã]o|edi[cç][oõ]es)\s+(especial|comemorativa|de luxo|colecionador|limitada|definitiva|de bolso|ilustrada|revista|ampliada|exclusiva|numerada)\b/gi, ' ')
    .replace(/\b(collector'?s?|special|deluxe|limited|anniversary)\s+edition\b/gi, ' ')
    .replace(/\b(capa dura|capa comum|box|kit|livro|edi[cç][aã]o)\b/gi, ' ')
    .replace(/\s+/g, ' ').trim();
}
async function textSearch(value, deep = false) {
  const q = encodeURIComponent(value);
  const okv = r => (r.status === 'fulfilled' ? r.value : null);
  let anyOk = false;
  const run = async (fns) => { const rs = await Promise.allSettled(fns); anyOk = anyOk || rs.some(r => r.status === 'fulfilled'); return rs.flatMap(r => okv(r) || []); };
  const gb = o => track(o.lang ? 'Google (só PT)' : 'Google (todos)', searchGoogleBooks(value, o));
  const docs = await run([gb({ lang: 'pt', max: 40 }), gb({ lang: 'pt', max: 40, start: 40 }), gb({ max: 40 })].concat(deep ? [gb({ lang: 'pt', max: 40, start: 80 }), gb({ max: 40, start: 40 })] : []));
  if (!anyOk) throw new Error('offline');
  return docs;
}
async function lookup(kind, value) {
  if (kind === 'isbn') {
    let docs = [], failed = 0;
    for (const [name, fn] of [['Google Livros', () => searchGoogleBooks('isbn:' + value)], ['BrasilAPI', () => searchBrasilApi(value)]]) {
      try { docs = await track(name, fn()); } catch (e) { failed++; }
      if (docs.length) return docs;
    }
    if (failed === 2) throw new Error('offline');
    return docs;
  }
  if (kind === 'author') {
    const docs = await textSearch(`inauthor:"${value.replace(/"/g, '')}"`, true);
    return rankDocs(docs);
  }
  // Texto: português primeiro; se não achar, tenta de novo sem marcas de edição e, por fim, só com as primeiras palavras.
  const tries = [value, cleanQuery(value), cleanQuery(value).split(' ').slice(0, 4).join(' ')].filter((t, i, a) => t && a.indexOf(t) === i);
  let docs = [];
  for (const t of tries) {
    docs = await textSearch(t);
    if (docs.length) break;
  }
  return rankDocs(docs);
}
function rankDocs(docs) {
  const seen = new Set();
  const isPt = d => d.lang === 'pt' || /^pt/.test(d.lang || '');
  return docs.filter(d => { const k = norm1(d.title) + '|' + norm1(d.authors[0]); if (seen.has(k)) return false; seen.add(k); return true; })
    .sort((a, b) => (isBr(b) - isBr(a)) || (isPt(b) - isPt(a))).slice(0, 120);
}

function srcNote() {
  const parts = Object.entries(srcStatus).map(([n, o]) => o.ok ? `${n} ✓ (${o.n})` : `${n} ✗ ${o.why}`);
  const tip = Object.entries(srcStatus).some(([n, o]) => /^Google/.test(n) && !o.ok) && !gbKey() ? ' Nenhuma chave do Google cadastrada neste aparelho: cole a sua em Progresso → Busca de livros.' : '';
  return el('p', { class: 'meta srcnote' }, (parts.length ? 'Fontes: ' + parts.join(' · ') + '.' : '') + tip);
}
async function runSearch(kind, value, autoPick = false) {
  const box = $('#results');
  gbLimited = false; srcStatus = {};
  box.replaceChildren(el('p', { class: 'meta' }, 'Buscando…'));
  try {
    const docs = await lookup(kind, value);
    if (!docs.length) {
      box.replaceChildren(el('p', { class: 'meta' }, 'Nada encontrado — edições especiais muitas vezes não estão nessas bases. Preencha à mão e use “Foto da capa” para cadastrar a sua edição.'), srcNote());
      return;
    }
    const mkBtn = d => el('button', {
      type: 'button', class: 'result', onclick: () => {
        form.elements.title.value = d.title || form.elements.title.value;
        form.elements.author.value = d.authors[0] || form.elements.author.value;
        if (d.pages) form.elements.totalPages.value = d.pages;
        if (d.genre && !form.elements.genre.value.trim()) form.elements.genre.value = d.genre;
        pickedCover = d.coverId || null; pickedCoverUrl = d.coverUrl || null; paintCover();
        box.replaceChildren(el('p', { class: 'meta' }, (pickedCover || pickedCoverUrl) ? '✓ Dados e capa selecionados.' : '✓ Dados selecionados (sem capa disponível).'));
      }
    }, d.thumb ? el('img', { src: d.thumb, alt: '', loading: 'lazy' }) : el('span', { class: 'nocover' }, '📕'),
      el('span', {}, el('b', {}, d.title), el('br'), d.authors.slice(0, 2).join(', ') + (d.pages ? ` · ${d.pages} págs` : '') + (isBr(d) ? ' · 🇧🇷 Brasil' : d.lang ? ` · ${d.lang.slice(0, 2).toUpperCase()}` : '')));
    const nBr = docs.filter(isBr).length;
    let onlyBr = nBr > 0;
    const paint = () => {
      const list = onlyBr ? docs.filter(isBr) : docs;
      const toggle = nBr && nBr < docs.length ? el('button', { type: 'button', class: 'brtoggle', onclick: () => { onlyBr = !onlyBr; paint(); } }, onlyBr ? `🇧🇷 Só edições do Brasil (${nBr}) — tocar para ver todas (${docs.length})` : `Mostrando todas (${docs.length}) — tocar para só Brasil (${nBr})`) : null;
      const btns = list.map(mkBtn);
      box.replaceChildren(...(list.length > 1 ? [el('p', { class: 'meta' }, `${list.length} resultados — toque no certo`)] : []), toggle, ...btns, srcNote());
      box.scrollTop = 0;
      return btns;
    };
    const btns = paint();
    if (autoPick && btns.length === 1) btns[0].click();
  } catch (e) {
    box.replaceChildren(el('p', { class: 'meta' }, 'Não foi possível buscar agora (sem conexão?). Você pode preencher manualmente.'));
  }
}

let focusId = null;
function handle(b, c, pos, n) {
  const h = el('div', { class: 'handle', tabIndex: 0, role: 'button', title: 'Arraste para reordenar', ariaLabel: `Reordenar: ${b.title}. Use as setas ou arraste.` }, icon('grip', 'fill'));
  h.dataset.id = b.id;
  h.addEventListener('keydown', e => {
    const to = e.key === 'ArrowUp' ? pos - 1 : e.key === 'ArrowDown' ? pos + 1 : null;
    if (to === null) return;
    e.preventDefault();
    if (to >= 0 && to < n) { focusId = b.id; moveInQueue(b, to); }
  });
  let drag = null;
  h.addEventListener('pointerdown', e => {
    if (e.button > 0) return;
    const cards = [...document.querySelectorAll('#view .card.queued')];
    const rects = cards.map(x => x.getBoundingClientRect());
    drag = { y0: e.clientY + window.scrollY, y: e.clientY, cards, centers: rects.map(r => r.top + window.scrollY + r.height / 2), h: rects[pos].height + 12, target: pos, raf: 0 };
    h.setPointerCapture(e.pointerId);
    drag.raf = requestAnimationFrame(autoScroll);
    c.classList.add('dragging');
    e.preventDefault();
  });
  const EDGE = 80, MAX = 20;
  const autoScroll = () => {
    if (!drag) return;
    const y = drag.y, vh = window.innerHeight;
    const v = y < EDGE ? -MAX * (EDGE - Math.max(y, 0)) / EDGE : y > vh - EDGE ? MAX * (y - (vh - EDGE)) / EDGE : 0;
    if (v) { window.scrollBy({ top: v, behavior: 'instant' }); update(); }
    drag.raf = requestAnimationFrame(autoScroll);
  };
  h.addEventListener('pointermove', e => { if (drag) { drag.y = e.clientY; update(); } });
  const update = () => {
    const dy = drag.y + window.scrollY - drag.y0;
    c.style.transform = `translateY(${dy}px)`;
    const mid = drag.centers[pos] + dy;
    drag.target = drag.centers.filter((cy, j) => j !== pos && cy < mid).length;
    drag.cards.forEach((x, j) => {
      if (j === pos) return;
      const down = pos < drag.target && j > pos && j <= drag.target;
      const up = pos > drag.target && j < pos && j >= drag.target;
      x.style.transform = down ? `translateY(${-drag.h}px)` : up ? `translateY(${drag.h}px)` : '';
    });
  };
  const end = commit => {
    if (!drag) return;
    const { target, cards, raf } = drag; cancelAnimationFrame(raf); drag = null;
    c.classList.remove('dragging');
    if (commit && target !== pos) { focusId = b.id; moveInQueue(b, target); }
    else cards.forEach(x => { x.style.transform = ''; });
  };
  h.addEventListener('pointerup', () => end(true));
  h.addEventListener('pointercancel', () => end(false));
  return h;
}

function logPages(bookId, pages) {
  if (pages > 0) state.log.push({ id: uid(), bookId, date: today(), pages });
}

function setProgress(b, page) {
  page = Math.max(0, Math.floor(page) || 0);
  if (b.totalPages > 0) page = Math.min(page, b.totalPages);
  logPages(b.id, page - b.currentPage);
  b.currentPage = page;
  if (b.totalPages > 0 && page >= b.totalPages) finish(b, false);
  save(); render();
}

function finish(b, logRest = true) {
  if (logRest && b.totalPages > b.currentPage) logPages(b.id, b.totalPages - b.currentPage);
  if (b.totalPages > 0) b.currentPage = b.totalPages;
  b.status = 'done';
  b.finishedAt = b.finishedAt || today();
  if (!b.startedAt) b.startedAt = b.finishedAt;
}

function render() { renderView(); checkReminder(); checkMedals(); }

// ---- lembretes ----
const pad = n => String(n).padStart(2, '0');
function reminderDue() {
  const r = state.reminder;
  if (!r.enabled) return false;
  const now = new Date();
  if (`${pad(now.getHours())}:${pad(now.getMinutes())}` < r.time) return false;
  return !state.log.some(l => l.date === today());
}
function checkReminder() {
  const box = $('#banner');
  box.replaceChildren();
  if (!reminderDue()) return;
  const cur = state.books.find(b => b.status === 'reading');
  const text = cur ? `Hora de ler! Continue “${cur.title}”.` : 'Hora de ler! Escolha um livro da fila para começar.';
  box.append(el('div', { class: 'banner' }, el('span', {}, '📖 ' + text),
    el('button', { onclick: () => { tab = cur ? 'reading' : 'want'; render(); } }, cur ? 'Registrar leitura' : 'Ver fila')));
  const r = state.reminder;
  if (r.lastNotified !== today() && !HOSTED && 'Notification' in window && Notification.permission === 'granted') {
    r.lastNotified = today(); save();
    const opts = { body: text, icon: 'icon.svg', tag: 'leitura-diaria' };
    if ('serviceWorker' in navigator && navigator.serviceWorker.controller) navigator.serviceWorker.ready.then(reg => reg.showNotification('Minhas Leituras', opts)).catch(() => {});
    else new Notification('Minhas Leituras', opts);
  }
}
setInterval(checkReminder, 60000);
document.addEventListener('visibilitychange', () => { if (!document.hidden) checkReminder(); });

function downloadIcs() {
  const [hh, mm] = state.reminder.time.split(':');
  const d = new Date();
  const stamp = d.toISOString().replace(/[-:]/g, '').slice(0, 15) + 'Z';
  const start = `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}T${hh}${mm}00`;
  const ics = ['BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//Minhas Leituras//PT', 'BEGIN:VEVENT',
    `UID:${uid()}@leituras`, `DTSTAMP:${stamp}`, `DTSTART:${start}`, 'DURATION:PT30M', 'RRULE:FREQ=DAILY',
    'SUMMARY:📖 Hora de ler', 'DESCRIPTION:Lembrete diário de leitura', 'BEGIN:VALARM', 'ACTION:DISPLAY',
    'DESCRIPTION:Hora de ler', 'TRIGGER:PT0M', 'END:VALARM', 'END:VEVENT', 'END:VCALENDAR'].join('\r\n');
  saveFile('lembrete-leitura.ics', ics, 'text/calendar');
}

// ---- ícones e visual ----
const ICONS = {
  reading: '<path d="M2 4h6a4 4 0 0 1 4 4v12a3 3 0 0 0-3-3H2z"/><path d="M22 4h-6a4 4 0 0 0-4 4v12a3 3 0 0 1 3-3h7z"/>',
  want: '<path d="M8 6h13M8 12h13M8 18h13"/><circle cx="3.5" cy="6" r="1"/><circle cx="3.5" cy="12" r="1"/><circle cx="3.5" cy="18" r="1"/>',
  done: '<path d="M22 11.1V12a10 10 0 1 1-5.9-9.1"/><path d="M22 4 12 14l-3-3"/>',
  stats: '<path d="M12 20V10M18 20V4M6 20v-4"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  edit: '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z"/>',
  flame: '<path d="M12 2c1 4 5 5.5 5 10a5 5 0 0 1-10 0c0-2 1-3 2-4 0 2 1 3 2 3 0-3-1-6 1-9z"/>',
  grip: '<circle cx="9" cy="6" r="1.6"/><circle cx="15" cy="6" r="1.6"/><circle cx="9" cy="12" r="1.6"/><circle cx="15" cy="12" r="1.6"/><circle cx="9" cy="18" r="1.6"/><circle cx="15" cy="18" r="1.6"/>'
};
function icon(name, cls = '') {
  const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  s.setAttribute('viewBox', '0 0 24 24'); s.setAttribute('class', 'ic ' + cls); s.setAttribute('aria-hidden', 'true');
  s.innerHTML = ICONS[name];
  return s;
}
const GENRES = ['Romance', 'Ficção e literatura', 'Literatura brasileira', 'Clássicos', 'Fantasia', 'Ficção científica', 'Suspense e policial', 'Terror', 'Poesia', 'Contos e crônicas',
  'Biografia', 'História', 'Filosofia', 'Psicologia', 'Autoajuda', 'Negócios', 'Ciências', 'Religião e espiritualidade', 'Infantojuvenil', 'Quadrinhos e mangás', 'Técnico e educação', 'Outros'];
const GENRE_RULES = [
  [/fantasy|fantasia/i, 'Fantasia'], [/science fiction|fic[cç][aã]o cient[ií]fica|sci-?fi/i, 'Ficção científica'],
  [/mystery|thriller|suspense|policial|crime|detective|detetive/i, 'Suspense e policial'], [/horror|terror/i, 'Terror'],
  [/poetry|poesia|poemas|poems/i, 'Poesia'], [/short stories|contos|cr[oô]nicas|essays?|ensaios/i, 'Contos e crônicas'],
  [/comic|graphic novel|quadrinhos|mang[aá]/i, 'Quadrinhos e mangás'], [/juvenile|children|infantil|infantojuvenil|young adult|juvenil/i, 'Infantojuvenil'],
  [/biograph|memoir|biografia|mem[oó]rias|autobiog/i, 'Biografia'], [/philosoph|filosofia/i, 'Filosofia'], [/psycholog|psicologia|psican[aá]lise/i, 'Psicologia'],
  [/self-help|autoajuda|desenvolvimento pessoal|personal growth/i, 'Autoajuda'], [/business|economics|neg[oó]cios|administra|financ|marketing|investiment/i, 'Negócios'],
  [/religio|spiritual|espirit|teolog|b[ií]blia|bible/i, 'Religião e espiritualidade'], [/history|hist[oó]ria/i, 'História'],
  [/science|ci[eê]ncia|physics|f[ií]sica|mathematic|matem[aá]tica|biology|biologia|computer|computa/i, 'Ciências'], [/education|educa[cç][aã]o|technical|t[eé]cnic|engenharia|direito|law/i, 'Técnico e educação'],
  [/brazilian|literatura brasileira|brasil/i, 'Literatura brasileira'], [/classic|cl[aá]ssic/i, 'Clássicos'],
  [/romance|love stories|romantic|romântic/i, 'Romance'], [/fiction|fic[cç][aã]o|literat|literary|novel/i, 'Ficção e literatura']
];
function guessGenre(list) {
  const t = (list || []).join(' | ');
  if (!t) return '';
  for (const [re, g] of GENRE_RULES) if (re.test(t)) return g;
  return '';
}
const TABS = [['reading', 'Lendo'], ['want', 'Fila'], ['done', 'Lidos'], ['stats', 'Progresso']];
const TITLES = { reading: 'Lendo agora', want: 'Próximas leituras', done: 'Lidos', stats: 'Seu progresso' };
const PALETTES = [['#1d6f5b', '#34b08c'], ['#b4532a', '#e58a4b'], ['#3b4a8f', '#6c7fd6'], ['#8a3b6b', '#d06aa6'], ['#2f6b8f', '#56b0d8'], ['#6b5b2f', '#c2a552']];
function cover(b, size = 'md') {
  const src = b.coverUrl ? safeImg(b.coverUrl) : b.coverId ? coverUrl(b.coverId) : null;
  if (src && !HOSTED) return el('img', { class: `cover ${size}`, src, alt: 'Capa de ' + b.title, loading: 'lazy' });
  const h = [...b.title].reduce((a, c) => (a * 31 + c.charCodeAt(0)) >>> 0, 7) % PALETTES.length;
  const d = el('div', { class: `cover ${size}`, ariaHidden: 'true' }, el('span', {}, ((b.title.match(/\p{L}/u) || ['?'])[0]).toUpperCase()));
  d.style.background = `linear-gradient(145deg,${PALETTES[h][0]},${PALETTES[h][1]})`;
  return d;
}
function streakCount() {
  const set = new Set(state.log.map(l => l.date));
  let n = 0; const d = new Date();
  if (!set.has(iso(d))) d.setDate(d.getDate() - 1);
  while (set.has(iso(d))) { n++; d.setDate(d.getDate() - 1); }
  return n;
}
function buildNav() {
  const nav = $('#tabs');
  TABS.forEach(([id, label]) => {
    const btn = el('button', { type: 'button' }, icon(id), label);
    btn.dataset.tab = id;
    nav.append(btn);
  });
  $('#btn-add').append(icon('plus'));
}

function reminderCard() {
  const r = state.reminder;
  const on = el('input', { type: 'checkbox', checked: r.enabled, id: 'rem-on', class: 'switch', role: 'switch' });
  const time = el('input', { type: 'time', value: r.time, id: 'rem-time', ariaLabel: 'Horário do lembrete' });
  on.addEventListener('change', () => { r.enabled = on.checked; save(); render(); });
  time.addEventListener('change', () => { if (time.value) { r.time = time.value; r.lastNotified = null; save(); render(); } });
  const perm = !HOSTED && 'Notification' in window ? Notification.permission : 'unsupported';
  const kids = [el('h2', {}, '🔔 Lembrete diário'),
    el('div', { class: 'toggle' }, el('label', { htmlFor: 'rem-on' }, 'Lembrar-me de ler às'), time, on),
    el('p', { class: 'meta' }, 'Se você não tiver registrado leitura no dia, o app mostra um aviso a partir desse horário quando estiver aberto. ' + (canDownload ? 'Para um lembrete que toca mesmo com o app fechado, adicione ao calendário do celular.' : ''))];
  const row = el('div', { class: 'btn-row' }, canDownload ? el('button', { onclick: downloadIcs }, '📅 Adicionar ao calendário') : null);
  if (!HOSTED && perm === 'default') row.append(el('button', { onclick: () => Notification.requestPermission().then(render) }, '🔔 Ativar notificações'));
  kids.push(row);
  if (perm === 'granted') kids.push(el('p', { class: 'meta' }, '✓ Notificações ativadas (só com o app aberto ou em segundo plano).'));
  if (perm === 'denied') kids.push(el('p', { class: 'meta' }, 'Notificações bloqueadas no navegador; o aviso aparece só dentro do app.'));
  return el('div', { class: 'card' }, ...kids);
}

let lastTab = null;
// ---- recomendação: o que ler a seguir, a partir do seu histórico ----
let recIdx = 0;
const avgOf = a => a.reduce((s, x) => s + x, 0) / a.length;
function rankQueue(list) {
  const done = state.books.filter(b => b.status === 'done');
  const bySeg = new Map(), byAuthor = new Map();
  done.forEach(b => {
    const g = (b.genre || '').trim(), a = norm1(b.author);
    if (g) (bySeg.get(g) || bySeg.set(g, []).get(g)).push(b);
    if (a) (byAuthor.get(a) || byAuthor.set(a, []).get(a)).push(b);
  });
  const liked = done.filter(b => b.rating >= 4 && b.totalPages > 0).map(b => b.totalPages).sort((x, y) => x - y);
  const medPages = liked.length ? liked[Math.floor(liked.length / 2)] : 0;
  const last = done.slice().sort((a, b) => (b.finishedAt || '').localeCompare(a.finishedAt || ''))[0];
  const rate = arr => { const r = arr.filter(b => b.rating > 0).map(b => b.rating); return r.length ? avgOf(r) : 3.5; };
  const q = queue();
  return list.map(b => {
    let score = 0; const why = [];
    const g = (b.genre || '').trim(), seg = g && bySeg.get(g);
    if (seg) {
      const av = rate(seg), sc = (av - 3) * 2 + Math.min(seg.length, 5) * 0.2;
      score += sc;
      if (sc > 0.8) why.push(`você costuma gostar de ${g} (${seg.length} ${seg.length === 1 ? 'livro lido' : 'livros lidos'}${seg.some(x => x.rating) ? ', nota média ' + av.toFixed(1).replace('.', ',') : ''})`);
    } else if (g && done.length >= 3) { score += 0.4; why.push(`é um segmento novo para você (${g})`); }
    const au = byAuthor.get(norm1(b.author));
    if (au) {
      const av = rate(au); const sc = av >= 4 ? 1.5 : av >= 3 ? 0.6 : -0.5;
      score += sc;
      if (sc > 1) why.push(`você já leu ${b.author} e curtiu`);
    }
    if (medPages && b.totalPages) {
      const d = Math.abs(Math.log(b.totalPages / medPages));
      score -= d * 0.8;
      if (d < 0.25) why.push(`tem o tamanho dos livros que você mais gosta (~${medPages} págs)`);
    }
    if (last && g && (last.genre || '').trim() === g) score -= 0.5;
    else if (last && g && (last.genre || '').trim() && (last.genre || '').trim() !== g) why.push('muda de ares depois do último livro');
    score += 0.3 * (1 - q.indexOf(b) / Math.max(1, q.length));
    return { b, score, why: why.slice(0, 2) };
  }).sort((a, b) => b.score - a.score);
}
function recommendCard(list) {
  if (list.length < 2) return null;
  const done = state.books.filter(b => b.status === 'done').length;
  const ranked = rankQueue(list);
  const i = recIdx % ranked.length, r = ranked[i];
  const reason = done ? (r.why.length ? 'Porque ' + r.why.join(' e ') + '.' : 'Combina com o seu histórico e a posição na fila.') : 'Ainda sem histórico: comece pelo primeiro da fila. Conforme você terminar e avaliar livros, as sugestões ficam melhores.';
  return el('div', { class: 'card rec' },
    el('div', { class: 'rectop' }, el('span', { class: 'pill next' }, '✨ Sugestão para você'), el('small', { class: 'meta' }, `${i + 1} de ${ranked.length}`)),
    el('div', { class: 'row', style: 'align-items:flex-start;margin-top:10px' }, cover(r.b, 'sm'),
      el('div', { class: 'info' }, el('h3', {}, r.b.title), r.b.author ? el('div', { class: 'author' }, r.b.author) : null,
        el('p', { class: 'meta', style: 'margin:6px 0 0' }, reason))),
    el('div', { class: 'controls', style: 'margin-top:10px' },
      el('button', { class: 'primary', onclick: () => { r.b.status = 'reading'; r.b.startedAt = today(); normalizeQueue(); save(); tab = 'reading'; render(); } }, 'Começar a ler'),
      el('span', { class: 'spacer' }),
      el('button', { class: 'ghostbtn', onclick: () => { recIdx++; renderView(); } }, 'Outra sugestão')));
}
let queueFilter = null; // null = todos; '__none' = sem segmento; senão o nome do segmento
const segOf = b => (b.genre || '').trim();
function filterBar(q) {
  const counts = new Map();
  q.forEach(b => { const g = segOf(b) || '__none'; counts.set(g, (counts.get(g) || 0) + 1); });
  if (counts.size < 2 && !queueFilter) return null;
  const chip = (key, label, n) => el('button', { type: 'button', class: 'fchip' + (queueFilter === key ? ' on' : ''), ariaPressed: String(queueFilter === key),
    onclick: () => { queueFilter = queueFilter === key ? null : key; renderView(); } }, label, el('small', {}, String(n)));
  const segs = [...counts].filter(([g]) => g !== '__none').sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0], 'pt'));
  const bar = el('div', { class: 'fbar', role: 'group', ariaLabel: 'Filtrar a fila por segmento' },
    chip(null, 'Todos', q.length), ...segs.map(([g, n]) => chip(g, g, n)), counts.has('__none') ? chip('__none', 'Sem segmento', counts.get('__none')) : null);
  return bar;
}
function renderView() {
  document.querySelectorAll('#tabs button').forEach(t => t.classList.toggle('active', t.dataset.tab === tab));
  $('#kicker').textContent = new Date().toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' });
  $('#page-title').textContent = TITLES[tab];
  const sc = streakCount();
  $('#streak').replaceChildren(...(sc ? [el('span', { class: 'streak', title: 'Dias seguidos lendo' }, icon('flame', 'fill'), String(sc))] : []));
  const v = $('#view');
  v.replaceChildren();
  v.classList.toggle('enter', lastTab !== tab); lastTab = tab;
  if (tab === 'stats') { v.append(...renderStats().filter(Boolean)); return; }
  if (tab === 'reading') v.append(goalsBanner());
  let list = tab === 'want' ? queue() : state.books.filter(b => b.status === tab)
    .sort((a, b) => (b.finishedAt || b.startedAt || b.addedAt || '').localeCompare(a.finishedAt || a.startedAt || a.addedAt || ''));
  if (tab === 'want' && list.length) {
    const present = new Set(list.map(b => segOf(b) || '__none'));
    if (queueFilter && !present.has(queueFilter)) queueFilter = null;
    const bar = filterBar(list);
    if (bar) v.append(bar);
    if (queueFilter) {
      list = list.filter(b => (segOf(b) || '__none') === queueFilter);
      v.append(el('p', { class: 'meta fnote' }, `${list.length} ${list.length === 1 ? 'livro' : 'livros'} em “${queueFilter === '__none' ? 'Sem segmento' : queueFilter}”. Para reordenar a fila, toque em “Todos”.`));
    }
    const rc = recommendCard(list); if (rc) v.append(rc);
    if (list.length > 1) v.append(el('button', { type: 'button', class: 'dice', onclick: async () => {
      const pick = list[Math.floor(Math.random() * list.length)];
      if (await ask(`Sorteei: “${pick.title}”${pick.author ? ' — ' + pick.author : ''}. Quer começar a ler agora?`)) {
        pick.status = 'reading'; pick.startedAt = today(); normalizeQueue(); save(); tab = 'reading'; render();
      }
    } }, '🎲 Sortear uma leitura' + (queueFilter ? ' deste segmento' : '')));
  }
  const paused = tab === 'reading' ? state.books.filter(b => b.status === 'paused').sort((a, b) => (b.pausedAt || '').localeCompare(a.pausedAt || '')) : [];
  if (!list.length && !paused.length) {
    const txt = {
      reading: ['Nenhum livro em andamento', 'Comece um livro da sua fila ou adicione um novo.'],
      want: ['Sua fila está vazia', 'Adicione os livros que você quer ler e organize a ordem arrastando.'],
      done: ['Nada por aqui ainda', 'Os livros que você terminar aparecem aqui, com suas notas.']
    }[tab];
    v.append(el('div', { class: 'empty' }, el('div', { class: 'bubble' }, icon(tab)), el('h3', {}, txt[0]), el('p', {}, txt[1]),
      el('button', { class: 'primary', onclick: () => openDialog() }, 'Adicionar livro')));
  } else {
    if (tab === 'reading' && !list.length) v.append(el('p', { class: 'meta' }, 'Nenhum livro em andamento agora. Retome um pausado ou comece um da fila.'));
    v.append(...list.map((b, i) => { const c = card(b); c.style.setProperty('--i', i); return c; }));
    if (paused.length) v.append(el('h3', { class: 'sechead' }, `⏸ Pausados (${paused.length})`), ...paused.map((b, i) => { const c = card(b); c.style.setProperty('--i', i); return c; }));
  }
  if (focusId) { const f = $(`[data-id="${focusId}"]`); if (f) f.focus(); focusId = null; }
}

// ---- cronômetro e ritmo ----
const timerGet = () => { try { return JSON.parse(localStorage.getItem('leituras.timer') || 'null'); } catch (e) { return null; } };
const fmtClock = ms => { const t = Math.floor(ms / 1000), h = Math.floor(t / 3600), m = Math.floor(t % 3600 / 60), s = t % 60; return (h ? h + ':' + pad(m) : m) + ':' + pad(s); };
function timerStart(b) { try { localStorage.setItem('leituras.timer', JSON.stringify({ id: b.id, t: Date.now() })); } catch (e) { /* ok */ } render(); }
function timerStop(b) {
  const t = timerGet(); try { localStorage.removeItem('leituras.timer'); } catch (e) { /* ok */ }
  const min = t ? Math.round((Date.now() - t.t) / 60000) : 0;
  if (min >= 1) { state.log.push({ id: uid(), bookId: b.id, date: today(), pages: 0, min }); save(); }
  render();
}
setInterval(() => { const t = timerGet(); document.querySelectorAll('.clock').forEach(n => { if (t) n.textContent = '⏱ ' + fmtClock(Date.now() - t.t); }); }, 1000);
// Tempo restante: usa o seu ritmo no livro, depois o ritmo geral cronometrado e, sem dados, 40 págs/hora.
function speedFor(b) {
  const minsOf = id => state.log.filter(l => l.bookId === id).reduce((s, l) => s + (l.min || 0), 0);
  const mb = minsOf(b.id);
  if (mb >= 10 && b.currentPage > 0) return { pph: b.currentPage / (mb / 60), src: 'seu ritmo neste livro' };
  let pages = 0, mins = 0;
  state.books.forEach(x => { const m = minsOf(x.id); if (m >= 10 && x.currentPage > 0) { pages += x.currentPage; mins += m; } });
  if (mins >= 30) return { pph: pages / (mins / 60), src: 'seu ritmo médio' };
  return { pph: 40, src: 'estimativa de 40 págs/hora; use o cronômetro para personalizar' };
}
function remainingInfo(b) {
  if (!(b.totalPages > 0)) return null;
  const rem = b.totalPages - b.currentPage;
  if (rem <= 0) return null;
  const { pph, src } = speedFor(b);
  const min = Math.max(1, Math.round(rem / pph * 60 / 5) * 5 || 5);
  const txt = min >= 60 ? `${Math.floor(min / 60)}h${min % 60 ? pad(min % 60) : ''}` : `${min}min`;
  return el('div', { class: 'remain', title: src }, el('b', {}, '⏳ ≈ ' + txt), ` restantes · ${rem} págs`, el('small', {}, ' (' + src + ')'));
}
function paceInfo(b) {
  const logs = state.log.filter(l => l.bookId === b.id);
  const bits = [];
  const withPages = logs.filter(l => l.pages > 0);
  const dates = [...new Set(withPages.map(l => l.date))].sort();
  if (b.totalPages && dates.length >= 2 && b.currentPage < b.totalPages) {
    const got = withPages.reduce((s, l) => s + l.pages, 0), days = Math.max(2, daysBetween(dates[0], today()));
    const pace = got / days;
    if (pace > 0) {
      const eta = new Date(); eta.setDate(eta.getDate() + Math.ceil((b.totalPages - b.currentPage) / pace));
      bits.push(`ritmo de ${Math.round(pace)} págs/dia · termina por volta de ${fmtDate(iso(eta))}`);
    }
  }
  const mins = logs.reduce((s, l) => s + (l.min || 0), 0);
  if (mins >= 10 && b.currentPage > 0) bits.push(`≈ ${Math.round(b.currentPage / (mins / 60))} págs/hora (${Math.round(mins / 6) / 10} h cronometradas)`);
  return bits.length ? el('div', { class: 'meta pace' }, bits.join(' · ')) : null;
}
function card(b) {
  const edit = el('button', { class: 'icon-btn', ariaLabel: 'Editar ' + b.title, onclick: () => openDialog(b.id) }, icon('edit'));
  const titleBlock = () => el('div', { class: 'info' }, el('h3', {}, b.title), b.author ? el('div', { class: 'author' }, b.author) : null);

  if (b.status === 'want') {
    const q = queue(), pos = q.indexOf(b);
    const c = el('article', { class: 'card queued' });
    const info = titleBlock();
    info.append(el('div', { class: 'tags' }, el('span', { class: 'pill' + (pos === 0 ? ' next' : '') }, pos === 0 ? 'Próxima leitura' : `${pos + 1}º na fila`),
      b.totalPages ? el('span', { class: 'meta' }, `${b.totalPages} págs`) : null));
    info.append(el('button', { class: 'primary start', onclick: () => { b.status = 'reading'; b.startedAt = today(); normalizeQueue(); save(); tab = 'reading'; render(); } }, 'Começar a ler'));
    c.append(...(queueFilter ? [] : [handle(b, c, pos, q.length)]), el('div', { class: 'pos' + (pos === 0 ? ' next' : '') }, String(pos + 1)), cover(b, 'sm'), info, edit);
    return c;
  }

  const c = el('article', { class: 'card book' });
  c.append(el('div', { class: 'row', style: 'align-items:flex-start' }, cover(b), titleBlock(), edit));
  if (b.status === 'paused') {
    c.classList.add('paused');
    if (b.totalPages) c.append(el('div', { class: 'pbar' }, Object.assign(el('i'), { style: `width:${pct(b)}%` })));
    c.append(el('div', { class: 'pline' },
      el('span', {}, 'Parou na página ', el('b', {}, String(b.currentPage)), b.totalPages ? ` de ${b.totalPages}` : ''),
      el('span', {}, b.pausedAt ? `desde ${fmtDate(b.pausedAt)}` : '')));
    const rp = remainingInfo(b); if (rp) c.append(rp);
    c.append(el('div', { class: 'controls' },
      el('button', { class: 'primary', onclick: () => { b.status = 'reading'; b.pausedAt = null; save(); tab = 'reading'; render(); } }, '▶ Retomar'),
      el('span', { class: 'spacer' }),
      el('button', { class: 'ghostbtn', onclick: () => { b.status = 'want'; b.pausedAt = null; b.order = -1; normalizeQueue(); save(); tab = 'want'; render(); } }, 'Devolver à fila')));
  } else if (b.status === 'reading') {
    if (b.totalPages) c.append(el('div', { class: 'pbar' }, Object.assign(el('i'), { style: `width:${pct(b)}%` })));
    c.append(el('div', { class: 'pline' },
      el('span', {}, 'Página ', el('b', {}, String(b.currentPage)), b.totalPages ? ` de ${b.totalPages}` : ''),
      el('span', {}, (b.totalPages ? `${pct(b)}%` : '') + (b.startedAt ? ` · desde ${fmtDate(b.startedAt)}` : ''))));
    const ri = remainingInfo(b); if (ri) c.append(ri);
    const pi = paceInfo(b); if (pi) c.append(pi);
    const tm = timerGet(), running = tm && tm.id === b.id;
    c.append(running
      ? el('div', { class: 'timer on' }, el('span', { class: 'clock' }, '⏱ ' + fmtClock(Date.now() - tm.t)), el('button', { type: 'button', onclick: () => timerStop(b) }, 'Parar e salvar tempo'))
      : el('div', { class: 'timer' }, el('button', { type: 'button', disabled: !!tm, title: tm ? 'Há outro cronômetro em andamento' : '', onclick: () => timerStart(b) }, '⏱ Ler agora (cronômetro)')));
    const inp = el('input', { type: 'number', min: 0, value: b.currentPage, inputMode: 'numeric', ariaLabel: 'Página atual' });
    c.append(el('div', { class: 'controls' }, inp,
      el('span', { class: 'spacer' }),
      el('button', { class: 'primary', onclick: () => setProgress(b, Number(inp.value)) }, 'Salvar'),
      el('button', { class: 'finish', onclick: () => { finish(b); save(); render(); } }, 'Terminei ✓')));
    c.append(el('button', { type: 'button', class: 'pausebtn', onclick: () => {
      const t = timerGet(); if (t && t.id === b.id) timerStop(b);
      b.status = 'paused'; b.pausedAt = today(); save(); render();
    } }, '⏸ Pausar leitura'));
  } else {
    c.append(el('div', { class: 'stars', ariaLabel: `Nota ${b.rating || 0} de 5` }, stars(b.rating)));
    c.append(el('div', { class: 'meta', style: 'margin-top:4px' }, `${b.totalPages ? b.totalPages + ' páginas · ' : ''}terminado em ${fmtDate(b.finishedAt)}`));
  }
  if (b.notes) c.append(el('div', { class: 'notes' }, b.notes));
  return c;
}

function renderStats() {
  const year = String(new Date().getFullYear());
  const done = state.books.filter(b => b.status === 'done');
  const doneYear = done.filter(b => (b.finishedAt || '').startsWith(year));
  const totalPages = state.log.reduce((s, l) => s + l.pages, 0);
  const rated = done.filter(b => b.rating > 0);
  const avg = rated.length ? (rated.reduce((s, b) => s + b.rating, 0) / rated.length).toFixed(1) : '–';

  const days = [];
  for (let i = 6; i >= 0; i--) {
    const d = new Date(); d.setDate(d.getDate() - i);
    const key = iso(d);
    days.push({ label: d.toLocaleDateString('pt-BR', { weekday: 'short' }).replace('.', '').slice(0, 3), today: i === 0, pages: state.log.filter(l => l.date === key).reduce((s, l) => s + l.pages, 0) });
  }
  const max = Math.max(1, ...days.map(d => d.pages));

  const goalInp = el('input', { type: 'number', min: 1, value: state.goal, ariaLabel: 'Meta anual de livros' });
  goalInp.addEventListener('change', () => { state.goal = Math.max(1, Number(goalInp.value) || 1); save(); render(); });
  const frac = Math.min(1, doneYear.length / state.goal), C = 2 * Math.PI * 45;
  const ring = el('div', { class: 'ring' });
  ring.innerHTML = `<svg viewBox="0 0 100 100" aria-hidden="true"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="var(--primary-2)"/><stop offset="1" stop-color="var(--primary)"/></linearGradient></defs><circle class="bg" cx="50" cy="50" r="45"/><circle class="fg" cx="50" cy="50" r="45" stroke-dasharray="${C.toFixed(1)}" stroke-dashoffset="${(C * (1 - frac)).toFixed(1)}"/></svg>`;
  ring.append(el('div', { class: 'label' }, el('b', {}, String(doneYear.length)), el('small', {}, `de ${state.goal}`)));

  return [
    el('div', { class: 'card' }, el('div', { class: 'goal' }, ring,
      el('div', {}, el('h2', { style: 'margin:0' }, `Meta de ${year}`), el('p', { class: 'meta', style: 'margin:4px 0 0' }, frac >= 1 ? 'Meta batida! 🎉' : `${state.goal - doneYear.length} livro(s) para chegar lá`),
        el('div', { class: 'edit' }, 'Meta:', goalInp, 'livros')))),
    el('div', { class: 'grid' },
      stat('📚', done.length, 'livros lidos', 0), stat('📄', totalPages, 'páginas registradas', 1),
      stat('🔥', streakCount(), 'dias seguidos', 2), stat('⭐', avg, 'nota média', 3)),
    el('div', { class: 'card' }, el('h2', {}, 'Últimos 7 dias'),
      el('div', { class: 'chart' }, days.map(x => el('div', { class: x.today ? 'today' : '' },
        el('span', { class: 'val' }, x.pages ? String(x.pages) : ''),
        el('div', { class: 'col' }, Object.assign(el('i', { class: x.pages ? '' : 'zero' }), { style: `height:${x.pages ? Math.max(8, (x.pages / max) * 100) : 5}%` })),
        x.label)))),
    goalsCard(),
    medalsCard(),
    monthsCard(done),
    genreCard(done),
    daysCard(),
    reminderCard(),
    HOSTED ? null : searchCard(),
    el('div', { class: 'card' }, el('h2', {}, '💾 Backup'),
      el('p', { class: 'meta' }, HOSTED ? 'Seus dados ficam salvos na sua conta. Exportar é opcional.' : 'Seus dados ficam só neste aparelho. Exporte de vez em quando.'),
      el('div', { class: 'btn-row' },
        canDownload ? el('button', { onclick: exportData }, 'Exportar JSON') : null,
        el('button', { onclick: () => $('#file').click() }, 'Importar JSON'),
        el('input', { id: 'file', type: 'file', accept: 'application/json', hidden: true, onchange: importData })))
  ];
}
// ---- metas diária e semanal ----
const fmtMin = m => { const h = Math.floor(m / 60), r = m % 60; return h ? `${h}h${r ? pad(r) : ''}` : `${m}min`; };
const fmtGoal = n => state.goals.unit === 'min' ? fmtMin(n) : `${n} ${n === 1 ? 'pág' : 'págs'}`;
function goalSum(from, to) {
  const k = state.goals.unit === 'min' ? 'min' : 'pages';
  return state.log.filter(l => l.date >= from && l.date <= to).reduce((s, l) => s + (l[k] || 0), 0);
}
function weekRange() {
  const d = new Date(); d.setDate(d.getDate() - (d.getDay() + 6) % 7);
  const e = new Date(d); e.setDate(e.getDate() + 6);
  return [iso(d), iso(e)];
}
function goalBar(label, cur, target) {
  const pc = Math.min(100, Math.round(cur / target * 100)), ok = cur >= target;
  return el('div', { class: 'goalrow' },
    el('div', { class: 'pline' }, el('span', {}, label), el('span', {}, el('b', {}, fmtGoal(cur)), ` / ${fmtGoal(target)}` + (ok ? ' ✓' : ''))),
    el('div', { class: 'pbar' + (ok ? ' ok' : '') }, Object.assign(el('i'), { style: `width:${pc}%` })));
}
function goalsBanner() {
  const g = state.goals;
  if (!g.on) return el('button', { type: 'button', class: 'dice', onclick: () => { tab = 'stats'; render(); } }, '🎯 Definir metas diária e semanal');
  const [w0, w1] = weekRange(), t = today();
  const c = el('div', { class: 'card goalcard' }, goalBar('Meta de hoje', goalSum(t, t), g.daily), goalBar('Meta da semana', goalSum(w0, w1), g.weekly));
  if (g.unit === 'min') {
    const inp = el('input', { type: 'number', min: 1, max: 600, inputMode: 'numeric', placeholder: 'min', ariaLabel: 'Minutos lidos' });
    const cur = state.books.find(b => b.status === 'reading');
    c.append(el('div', { class: 'controls', style: 'margin-top:10px' }, inp,
      el('button', { class: 'primary', onclick: () => {
        const m = Math.round(Number(inp.value));
        if (!(m >= 1 && m <= 600)) return;
        state.log.push({ id: uid(), bookId: cur ? cur.id : null, date: today(), pages: 0, min: m }); save(); render();
      } }, '+ Registrar minutos'),
      el('span', { class: 'spacer' }),
      el('button', { class: 'ghostbtn', onclick: () => { tab = 'stats'; render(); } }, 'Editar metas')));
  } else c.append(el('div', { class: 'controls', style: 'margin-top:8px' }, el('span', { class: 'meta' }, 'Conta as páginas que você registra nos livros.'), el('span', { class: 'spacer' }),
    el('button', { class: 'ghostbtn', onclick: () => { tab = 'stats'; render(); } }, 'Editar metas')));
  return c;
}
function goalsCard() {
  const g = state.goals;
  const on = el('input', { type: 'checkbox', checked: g.on, id: 'goal-on', class: 'switch', role: 'switch' });
  const unit = el('select', { ariaLabel: 'Unidade das metas' }, el('option', { value: 'min' }, 'Minutos'), el('option', { value: 'pag' }, 'Páginas'));
  unit.value = g.unit === 'pag' ? 'pag' : 'min';
  const day = el('input', { type: 'number', min: 1, value: g.daily, inputMode: 'numeric', ariaLabel: 'Meta diária' });
  const week = el('input', { type: 'number', min: 1, value: g.weekly, inputMode: 'numeric', ariaLabel: 'Meta semanal' });
  const upd = () => {
    g.on = on.checked; g.unit = unit.value;
    g.daily = Math.max(1, Math.round(Number(day.value)) || 1); g.weekly = Math.max(1, Math.round(Number(week.value)) || 1);
    save(); hint.textContent = hintText();
  };
  const hintText = () => g.unit === 'min' ? `Diária: ${fmtMin(g.daily)} · semanal: ${fmtMin(g.weekly)}. Use o cronômetro ou registre minutos na aba Lendo.` : `Diária: ${g.daily} págs · semanal: ${g.weekly} págs.`;
  const hint = el('p', { class: 'meta', style: 'margin:10px 0 0' }, hintText());
  [on, unit, day, week].forEach(n => n.addEventListener('change', () => { const was = g.unit; upd(); if (g.unit !== was) { if (g.unit === 'pag') { day.value = g.daily = 20; week.value = g.weekly = 140; } else { day.value = g.daily = 30; week.value = g.weekly = 210; } save(); hint.textContent = hintText(); } }));
  return el('div', { class: 'card' }, el('h2', {}, '🎯 Metas de leitura'),
    el('div', { class: 'toggle' }, el('label', { htmlFor: 'goal-on' }, 'Ativar metas'), on),
    el('div', { class: 'two', style: 'margin-top:10px' }, el('label', {}, 'Meta diária', day), el('label', {}, 'Meta semanal', week)),
    el('label', { style: 'display:block;margin-top:10px' }, 'Medir em', unit), hint);
}

// ---- medalhas ----
function bestStreak() {
  const ds = [...new Set(state.log.map(l => l.date))].sort();
  let best = 0, run = 0, prev = null;
  for (const d of ds) {
    run = prev && daysBetween(prev, d) === 2 ? run + 1 : 1; // daysBetween conta os dois extremos
    best = Math.max(best, run); prev = d;
  }
  return best;
}
function medalList() {
  const done = state.books.filter(b => b.status === 'done');
  const pages = state.log.reduce((s, l) => s + (l.pages || 0), 0);
  const hours = state.log.reduce((s, l) => s + (l.min || 0), 0) / 60;
  const segs = new Set(done.map(b => (b.genre || '').trim()).filter(Boolean)).size;
  const year = String(new Date().getFullYear());
  const doneYear = done.filter(b => (b.finishedAt || '').startsWith(year)).length;
  const fast = done.filter(b => b.totalPages >= 150 && b.startedAt && b.finishedAt && daysBetween(b.startedAt, b.finishedAt) <= 3).length;
  const big = done.filter(b => b.totalPages >= 500).length;
  const rated = done.filter(b => b.rating > 0).length;
  const st = bestStreak();
  const M = (id, icon, name, desc, cur, target) => ({ id, icon, name, desc, cur, target });
  return [
    M('s3', '🔥', 'Pegou o ritmo', '3 dias seguidos lendo', st, 3),
    M('s7', '🔥', 'Semana de leitura', '7 dias seguidos', st, 7),
    M('s30', '🌋', 'Hábito de ferro', '30 dias seguidos', st, 30),
    M('s100', '☄️', 'Lenda da constância', '100 dias seguidos', st, 100),
    M('b1', '📗', 'Primeiro livro', 'Termine 1 livro', done.length, 1),
    M('b5', '📚', 'Leitor de verdade', 'Termine 5 livros', done.length, 5),
    M('b10', '🏠', 'Estante cheia', 'Termine 10 livros', done.length, 10),
    M('b25', '🦉', 'Bibliófilo', 'Termine 25 livros', done.length, 25),
    M('b50', '🏛️', 'Devorador de livros', 'Termine 50 livros', done.length, 50),
    M('b100', '👑', 'Centenário', 'Termine 100 livros', done.length, 100),
    M('p1', '📄', 'Mil páginas', 'Leia 1.000 páginas', pages, 1000),
    M('p5', '📖', 'Cinco mil páginas', 'Leia 5.000 páginas', pages, 5000),
    M('p10', '🗻', 'Dez mil páginas', 'Leia 10.000 páginas', pages, 10000),
    M('p25', '🚀', 'Vinte e cinco mil', 'Leia 25.000 páginas', pages, 25000),
    M('h10', '⏱️', '10 horas cronometradas', 'Use o cronômetro por 10 h', Math.floor(hours), 10),
    M('h50', '⌛', '50 horas cronometradas', 'Use o cronômetro por 50 h', Math.floor(hours), 50),
    M('g3', '🧭', 'Explorador', 'Termine livros de 3 segmentos', segs, 3),
    M('g6', '🌍', 'Curioso', 'Termine livros de 6 segmentos', segs, 6),
    M('big', '🧱', 'Calhamaço vencido', 'Termine um livro de 500+ páginas', big, 1),
    M('fast', '⚡', 'Leitura relâmpago', '150+ páginas em até 3 dias', fast, 1),
    M('crit', '⭐', 'Crítico literário', 'Dê nota a 10 livros lidos', rated, 10),
    M('goal', '🎯', 'Meta do ano', 'Bata a meta anual de livros', doneYear, state.goal || 12)
  ];
}
function checkMedals() {
  if (!state.books || $('#ask').open) return;
  const all = medalList();
  if (!state.medals) { state.medals = {}; all.filter(m => m.cur >= m.target).forEach(m => { state.medals[m.id] = today(); }); save(); return; }
  const fresh = all.filter(m => m.cur >= m.target && !state.medals[m.id]);
  if (!fresh.length) return;
  fresh.forEach(m => { state.medals[m.id] = today(); });
  save();
  ask(`🏅 ${fresh.length > 1 ? 'Novas medalhas' : 'Nova medalha'}: ${fresh.map(m => m.icon + ' ' + m.name).join(' · ')}`, { confirm: false });
}
function medalsCard() {
  const all = medalList(), got = all.filter(m => m.cur >= m.target);
  const next = all.filter(m => m.cur < m.target).sort((a, b) => b.cur / b.target - a.cur / a.target)[0];
  const tiles = all.map(m => {
    const on = m.cur >= m.target;
    const t = el('div', { class: 'medal' + (on ? ' on' : ''), title: m.desc + (on && state.medals && state.medals[m.id] ? ' · conquistada em ' + fmtDate(state.medals[m.id]) : '') },
      el('div', { class: 'mi' }, m.icon), el('b', {}, m.name),
      el('small', {}, on ? '✓ conquistada' : `${Math.min(m.cur, m.target)}/${m.target}`));
    return t;
  });
  return el('div', { class: 'card' }, el('h2', {}, 'Medalhas'),
    el('p', { class: 'meta', style: 'margin:0 0 12px' }, `${got.length} de ${all.length} conquistadas` + (next ? ` · próxima: ${next.icon} ${next.name} (${Math.min(next.cur, next.target)}/${next.target})` : ' · todas conquistadas! 🎉')),
    el('div', { class: 'medals' }, tiles));
}

// ---- métricas extras ----
const MONTHS = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez'];
const parseD = t => { const [y, m, d] = t.split('-').map(Number); return new Date(y, m - 1, d); };
const daysBetween = (a, b) => Math.round((parseD(b) - parseD(a)) / 864e5) + 1;
const plural = (n, one, many) => `${n} ${n === 1 ? one : many}`;

function monthsCard(done) {
  const now = new Date(), cols = [];
  for (let i = 11; i >= 0; i--) {
    const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
    const key = `${d.getFullYear()}-${pad(d.getMonth() + 1)}`;
    cols.push({ key, label: MONTHS[d.getMonth()], jan: d.getMonth() === 0, y: d.getFullYear(), n: done.filter(b => (b.finishedAt || '').startsWith(key)).length, cur: i === 0 });
  }
  const max = Math.max(1, ...cols.map(c => c.n)), total = cols.reduce((s, c) => s + c.n, 0);
  return el('div', { class: 'card' }, el('h2', {}, 'Livros lidos por mês'),
    el('p', { class: 'meta', style: 'margin:0' }, `${plural(total, 'livro', 'livros')} nos últimos 12 meses · média de ${(total / 12).toFixed(1).replace('.', ',')} por mês`),
    el('div', { class: 'chart months' }, cols.map(c => el('div', { class: c.cur ? 'today' : '' },
      el('span', { class: 'val' }, c.n ? String(c.n) : ''),
      el('div', { class: 'col' }, Object.assign(el('i', { class: c.n ? '' : 'zero' }), { style: `height:${c.n ? Math.max(10, (c.n / max) * 100) : 5}%` })),
      c.label, c.jan ? el('small', {}, String(c.y).slice(2)) : null))));
}

const SEG_COLORS = ['#34b08c', '#f0a04b', '#6c7fd6', '#d06aa6', '#56b0d8', '#c2a552', '#e58a4b', '#8a8f98'];
function genreCard(done) {
  if (!done.length) return el('div', { class: 'card' }, el('h2', {}, 'Lidos por segmento'), el('p', { class: 'meta' }, 'Quando você terminar livros com segmento preenchido, a distribuição aparece aqui.'));
  const map = new Map();
  done.forEach(b => { const g = (b.genre || '').trim() || 'Sem segmento'; map.set(g, (map.get(g) || 0) + 1); });
  let rows = [...map].sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0], 'pt'));
  if (rows.length > 8) { const rest = rows.slice(7).reduce((s, r) => s + r[1], 0); rows = [...rows.slice(0, 7), ['Outros segmentos', rest]]; }
  const total = done.length;
  let acc = 0;
  const stops = rows.map(([, n], i) => { const a0 = acc / total * 100; acc += n; return `${SEG_COLORS[i]} ${a0.toFixed(2)}% ${(acc / total * 100).toFixed(2)}%`; }).join(',');
  const donut = el('div', { class: 'donut', role: 'img', ariaLabel: 'Distribuição de livros lidos por segmento' }, el('div', { class: 'hole' }, el('b', {}, String(total)), el('small', {}, total === 1 ? 'livro' : 'livros')));
  donut.style.background = `conic-gradient(${stops})`;
  const legend = el('div', { class: 'legend' }, rows.map(([g, n], i) => {
    const dot = el('i'); dot.style.background = SEG_COLORS[i];
    return el('div', { class: 'lg' }, dot, el('span', { class: 'gname' }, g), el('b', {}, `${n}`), el('span', { class: 'pc' }, `${Math.round(n / total * 100)}%`));
  }));
  const hint = map.has('Sem segmento') ? el('p', { class: 'meta', style: 'margin:10px 0 0' }, 'Dica: edite um livro e preencha o campo “Segmento” para ele entrar na conta certa.') : null;
  return el('div', { class: 'card' }, el('h2', {}, 'Lidos por segmento'), el('div', { class: 'segrow' }, donut, legend), hint);
}

function daysCard() {
  const rows = state.books.filter(b => b.startedAt && (b.status === 'done' || b.status === 'reading'))
    .map(b => {
      const end = b.status === 'done' ? (b.finishedAt || today()) : today();
      const span = Math.max(1, daysBetween(b.startedAt, end));
      const active = new Set(state.log.filter(l => l.bookId === b.id).map(l => l.date)).size;
      return { b, span, active, done: b.status === 'done', end };
    }).sort((a, b) => (b.end).localeCompare(a.end));
  if (!rows.length) return el('div', { class: 'card' }, el('h2', {}, 'Dias de leitura por livro'), el('p', { class: 'meta' }, 'Aparece aqui quando você começar a ler um livro.'));
  const fin = rows.filter(r => r.done);
  const avg = fin.length ? Math.round(fin.reduce((s, r) => s + r.span, 0) / fin.length) : 0;
  const max = Math.max(...rows.map(r => r.span));
  const shown = rows.slice(0, 12);
  return el('div', { class: 'card' }, el('h2', {}, 'Dias de leitura por livro'),
    avg ? el('p', { class: 'meta', style: 'margin:0 0 10px' }, `Você leva em média ${plural(avg, 'dia', 'dias')} para terminar um livro.`) : null,
    ...shown.map(r => {
      const fill = Object.assign(el('i'), { style: `width:${Math.max(4, r.span / max * 100)}%` });
      return el('div', { class: 'drow' },
        el('div', { class: 'dtop' }, el('span', { class: 'dtitle' }, r.b.title), el('b', {}, plural(r.span, 'dia', 'dias') + (r.done ? '' : ' · lendo'))),
        el('div', { class: 'dbar' }, fill),
        el('span', { class: 'meta' }, `${fmtDate(r.b.startedAt)} → ${r.done ? fmtDate(r.b.finishedAt) : 'hoje'}` + (r.active ? ` · ${plural(r.active, 'dia', 'dias')} com registro` : '')));
    }),
    rows.length > shown.length ? el('p', { class: 'meta', style: 'margin:8px 0 0' }, `Mostrando os ${shown.length} mais recentes de ${rows.length}.`) : null);
}

const APP_VERSION = 'v26';
function searchCard() {
  const inp = el('input', { type: 'text', value: gbKey(), placeholder: 'Cole aqui (opcional)', autocomplete: 'off', spellcheck: false, ariaLabel: 'Chave da API do Google Livros' });
  inp.addEventListener('change', () => { try { const v = inp.value.trim(); if (v) localStorage.setItem('leituras.gbkey', v); else localStorage.removeItem('leituras.gbkey'); } catch (e) { /* ok */ } });
  return el('div', { class: 'card' }, el('h2', {}, '🔎 Busca de livros'),
    el('p', { class: 'meta' }, 'A busca usa o Google Livros (e a BrasilAPI como reserva quando você busca por ISBN). O Google limita consultas sem chave; com uma chave gratuita sua a busca fica estável. A chave fica só neste aparelho e não entra no backup.'),
    inp, el('p', { class: 'meta', style: 'margin:10px 0 0;font-size:.72rem' }, 'Versão do app: ' + APP_VERSION));
}
const stat = (emo, n, label, i = 0) => {
  const d = el('div', { class: 'stat' }, el('div', { class: 'emo' }, emo), el('b', {}, String(n)), el('span', {}, label));
  d.style.setProperty('--i', i); return d;
};

function exportData() {
  saveFile(`leituras-${today()}.json`, JSON.stringify(state, null, 2), 'application/json');
}
function importData(e) {
  const f = e.target.files[0]; if (!f) return;
  f.text().then(async t => {
    const s = JSON.parse(t);
    if (!Array.isArray(s.books)) throw new Error();
    if (!(await ask('Substituir todos os dados atuais pelos do arquivo?'))) return;
    state = norm(s); normalizeQueue();
    save(); render();
  }).catch(() => ask('Arquivo inválido.', { confirm: false }));
  e.target.value = '';
}

// ---- diálogo ----
const dlg = $('#dlg'), form = $('#form');
function openDialog(id) {
  editingId = id || null;
  const b = id ? state.books.find(x => x.id === id) : { title: '', author: '', totalPages: '', status: tab === 'stats' ? 'want' : tab, rating: '', notes: '' };
  pickedCover = id ? (b.coverId || null) : null;
  pickedCoverUrl = id ? (b.coverUrl || null) : null;
  $('#results').replaceChildren();
  $('#dlg-title').textContent = id ? 'Editar livro' : 'Novo livro';
  $('#btn-delete').style.display = id ? '' : 'none';
  for (const k of ['title', 'author', 'totalPages', 'status', 'rating', 'notes', 'genre']) form.elements[k].value = b[k] ?? '';
  paintStars(Number(b.rating) || 0);
  paintCover();
  dlg.showModal();
}
function coverPreviewSrc() {
  return pickedCoverUrl ? safeImg(pickedCoverUrl) : pickedCover ? coverUrl(pickedCover, 'S') : null;
}
function paintCover() {
  const src = coverPreviewSrc();
  $('#cover-prev').replaceChildren(src ? el('img', { src, alt: 'Capa atual', class: 'cover sm' }) : el('span', { class: 'meta' }, 'Sem capa'));
  $('#btn-nocover').hidden = !src;
}
async function photoToCover(file) {
  let src, w, h, done = () => {};
  try { const bmp = await createImageBitmap(file); src = bmp; w = bmp.width; h = bmp.height; done = () => bmp.close && bmp.close(); }
  catch (e) {
    const url = URL.createObjectURL(file);
    try {
      src = await new Promise((res, rej) => { const i = new Image(); i.onload = () => res(i); i.onerror = () => rej(new Error('decode')); i.src = url; });
      w = src.naturalWidth; h = src.naturalHeight;
    } finally { URL.revokeObjectURL(url); }
  }
  if (!w || !h) throw new Error('size');
  const W = 160, H = 240, c = document.createElement('canvas');
  c.width = W; c.height = H;
  const ctx = c.getContext('2d');
  ctx.fillStyle = '#fff'; ctx.fillRect(0, 0, W, H);
  const r = Math.max(W / w, H / h);
  ctx.drawImage(src, (W - w * r) / 2, (H - h * r) / 2, w * r, h * r);
  done();
  let out = c.toDataURL('image/jpeg', 0.7);
  if (out.length > 50000) out = c.toDataURL('image/jpeg', 0.45);
  if (!out.startsWith('data:image/jpeg')) throw new Error('encode');
  return out;
}
function paintStars(n) {
  form.elements.rating.value = n || '';
  const box = $('#starpick');
  box.replaceChildren(...[1, 2, 3, 4, 5].map(i => el('button', {
    type: 'button', class: i <= n ? 'on' : '', ariaLabel: `${i} estrela${i > 1 ? 's' : ''}`,
    onclick: () => paintStars(i === n ? 0 : i)
  }, '★')));
}
form.addEventListener('submit', () => {
  const f = Object.fromEntries(new FormData(form));
  const data = {
    title: f.title.trim(), author: f.author.trim(), totalPages: Math.max(0, Number(f.totalPages) || 0),
    status: f.status, rating: Math.min(5, Math.max(0, Number(f.rating) || 0)), notes: f.notes.trim(), genre: (f.genre || '').trim().slice(0, 40)
  };
  if (!data.title) return;
  let b = editingId && state.books.find(x => x.id === editingId);
  if (!b) { b = { id: uid(), currentPage: 0, addedAt: today() }; state.books.push(b); }
  const wasWant = b.status === 'want';
  Object.assign(b, data, { coverId: pickedCover, coverUrl: pickedCoverUrl });
  if (b.status === 'want' && !wasWant) b.order = 1e9;
  if (b.status === 'reading' && !b.startedAt) b.startedAt = today();
  if (b.status === 'done') finish(b);
  else { b.finishedAt = null; if (b.totalPages && b.currentPage > b.totalPages) b.currentPage = b.totalPages; }
  if (b.status !== 'paused') b.pausedAt = null; else if (!b.pausedAt) b.pausedAt = today();
  normalizeQueue(); save(); tab = b.status === 'paused' ? 'reading' : b.status; render();
});
$('#btn-photo').onclick = () => $('#photo').click();
$('#photo').onchange = async e => {
  const f = e.target.files[0]; e.target.value = '';
  if (!f) return;
  try { pickedCoverUrl = await photoToCover(f); pickedCover = null; paintCover(); }
  catch (err) { ask(`Não consegui usar essa imagem (${f.type || 'formato desconhecido'}, ${Math.round(f.size / 1024)} KB; motivo: ${err && err.message || 'erro'}). Tente uma foto JPEG ou PNG, ou salve a imagem na galeria e escolha-a de lá.`, { confirm: false }); }
};
$('#btn-nocover').onclick = () => { pickedCover = null; pickedCoverUrl = null; paintCover(); };
$('#btn-search').onclick = searchBooks;
$('#btn-author').onclick = searchAuthor;
$('#btn-isbn').onclick = searchIsbn;
[['#f-title', searchBooks], ['#f-author', searchAuthor], ['#isbn', searchIsbn]].forEach(([sel, fn]) => $(sel).addEventListener('keydown', e => { if (e.key === 'Enter' && !HOSTED) { e.preventDefault(); fn(); } }));
$('#btn-scan').onclick = startScan;
$('#btn-stopscan').onclick = stopScan;
dlg.addEventListener('close', stopScan);
$('#btn-cancel').onclick = () => dlg.close();
$('#btn-delete').onclick = async () => {
  if (!(await ask('Excluir este livro e seu histórico?'))) return;
  state.books = state.books.filter(x => x.id !== editingId);
  state.log = state.log.filter(l => l.bookId !== editingId);
  normalizeQueue(); save(); dlg.close(); render();
};
$('#btn-add').onclick = () => openDialog();
$('#tabs').addEventListener('click', e => {
  const btn = e.target.closest('button[data-tab]');
  if (btn) { tab = btn.dataset.tab; window.scrollTo({ top: 0 }); render(); }
});

buildNav();
$('#genres').replaceChildren(...GENRES.map(g => el('option', { value: g })));
if (HOSTED) document.querySelectorAll('[data-net]').forEach(n => { n.hidden = true; });
normalizeQueue();
render();
if (/[?&]novo\b/.test(location.search)) openDialog();
if (HOSTED) {
  initRemote();
  if (window.claude && claude.use) claude.use('downloads').then(d => { canDownload = !!d; if (tab === 'stats') render(); }, () => {});
}
if (!HOSTED && 'serviceWorker' in navigator && location.protocol.startsWith('http')) navigator.serviceWorker.register('sw.js');
