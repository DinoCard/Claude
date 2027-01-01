'use strict';
const KEY = 'leituras.v1';
const DEF_REMINDER = { enabled: false, time: '20:00', lastNotified: null };
const $ = (s, r = document) => r.querySelector(s);
const iso = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const today = () => iso(new Date());
const uid = () => Math.random().toString(36).slice(2, 10) + Date.now().toString(36);

const HOSTED = !!window.LEITURAS_HOSTED; // versão publicada como página: sem rede externa, câmera, downloads diretos ou service worker
let state = load();
let tab = 'reading';
let editingId = null;

const norm = s => ({ books: s.books, log: s.log || [], goal: s.goal || 12, reminder: { ...DEF_REMINDER, ...(s.reminder || {}) } });
function load() {
  try {
    const s = JSON.parse(localStorage.getItem(KEY));
    if (s && Array.isArray(s.books)) return norm(s);
  } catch (e) { /* ignora */ }
  return { books: [], log: [], goal: 12, reminder: { ...DEF_REMINDER } };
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
let pickedCover = null;

const note = t => $('#results').replaceChildren(el('p', { class: 'meta' }, t));
function searchBooks() {
  const q = [form.elements.title.value, form.elements.author.value].join(' ').trim();
  if (!q) return note('Digite um título primeiro.');
  runSearch('q=' + encodeURIComponent(q));
}
function searchIsbn() {
  const isbn = $('#isbn').value.replace(/[^0-9Xx]/g, '');
  if (isbn.length !== 10 && isbn.length !== 13) return note('ISBN inválido: use 10 ou 13 dígitos.');
  runSearch('isbn=' + isbn, true);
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

async function runSearch(qs, autoPick = false) {
  const box = $('#results');
  box.replaceChildren(el('p', { class: 'meta' }, 'Buscando…'));
  try {
    const r = await fetch('https://openlibrary.org/search.json?limit=6&fields=title,author_name,cover_i,number_of_pages_median&' + qs);
    if (!r.ok) throw new Error(r.status);
    const docs = (await r.json()).docs || [];
    if (!docs.length) { box.replaceChildren(el('p', { class: 'meta' }, 'Nada encontrado.')); return; }
    const btns = docs.map(d => el('button', {
      type: 'button', class: 'result', onclick: () => {
        form.elements.title.value = d.title || form.elements.title.value;
        form.elements.author.value = (d.author_name || [])[0] || form.elements.author.value;
        if (d.number_of_pages_median) form.elements.totalPages.value = d.number_of_pages_median;
        pickedCover = d.cover_i || null;
        box.replaceChildren(el('p', { class: 'meta' }, pickedCover ? '✓ Dados e capa selecionados.' : '✓ Dados selecionados (sem capa disponível).'));
      }
    }, d.cover_i ? el('img', { src: coverUrl(d.cover_i, 'S'), alt: '', loading: 'lazy' }) : el('span', { class: 'nocover' }, '📕'),
      el('span', {}, el('b', {}, d.title), el('br'), (d.author_name || []).slice(0, 2).join(', ') + (d.number_of_pages_median ? ` · ${d.number_of_pages_median} págs` : ''))));
    box.replaceChildren(...btns);
    if (autoPick && btns.length === 1) btns[0].click();
  } catch (e) {
    box.replaceChildren(el('p', { class: 'meta' }, 'Não foi possível buscar agora (sem conexão?). Você pode preencher manualmente.'));
  }
}

let focusId = null;
function handle(b, c, pos, n) {
  const h = el('div', { class: 'handle', tabIndex: 0, role: 'button', title: 'Arraste para reordenar', ariaLabel: `Reordenar: ${b.title}. Use as setas ou arraste.` }, '⠿');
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
    if (v) { window.scrollBy(0, v); update(); }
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

function render() { renderView(); checkReminder(); }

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
    if ('serviceWorker' in navigator && navigator.serviceWorker.controller) navigator.serviceWorker.ready.then(reg => reg.showNotification('Minhas Leituras', opts));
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

function reminderCard() {
  const r = state.reminder;
  const on = el('input', { type: 'checkbox', checked: r.enabled, id: 'rem-on' });
  const time = el('input', { type: 'time', value: r.time, id: 'rem-time', ariaLabel: 'Horário do lembrete' });
  time.style.width = '120px';
  on.addEventListener('change', () => { r.enabled = on.checked; save(); render(); });
  time.addEventListener('change', () => { if (time.value) { r.time = time.value; r.lastNotified = null; save(); render(); } });
  const perm = !HOSTED && 'Notification' in window ? Notification.permission : 'unsupported';
  const kids = [el('h3', {}, 'Lembrete diário'),
    el('div', { class: 'progress-row' }, on, el('label', { htmlFor: 'rem-on' }, 'Lembrar-me de ler às'), time),
    el('p', { class: 'meta' }, 'Se você não tiver registrado leitura no dia, o app mostra um aviso a partir desse horário quando estiver aberto. ' + (canDownload ? 'Para um lembrete que toca mesmo com o app fechado, adicione ao calendário do celular.' : ''))];
  const row = el('div', { class: 'progress-row' }, canDownload ? el('button', { onclick: downloadIcs }, '📅 Adicionar ao calendário (.ics)') : null);
  if (!HOSTED && perm === 'default') row.append(el('button', { onclick: () => Notification.requestPermission().then(render) }, '🔔 Ativar notificações'));
  kids.push(row);
  if (perm === 'granted') kids.push(el('p', { class: 'meta' }, '🔔 Notificações ativadas (só com o app aberto ou em segundo plano).'));
  if (perm === 'denied') kids.push(el('p', { class: 'meta' }, 'Notificações bloqueadas no navegador; o aviso aparece só dentro do app.'));
  return el('div', { class: 'card' }, ...kids);
}

function renderView() {
  document.querySelectorAll('#tabs button').forEach(t => t.classList.toggle('active', t.dataset.tab === tab));
  const v = $('#view');
  v.replaceChildren();
  if (tab === 'stats') return v.append(...renderStats());
  const list = tab === 'want' ? queue() : state.books.filter(b => b.status === tab)
    .sort((a, b) => (b.finishedAt || b.startedAt || b.addedAt || '').localeCompare(a.finishedAt || a.startedAt || a.addedAt || ''));
  if (!list.length) {
    const msg = { reading: 'Nenhum livro em andamento.', want: 'Sua fila de leitura está vazia.', done: 'Você ainda não terminou nenhum livro.' }[tab];
    return v.append(el('p', { class: 'empty' }, msg + ' Toque em “+ Novo livro”.'));
  }
  v.append(...list.map(card));
  if (focusId) { const f = $(`[data-id="${focusId}"]`); if (f) f.focus(); focusId = null; }
}

function card(b) {
  const c = el('div', { class: 'card' });
  const title = el('div', {}, el('h3', {}, b.title), b.author ? el('div', { class: 'author' }, b.author) : null);
  const head = el('div', { class: 'head' }, title, el('button', { onclick: () => openDialog(b.id) }, 'Editar'));
  if (b.coverId && !HOSTED) head.prepend(el('img', { class: 'cover', src: coverUrl(b.coverId), alt: 'Capa de ' + b.title, loading: 'lazy' }));
  c.append(head);

  if (b.status === 'reading') {
    c.append(el('div', { class: 'bar' }, Object.assign(el('i'), { style: `width:${pct(b)}%` })));
    c.append(el('div', { class: 'meta' }, `${b.currentPage}${b.totalPages ? ' / ' + b.totalPages : ''} páginas` + (b.totalPages ? ` · ${pct(b)}%` : '') + (b.startedAt ? ` · iniciado em ${fmtDate(b.startedAt)}` : '')));
    const inp = el('input', { type: 'number', min: 0, value: b.currentPage, inputMode: 'numeric', ariaLabel: 'Página atual' });
    c.append(el('div', { class: 'progress-row' },
      el('span', {}, 'Página atual:'), inp,
      el('button', { class: 'primary', onclick: () => setProgress(b, Number(inp.value)) }, 'Salvar'),
      el('button', { onclick: () => { finish(b); save(); render(); } }, 'Terminei ✓')));
  } else if (b.status === 'want') {
    const q = queue(), pos = q.indexOf(b);
    c.classList.add('queued');
    head.prepend(el('div', { class: 'pos' + (pos === 0 ? ' next' : '') }, String(pos + 1)));
    c.append(el('div', { class: 'meta' }, (pos === 0 ? 'Próxima leitura' : `${pos + 1}º na fila`) + (b.totalPages ? ` · ${b.totalPages} páginas` : '')));
    head.prepend(handle(b, c, pos, q.length));
    c.append(el('div', { class: 'progress-row' },
      el('button', { class: 'primary', onclick: () => { b.status = 'reading'; b.startedAt = today(); normalizeQueue(); save(); tab = 'reading'; render(); } }, 'Começar a ler')));
  } else {
    c.append(el('div', { class: 'stars' }, stars(b.rating)));
    c.append(el('div', { class: 'meta' }, `${b.totalPages ? b.totalPages + ' páginas · ' : ''}terminado em ${fmtDate(b.finishedAt)}`));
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

  // últimos 7 dias
  const days = [];
  for (let i = 6; i >= 0; i--) {
    const d = new Date(); d.setDate(d.getDate() - i);
    const key = iso(d);
    days.push({ iso: key, label: d.toLocaleDateString('pt-BR', { weekday: 'short' }).slice(0, 3), pages: state.log.filter(l => l.date === key).reduce((s, l) => s + l.pages, 0) });
  }
  const max = Math.max(1, ...days.map(d => d.pages));

  // sequência de dias
  const set = new Set(state.log.map(l => l.date));
  let streak = 0; const d = new Date();
  if (!set.has(iso(d))) d.setDate(d.getDate() - 1);
  while (set.has(iso(d))) { streak++; d.setDate(d.getDate() - 1); }

  const goalInp = el('input', { type: 'number', min: 1, value: state.goal, ariaLabel: 'Meta anual' });
  goalInp.style.width = '80px';
  goalInp.addEventListener('change', () => { state.goal = Math.max(1, Number(goalInp.value) || 1); save(); render(); });
  const goalPct = Math.min(100, Math.round((doneYear.length / state.goal) * 100));

  return [
    el('div', { class: 'card' },
      el('h3', {}, `Meta ${year}`),
      el('div', { class: 'bar' }, Object.assign(el('i'), { style: `width:${goalPct}%` })),
      el('div', { class: 'progress-row' }, el('span', {}, `${doneYear.length} de`), goalInp, el('span', {}, 'livros'))),
    el('div', { class: 'grid' },
      stat(done.length, 'livros lidos'), stat(totalPages, 'páginas registradas'),
      stat(streak, 'dias seguidos'), stat(avg, 'nota média')),
    el('div', { class: 'card' }, el('h3', {}, 'Páginas nos últimos 7 dias'),
      el('div', { class: 'chart' }, days.map(x => el('div', {}, x.pages ? String(x.pages) : '', Object.assign(el('i'), { style: `height:${(x.pages / max) * 70}%` }), x.label)))),
    reminderCard(),
    el('div', { class: 'card' }, el('h3', {}, 'Backup'),
      el('p', { class: 'meta' }, 'Seus dados ficam só neste navegador. Exporte de vez em quando.'),
      el('div', { class: 'progress-row' },
        canDownload ? el('button', { onclick: exportData }, 'Exportar JSON') : null,
        el('button', { onclick: () => $('#file').click() }, 'Importar JSON'),
        el('input', { id: 'file', type: 'file', accept: 'application/json', hidden: true, onchange: importData })))
  ];
}
const stat = (n, label) => el('div', { class: 'stat' }, el('b', {}, String(n)), label);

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
  $('#results').replaceChildren();
  $('#dlg-title').textContent = id ? 'Editar livro' : 'Novo livro';
  $('#btn-delete').style.display = id ? '' : 'none';
  for (const k of ['title', 'author', 'totalPages', 'status', 'rating', 'notes']) form.elements[k].value = b[k] ?? '';
  dlg.showModal();
}
form.addEventListener('submit', () => {
  const f = Object.fromEntries(new FormData(form));
  const data = {
    title: f.title.trim(), author: f.author.trim(), totalPages: Math.max(0, Number(f.totalPages) || 0),
    status: f.status, rating: Math.min(5, Math.max(0, Number(f.rating) || 0)), notes: f.notes.trim()
  };
  if (!data.title) return;
  let b = editingId && state.books.find(x => x.id === editingId);
  if (!b) { b = { id: uid(), currentPage: 0, addedAt: today() }; state.books.push(b); }
  const wasWant = b.status === 'want';
  Object.assign(b, data, { coverId: pickedCover });
  if (b.status === 'want' && !wasWant) b.order = 1e9;
  if (b.status === 'reading' && !b.startedAt) b.startedAt = today();
  if (b.status === 'done') finish(b);
  else { b.finishedAt = null; if (b.totalPages && b.currentPage > b.totalPages) b.currentPage = b.totalPages; }
  normalizeQueue(); save(); tab = b.status; render();
});
$('#btn-search').onclick = searchBooks;
$('#btn-isbn').onclick = searchIsbn;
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
$('#tabs').addEventListener('click', e => { const t = e.target.dataset.tab; if (t) { tab = t; render(); } });

if (HOSTED) document.querySelectorAll('[data-net]').forEach(n => { n.hidden = true; });
normalizeQueue();
render();
if (HOSTED) {
  initRemote();
  if (window.claude && claude.use) claude.use('downloads').then(d => { canDownload = !!d; if (tab === 'stats') render(); }, () => {});
}
if (!HOSTED && 'serviceWorker' in navigator && location.protocol.startsWith('http')) navigator.serviceWorker.register('sw.js');
