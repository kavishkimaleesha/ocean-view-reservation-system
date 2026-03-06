// ui/app.js
const API = 'http://localhost:8080';

/* Room names shown in UI (IDs must match DB room_types IDs) */
const ROOM_RATES = {
  1: { name: 'Deluxe Room', rate: 12000 },
  2: { name: 'Ocean View Room', rate: 18000 },
  3: { name: 'Family Villa', rate: 25000 }
};

const qs = (s) => document.querySelector(s);
const qsa = (s) => document.querySelectorAll(s);

/* --------------------------
   NETWORK HELPERS
--------------------------- */
function toFormBody(formOrObj) {
  // Allow passing a <form> OR a plain object
  if (formOrObj instanceof HTMLFormElement) {
    return new URLSearchParams(new FormData(formOrObj));
  }
  const body = new URLSearchParams();
  Object.entries(formOrObj || {}).forEach(([k, v]) => body.append(k, v));
  return body;
}

async function postForm(url, form) {
  try {
    const res = await fetch(url, { method: 'POST', body: toFormBody(form) });
    return { status: res.status, text: await res.text() };
  } catch (err) {
    return { status: 0, text: JSON.stringify({ error: 'Cannot connect to backend. Start backend server first.' }) };
  }
}

async function getText(url) {
  try {
    const res = await fetch(url);
    return { status: res.status, text: await res.text() };
  } catch (err) {
    return { status: 0, text: JSON.stringify({ error: 'Cannot connect to backend. Start backend server first.' }) };
  }
}

/* ✅ Safe JSON POST with timeout (prevents stuck Processing) */
async function postJson(url, payload, timeoutMs = 8000) {
  const ctrl = new AbortController();
  const t = setTimeout(() => ctrl.abort(), timeoutMs);

  try {
    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
      signal: ctrl.signal
    });
    return { status: res.status, text: await res.text() };
  } catch (err) {
    const msg =
      err?.name === 'AbortError'
        ? 'Request timed out. Is backend running on http://localhost:8080 ?'
        : 'Cannot connect to backend. Start backend server first.';
    return { status: 0, text: JSON.stringify({ error: msg }) };
  } finally {
    clearTimeout(t);
  }
}

/* --------------------------
   UI HELPERS
--------------------------- */
function toast(message, type = 'info') {
  const container = qs('#toast-container') || createToastContainer();
  const el = document.createElement('div');
  el.className = `toast toast-${type}`;
  el.setAttribute('role', 'alert');
  el.textContent = message;
  container.appendChild(el);
  requestAnimationFrame(() => el.classList.add('visible'));
  setTimeout(() => {
    el.classList.remove('visible');
    setTimeout(() => el.remove(), 300);
  }, 3200);
}

function createToastContainer() {
  const c = document.createElement('div');
  c.id = 'toast-container';
  c.className = 'toast-container';
  c.setAttribute('aria-live', 'polite');
  document.body.appendChild(c);
  return c;
}

function showLoading(el) {
  if (!el) return;
  el.className = 'result-box loading';
  el.innerHTML = '<span class="spinner"></span> Processing...';
}

function showResult(el, type, content) {
  if (!el) return;
  el.className = `result-box ${type}`;
  el.innerHTML = typeof content === 'string' ? content : content;

  el.querySelectorAll('[data-copy]').forEach(btn => {
    const text = btn.getAttribute('data-copy');
    btn.addEventListener('click', () => copyToClipboard(text));
  });

  el.querySelectorAll('[data-print]').forEach(btn => {
    btn.addEventListener('click', () => printBill(btn.closest('.result-card')));
  });
}

function copyToClipboard(text) {
  navigator.clipboard?.writeText(text).then(() => {
    toast('Copied to clipboard', 'success');
  }).catch(() => toast('Copy failed', 'error'));
}

function printBill(el) {
  if (!el) return;
  const w = window.open('', '_blank');
  w.document.write(`
    <!DOCTYPE html>
    <html><head><title>Bill - Ocean View Resort</title>
    <style>
      body{font-family:sans-serif;padding:24px;max-width:420px;margin:0 auto}
      h2{color:#07141a;border-bottom:2px solid #d9b86c;padding-bottom:8px}
      dl{display:grid;grid-template-columns:auto 1fr;gap:8px 24px}
      dt{color:#555}dd{margin:0}
      .total{font-size:1.2em;font-weight:700;margin-top:12px;padding-top:12px;border-top:1px solid #ddd}
    </style></head><body>${el.outerHTML}</body></html>`);
  w.document.close();
  w.focus();
  w.print();
  w.close();
}

