'use strict';
const KEY = 'leituras.v1';
const $ = (s, r = document) => r.querySelector(s);
const iso = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const today = () => iso(new Date());
const uid = () => Math.random().toString(36).slice(2, 10) + Date.now().toString(36);

let state = load();
let tab = 'reading';
let editingId = null;

function load() {
  try {
    const s = JSON.parse(localStorage.getItem(KEY));
    if (s && Array.isArray(s.books)) return { books: s.books, log: s.log || [], goal: s.goal || 12 };
  } catch (e) { /* ignora */ }
  return { books: [], log: [], goal: 12 };
}
const save = () => localStorage.setItem(KEY, JSON.stringify(state));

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
    drag = { y0: e.clientY, cards, centers: rects.map(r => r.top + r.height / 2), h: rects[pos].height + 12, target: pos };
    h.setPointerCapture(e.pointerId);
    c.classList.add('dragging');
    e.preventDefault();
  });
  h.addEventListener('pointermove', e => {
    if (!drag) return;
    const dy = e.clientY - drag.y0;
    c.style.transform = `translateY(${dy}px)`;
    const mid = drag.centers[pos] + dy;
    drag.target = drag.centers.filter((cy, j) => j !== pos && cy < mid).length;
    drag.cards.forEach((x, j) => {
      if (j === pos) return;
      const down = pos < drag.target && j > pos && j <= drag.target;
      const up = pos > drag.target && j < pos && j >= drag.target;
      x.style.transform = down ? `translateY(${-drag.h}px)` : up ? `translateY(${drag.h}px)` : '';
    });
  });
  const end = commit => {
    if (!drag) return;
    const { target, cards } = drag; drag = null;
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

function render() {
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
  if (b.coverId) head.prepend(el('img', { class: 'cover', src: coverUrl(b.coverId), alt: 'Capa de ' + b.title, loading: 'lazy' }));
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
    el('div', { class: 'card' }, el('h3', {}, 'Backup'),
      el('p', { class: 'meta' }, 'Seus dados ficam só neste navegador. Exporte de vez em quando.'),
      el('div', { class: 'progress-row' },
        el('button', { onclick: exportData }, 'Exportar JSON'),
        el('button', { onclick: () => $('#file').click() }, 'Importar JSON'),
        el('input', { id: 'file', type: 'file', accept: 'application/json', hidden: true, onchange: importData })))
  ];
}
const stat = (n, label) => el('div', { class: 'stat' }, el('b', {}, String(n)), label);

function exportData() {
  const a = el('a', { href: URL.createObjectURL(new Blob([JSON.stringify(state, null, 2)], { type: 'application/json' })), download: `leituras-${today()}.json` });
  a.click(); URL.revokeObjectURL(a.href);
}
function importData(e) {
  const f = e.target.files[0]; if (!f) return;
  f.text().then(t => {
    const s = JSON.parse(t);
    if (!Array.isArray(s.books)) throw new Error();
    if (!confirm('Substituir todos os dados atuais pelos do arquivo?')) return;
    state = { books: s.books, log: s.log || [], goal: s.goal || 12 };
    save(); render();
  }).catch(() => alert('Arquivo inválido.'));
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
$('#btn-delete').onclick = () => {
  if (!confirm('Excluir este livro e seu histórico?')) return;
  state.books = state.books.filter(x => x.id !== editingId);
  state.log = state.log.filter(l => l.bookId !== editingId);
  normalizeQueue(); save(); dlg.close(); render();
};
$('#btn-add').onclick = () => openDialog();
$('#tabs').addEventListener('click', e => { const t = e.target.dataset.tab; if (t) { tab = t; render(); } });

normalizeQueue();
render();
if ('serviceWorker' in navigator && location.protocol.startsWith('http')) navigator.serviceWorker.register('sw.js');