/* --------------------------
   SAFE JSON PARSE (fixes stuck "Processing...")
--------------------------- */
function safeJsonParse(text) {
  try { return { ok: true, data: JSON.parse(text) }; }
  catch { return { ok: false, data: null }; }
}

/* --------------------------
   TEXT HELPERS
--------------------------- */
function escapeHtml(s) {
  if (s == null) return '';
  const div = document.createElement('div');
  div.textContent = s;
  return div.innerHTML;
}

function formatNumber(n) {
  if (n == null || n === '') return '0.00';
  return Number(n).toLocaleString('en-US', { minimumFractionDigits: 2 });
}

/* --------------------------
   DATE + PRICE ESTIMATE
--------------------------- */
function initDateInputs() {
  const today = new Date().toISOString().split('T')[0];
  const checkIn = qs('input[name="checkIn"]');
  const checkOut = qs('input[name="checkOut"]');
  checkIn?.setAttribute('min', today);
  checkOut?.setAttribute('min', today);
  checkIn?.addEventListener('change', () => {
    const val = checkIn.value;
    if (val && checkOut) checkOut.setAttribute('min', val);
  });
}

function initBookingEstimate() {
  const roomSel = qs('select[name="roomTypeId"]');
  const checkIn = qs('input[name="checkIn"]');
  const checkOut = qs('input[name="checkOut"]');
  const hint = qs('#estimateHint');
  if (!roomSel || !checkIn || !checkOut || !hint) return;

  function update() {
    const room = ROOM_RATES[roomSel.value];
    const inVal = checkIn.value;
    const outVal = checkOut.value;
    if (!room || !inVal || !outVal) { hint.textContent = ''; return; }

    const inDate = new Date(inVal);
    const outDate = new Date(outVal);
    const nights = Math.max(0, Math.round((outDate - inDate) / (24 * 60 * 60 * 1000)));

    if (nights === 0) {
      hint.textContent = 'Check-out must be after check-in.';
      hint.className = 'estimate-hint estimate-warn';
      return;
    }

    const total = room.rate * nights;
    hint.textContent = `Estimated total: ${nights} night(s) × LKR ${formatNumber(room.rate)} = LKR ${formatNumber(total)}`;
    hint.className = 'estimate-hint estimate-ok';
  }

  roomSel.addEventListener('change', update);
  checkIn.addEventListener('change', update);
  checkOut.addEventListener('input', update);
  checkOut.addEventListener('change', update);
}

/* --------------------------
   AUTH (SINGLE SOURCE OF TRUTH)
   currentUser = { username, role }
   (auto-migrate old authUser/authRole once)
--------------------------- */
function getCurrentUser() {
  // migrate old keys once
  const oldU = localStorage.getItem('authUser');
  const oldR = localStorage.getItem('authRole');
  if (oldU) {
    localStorage.setItem('currentUser', JSON.stringify({ username: oldU, role: oldR || '' }));
    localStorage.removeItem('authUser');
    localStorage.removeItem('authRole');
  }
  try { return JSON.parse(localStorage.getItem('currentUser')); }
  catch { return null; }
}
function setCurrentUser(user) {
  localStorage.setItem('currentUser', JSON.stringify(user));
}
function clearCurrentUser() {
  localStorage.removeItem('currentUser');
}

function requireAuth(redirectTo = 'login.html', requireRole = null) {
  const user = getCurrentUser();
  if (!user) {
    window.location.href = redirectTo;
    return null;
  }
  if (requireRole && String(user.role || '').toUpperCase() !== String(requireRole).toUpperCase()) {
    window.location.href = 'index.html';
    return null;
  }
  return user;
}

function logout(redirectTo = 'login.html') {
  clearCurrentUser();
  toast('Logged out', 'info');
  setTimeout(() => window.location.href = redirectTo, 250);
}

/* --------------------------
   FORMAT API RESPONSES
--------------------------- */
function formatResponse(status, text, context) {
  const parsed = safeJsonParse(text);
  const data = parsed.ok ? parsed.data : null;

  // backend not reachable
  if (status === 0) {
    const msg = (data && data.error) ? data.error : 'Cannot connect to backend.';
    return { type: 'error', html: `<strong>Error</strong><br>${escapeHtml(msg)}` };
  }

  if (!parsed.ok) {
    return {
      type: status >= 400 ? 'error' : 'info',
      html: `<strong>Response</strong><br><pre>${escapeHtml(text)}</pre>`
    };
  }

  if (status >= 400) {
    const msg = data.error || data.message || text;
    return { type: 'error', html: `<strong>Error</strong><br>${escapeHtml(msg)}` };
  }

  // LOGIN
  if (context === 'login') {
    const ok = !!(data.success || data.ok);
    const username = data.username || data?.user?.username;
    const role = data.role || data?.user?.role || 'GUEST';

    if (ok && username) {
      toast(`Welcome, ${username}!`, 'success');
      setCurrentUser({ username, role });
      return { type: 'success', html: `✓ Welcome, <strong>${escapeHtml(username)}</strong>` };
    }
  }

  // REGISTER
  if (context === 'register') {
    const ok = !!(data.success || data.ok);
    if (ok) {
      return { type: 'success', html: `✓ ${escapeHtml(data.message || 'Account created. Please log in.')}` };
    }
  }

  // RESERVATION CONFIRM
  if (context === 'reservation') {
    const bookingId = data.reservationNo || data.bookingId || data.reservation_id || null;

    if (bookingId) {
      const roomName = (ROOM_RATES[data.roomTypeId]?.name || ('Room ' + data.roomTypeId));
      const copyBtn = `<button type="button" class="btn-icon" data-copy="${escapeHtml(String(bookingId))}" title="Copy reservation number">Copy</button>`;
      return {
        type: 'success',
        html: `
          <div class="result-card">
            <div class="result-card-header">
              <h4>Reservation Confirmed ✅</h4>${copyBtn}
            </div>
            <dl>
              <dt>Reservation No</dt><dd>${escapeHtml(String(bookingId))}</dd>
              <dt>Guest</dt><dd>${escapeHtml(data.guestName || '')}</dd>
              <dt>Room Type</dt><dd>${escapeHtml(roomName)}</dd>
              <dt>Address</dt><dd>${escapeHtml(data.address || '')}</dd>
              <dt>Contact</dt><dd>${escapeHtml(data.contactNo || '')}</dd>
              <dt>Check-in</dt><dd>${escapeHtml(data.checkIn || '')}</dd>
              <dt>Check-out</dt><dd>${escapeHtml(data.checkOut || '')}</dd>
            </dl>
            <div style="margin-top:10px;opacity:.9">
              Thank you for choosing <strong>Ocean View Resort</strong>.
            </div>
          </div>`.trim()
      };
    }

    if (data.success || data.ok) {
      return {
        type: 'success',
        html: `
          <div class="result-card">
            <div class="result-card-header">
              <h4>Reservation Confirmed ✅</h4>
            </div>
            <div style="opacity:.9">${escapeHtml(data.message || 'Reservation created successfully.')}</div>
          </div>`.trim()
      };
    }
  }

  // BILL (simple card)
  if (context === 'bill' && data.reservationNo) {
    const printBtn = `<button type="button" class="btn-icon" data-print title="Print bill">🖨 Print</button>`;
    return {
      type: 'success',
      html: `
        <div class="result-card bill">
          <div class="result-card-header">
            <h4>Bill Summary</h4>${printBtn}
          </div>
          <dl>
            <dt>Reservation</dt><dd>${escapeHtml(data.reservationNo)}</dd>
            <dt>Room Type</dt><dd>${escapeHtml(data.roomType || '')}</dd>
            <dt>Rate per night</dt><dd>LKR ${formatNumber(data.ratePerNight)}</dd>
            <dt>Nights</dt><dd>${escapeHtml(String(data.nights))}</dd>
            <dt class="total">Total</dt><dd class="total">LKR ${formatNumber(data.total)}</dd>
          </dl>
        </div>`.trim()
    };
  }

  return { type: 'info', html: `<pre>${escapeHtml(text)}</pre>` };
}

/* --------------------------
   NAV ACTIVE HIGHLIGHT
--------------------------- */
function normalizePath(p) {
  if (!p) return '';
  return p.replace(/\\/g, '/').split('?')[0];
}
function fileNameFromUrl(url) {
  try {
    const u = new URL(url, window.location.href);
    const path = normalizePath(u.pathname);
    const file = path.split('/').filter(Boolean).pop() || '';
    return file || 'index.html';
  } catch {
    return '';
  }
}

function initNavAutoActive() {
  const currentFile = fileNameFromUrl(window.location.href) || 'index.html';
  const currentHash = (window.location.hash || '').toLowerCase();

  qsa('.nav-links a').forEach(a => {
    if (a.classList.contains('help')) return;

    const href = a.getAttribute('href') || '';
    if (!href) return;
    if (href.startsWith('http://') || href.startsWith('https://')) return;

    const targetFile = fileNameFromUrl(href) || 'index.html';
    const targetHash = (href.includes('#') ? ('#' + href.split('#')[1]) : '').toLowerCase();

    let active = false;
    if (targetFile === currentFile) {
      if (targetHash) active = (targetHash === currentHash);
      else active = true;
    }
    a.classList.toggle('active', active);
  });
}

function initApiHelpLinks() {
  qsa('a.help').forEach(a => {
    a.href = API + '/help';
    a.target = '_blank';
    a.rel = 'noreferrer';
  });
}

/* --------------------------
   AUTH UI (Guest pages navbar only)
--------------------------- */
function initAuthUi() {
  const user = getCurrentUser();
  const nav = qs('.nav-links');
  const bookBtn = qs('.nav-cta');

  if (bookBtn) bookBtn.href = user ? 'index.html#booking' : 'login.html';
  if (!nav) return;

  qs('#navWelcome')?.remove();
  qs('#navLogout')?.remove();

  const loginLink = nav.querySelector('a[href="login.html"]');
  if (loginLink) loginLink.style.display = user ? 'none' : '';

  if (!user) return;

  const welcome = document.createElement('span');
  welcome.id = 'navWelcome';
  welcome.className = 'nav-welcome';
  welcome.textContent = `Hi, ${user.username}${user.role ? ' (' + user.role + ')' : ''}`;
  nav.appendChild(welcome);

  const out = document.createElement('a');
  out.id = 'navLogout';
  out.href = '#';
  out.className = 'nav-logout';
  out.textContent = 'Logout';
  out.addEventListener('click', (e) => {
    e.preventDefault();
    logout('index.html');
  });
  nav.appendChild(out);
}

/* --------------------------
   BEAUTIFUL INVOICE + PRINT
--------------------------- */
function buildInvoiceHTML(details, bill) {
  const issued = new Date().toLocaleString();
  const invoiceNo = `INV-${bill.reservationNo || details.reservationNo || ''}`;
  const hotelName = "Ocean View Resort";
  const hotelLine = "Galle District • Sri Lanka";

  return `
  <div class="invoice-wrap" id="invoiceCard">
    <div class="invoice-head">
      <div class="invoice-brand">
        <div class="invoice-title">${hotelName}</div>
        <div class="invoice-sub">${hotelLine}</div>
      </div>
      <div class="invoice-meta">
        <div><strong>Invoice</strong></div>
        <div class="muted">${escapeHtml(invoiceNo)}</div>
        <div class="muted">Issued: ${escapeHtml(issued)}</div>
      </div>
    </div>

    <hr class="invoice-hr"/>

    <div class="invoice-grid">
      <div>
        <div class="label">Reservation No</div>
        <div class="value">${escapeHtml(details.reservationNo || bill.reservationNo || '')}</div>
      </div>
      <div>
        <div class="label">Guest Name</div>
        <div class="value">${escapeHtml(details.guestName || '')}</div>
      </div>
      <div>
        <div class="label">Contact</div>
        <div class="value">${escapeHtml(details.contactNo || '')}</div>
      </div>
      <div>
        <div class="label">Room Type</div>
        <div class="value">${escapeHtml(bill.roomType || '')}</div>
      </div>
      <div>
        <div class="label">Check-In</div>
        <div class="value">${escapeHtml(details.checkIn || '')}</div>
      </div>
      <div>
        <div class="label">Check-Out</div>
        <div class="value">${escapeHtml(details.checkOut || '')}</div>
      </div>
    </div>

    <hr class="invoice-hr"/>

    <table class="invoice-table">
      <thead>
        <tr>
          <th>Description</th>
          <th style="text-align:right;">Amount (LKR)</th>
        </tr>
      </thead>
      <tbody>
        <tr>
          <td>Rate per night</td>
          <td style="text-align:right;">${formatNumber(bill.ratePerNight || 0)}</td>
        </tr>
        <tr>
          <td>Nights</td>
          <td style="text-align:right;">${escapeHtml(String(bill.nights || 0))}</td>
        </tr>
        <tr class="total-row">
          <td><strong>Total</strong></td>
          <td style="text-align:right;"><strong>${formatNumber(bill.total || 0)}</strong></td>
        </tr>
      </tbody>
    </table>

    <div class="invoice-actions">
      <button type="button" class="btn primary" id="printInvoiceBtn">🖨 Print Invoice</button>
      <button type="button" class="btn" id="copyResBtn">📋 Copy Reservation No</button>
    </div>

    <div class="invoice-foot muted">
      Thank you for choosing Ocean View Resort. Luxury Redefined by the Sea.
    </div>
  </div>
  `;
}

function printInvoiceFromCard(cardEl) {
  if (!cardEl) return;
  const html = cardEl.outerHTML;

  const w = window.open('', '_blank');
  w.document.write(`
    <!doctype html>
    <html>
    <head>
      <meta charset="utf-8"/>
      <title>Invoice - Ocean View Resort</title>
      <style>
        body{font-family:Arial, sans-serif; padding:24px; background:#fff;}
        .invoice-wrap{max-width:820px;margin:0 auto;border:1px solid #ddd;border-radius:12px;padding:18px;}
        .invoice-head{display:flex;justify-content:space-between;gap:16px;align-items:flex-start;}
        .invoice-title{font-size:20px;font-weight:800;letter-spacing:.3px;}
        .invoice-sub{color:#555;margin-top:4px;}
        .invoice-meta{text-align:right;}
        .muted{color:#666;font-size:13px;}
        .invoice-hr{border:none;border-top:1px solid #e6e6e6;margin:14px 0;}
        .invoice-grid{display:grid;grid-template-columns:1fr 1fr;gap:10px 18px;}
        .label{color:#666;font-size:12px;}
        .value{font-weight:700;margin-top:2px;}
        .invoice-table{width:100%;border-collapse:collapse;margin-top:6px;}
        .invoice-table th,.invoice-table td{padding:10px;border-bottom:1px solid #eee;}
        .invoice-table thead th{background:#f7f7f7;}
        .total-row td{border-top:2px solid #111;border-bottom:none;}
        .invoice-actions{display:none;}
        .invoice-foot{margin-top:14px;text-align:center;}
      </style>
    </head>
    <body>${html}</body>
    </html>
  `);
  w.document.close();
  w.focus();
  w.print();
  w.close();
}

async function renderInvoice(reservationNo, outputEl) {
  if (!reservationNo) {
    showResult(outputEl, 'error', 'Please enter a reservation number.');
    return;
  }

  showLoading(outputEl);

  // 1) reservation details
  const d = await getText(`${API}/reservations/${encodeURIComponent(reservationNo)}`);
  const parsedD = safeJsonParse(d.text);

  if (!parsedD.ok) {
    showResult(outputEl, 'error',
      `<strong>Error</strong><br>Backend returned an invalid response (not JSON).<br><pre>${escapeHtml(d.text)}</pre>`
    );
    return;
  }

  const details = parsedD.data;

  if (d.status >= 400) {
    const msg = details.error || details.message || d.text;
    showResult(outputEl, 'error', `<strong>Error</strong><br>${escapeHtml(msg)}`);
    return;
  }

  // 2) bill
  const b = await getText(`${API}/reservations/${encodeURIComponent(reservationNo)}/bill`);
  const parsedB = safeJsonParse(b.text);

  if (!parsedB.ok) {
    showResult(outputEl, 'error',
      `<strong>Error</strong><br>Backend returned an invalid bill response (not JSON).<br><pre>${escapeHtml(b.text)}</pre>`
    );
    return;
  }

  const bill = parsedB.data;

  if (b.status >= 400) {
    const msg = bill.error || bill.message || b.text;
    showResult(outputEl, 'error', `<strong>Error</strong><br>${escapeHtml(msg)}`);
    return;
  }

  // Render invoice card
  const html = buildInvoiceHTML(details, bill);
  showResult(outputEl, 'success', html);

  // Wire invoice buttons
  const card = document.getElementById('invoiceCard');
  document.getElementById('printInvoiceBtn')?.addEventListener('click', () => printInvoiceFromCard(card));
  document.getElementById('copyResBtn')?.addEventListener('click', () => {
    const resNo = details.reservationNo || bill.reservationNo || reservationNo;
    navigator.clipboard?.writeText(resNo);
    toast('Reservation number copied', 'success');
  });
}

/* --------------------------
   BOOT
--------------------------- */
document.addEventListener('DOMContentLoaded', () => {
  initDateInputs();
  initBookingEstimate();
  initNavAutoActive();
  initApiHelpLinks();
  initAuthUi();
});

/* Expose helpers for your pages */
window.API = API;
window.postForm = postForm;
window.postJson = postJson;
window.getText = getText;

window.formatResponse = formatResponse;
window.showLoading = showLoading;
window.showResult = showResult;

window.getCurrentUser = getCurrentUser;
window.setCurrentUser = setCurrentUser;
window.clearCurrentUser = clearCurrentUser;
window.requireAuth = requireAuth;
window.logout = logout;

window.renderInvoice = renderInvoice;