/* Shared helpers and a generic CRUD page builder used by every page. */
const NAV = [
  ['index.html', 'bi-speedometer2', 'Dashboard'],
  ['patients.html', 'bi-people', 'Patients'],
  ['doctors.html', 'bi-person-badge', 'Doctors'],
  ['appointments.html', 'bi-calendar-check', 'Appointments'],
  ['departments.html', 'bi-building', 'Departments'],
  ['records.html', 'bi-file-medical', 'Medical Records'],
  ['billing.html', 'bi-receipt', 'Billing'],
];

const esc = (v) => String(v ?? '').replace(/[&<>"']/g,
  (c) => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));

const fmtDateTime = (v) => v ? new Date(v).toLocaleString([], {dateStyle: 'medium', timeStyle: 'short'}) : '';
const fmtDate = (v) => v ? new Date(v + 'T00:00:00').toLocaleDateString([], {dateStyle: 'medium'}) : '';
const fmtMoney = (v) => Number(v ?? 0).toLocaleString(undefined, {style: 'currency', currency: 'INR'});

const STATUS_CLASS = {
  SCHEDULED: 'primary', COMPLETED: 'success', CANCELLED: 'secondary', PENDING: 'warning', PAID: 'success',
};
const badge = (s) => `<span class="badge text-bg-${STATUS_CLASS[s] || 'light'}">${esc(s)}</span>`;

class ApiError extends Error {
  constructor(message, fieldErrors, status) {
    super(message);
    this.fieldErrors = fieldErrors || {};
    this.status = status;
  }
}

async function api(method, url, body) {
  let res;
  try {
    res = await fetch(url, {
      method,
      headers: body === undefined ? {} : {'Content-Type': 'application/json'},
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch (e) {
    throw new ApiError('Cannot reach the server. Check your connection and try again.', {}, 0);
  }
  if (res.status === 204) return null;
  let data = null;
  try { data = await res.json(); } catch (e) { /* non-JSON body */ }
  if (!res.ok) {
    throw new ApiError((data && data.message) || `Request failed (${res.status})`, data && data.fieldErrors, res.status);
  }
  return data;
}

function toast(message, type = 'success') {
  const box = document.getElementById('toasts');
  const el = document.createElement('div');
  el.className = `toast align-items-center text-bg-${type} border-0 show`;
  el.setAttribute('role', 'alert');
  el.innerHTML = `<div class="d-flex"><div class="toast-body">${esc(message)}</div>
    <button type="button" class="btn-close btn-close-white me-2 m-auto" aria-label="Close"></button></div>`;
  el.querySelector('button').onclick = () => el.remove();
  box.appendChild(el);
  setTimeout(() => el.remove(), type === 'danger' ? 7000 : 3500);
}

function layout(active, title) {
  document.body.insertAdjacentHTML('afterbegin', `
    <aside id="sidebar">
      <div class="brand"><i class="bi bi-hospital me-2"></i>MediCare HMS</div>
      <nav class="nav flex-column mt-2">
        ${NAV.map(([href, icon, label]) =>
    `<a class="nav-link ${href === active ? 'active' : ''}" href="${href}"><i class="bi ${icon}"></i>${label}</a>`).join('')}
      </nav>
    </aside>
    <div id="sidebar-backdrop"></div>
    <div id="toasts"></div>`);
  const main = document.querySelector('.main');
  main.insertAdjacentHTML('afterbegin', `
    <header class="topbar d-flex align-items-center gap-3">
      <button class="btn btn-outline-secondary d-lg-none" id="menu-btn" aria-label="Toggle menu"><i class="bi bi-list"></i></button>
      <h1 class="h5 mb-0">${esc(title)}</h1>
      <span class="ms-auto text-muted small d-none d-md-inline">${new Date().toLocaleDateString([], {dateStyle: 'full'})}</span>
    </header>`);
  document.getElementById('menu-btn').onclick = () => document.body.classList.toggle('sidebar-open');
  document.getElementById('sidebar-backdrop').onclick = () => document.body.classList.remove('sidebar-open');
}

function confirmDialog(message) {
  return new Promise((resolve) => {
    const el = document.createElement('div');
    el.className = 'modal fade';
    el.innerHTML = `<div class="modal-dialog modal-dialog-centered"><div class="modal-content">
      <div class="modal-header"><h5 class="modal-title">Please confirm</h5><button class="btn-close" data-bs-dismiss="modal"></button></div>
      <div class="modal-body">${esc(message)}</div>
      <div class="modal-footer"><button class="btn btn-light" data-bs-dismiss="modal">Cancel</button>
      <button class="btn btn-danger" id="confirm-ok">Confirm</button></div></div></div>`;
    document.body.appendChild(el);
    const modal = new bootstrap.Modal(el);
    let result = false;
    el.querySelector('#confirm-ok').onclick = () => { result = true; modal.hide(); };
    el.addEventListener('hidden.bs.modal', () => { el.remove(); resolve(result); });
    modal.show();
  });
}

/**
 * cfg: {nav, title, singular, endpoint, columns:[{label, render(row)}], fields:[...], filters:[...],
 *       rowActions:[{label, icon, cls, show(row), confirm, run(row)}], payload(values)}
 * field: {name, label, type: text|email|tel|date|datetime-local|time|number|textarea|select|bool,
 *         required, col, options:[{value,label}] | optionsUrl + optionLabel(row), help, step}
 */
function crudPage(cfg) {
  layout(cfg.nav, cfg.title);
  const content = document.getElementById('content');
  content.innerHTML = `
    <div class="d-flex flex-wrap gap-2 align-items-center mb-3">
      <form id="filters" class="row g-2 flex-grow-1"></form>
      <button class="btn btn-primary" id="add-btn"><i class="bi bi-plus-lg me-1"></i>Add ${esc(cfg.singular)}</button>
    </div>
    <div class="panel p-2 p-md-3">
      <div class="table-responsive"><table class="table table-hover align-middle mb-0">
        <thead class="table-light"><tr>${cfg.columns.map((c) => `<th>${esc(c.label)}</th>`).join('')}<th class="text-end">Actions</th></tr></thead>
        <tbody id="rows"></tbody></table></div>
      <div id="empty" class="text-center text-muted py-4 d-none">No records found.</div>
      <div class="small text-muted mt-2" id="count"></div>
    </div>
    <div class="modal fade" id="form-modal" tabindex="-1"><div class="modal-dialog modal-lg modal-dialog-scrollable"><div class="modal-content">
      <form id="form" novalidate>
        <div class="modal-header"><h5 class="modal-title" id="form-title"></h5><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div>
        <div class="modal-body"><div class="alert alert-danger d-none" id="form-error"></div><div class="row g-3" id="form-fields"></div></div>
        <div class="modal-footer"><button type="button" class="btn btn-light" data-bs-dismiss="modal">Cancel</button>
        <button class="btn btn-primary" type="submit" id="save-btn">Save</button></div>
      </form></div></div></div>`;

  const loadOptions = async (f) => {
    if (f.options) return f.options;
    const rows = await api('GET', f.optionsUrl);
    return rows.map((r) => ({value: r.id, label: f.optionLabel(r)}));
  };
  const optionsHtml = (opts, blank) => (blank ? `<option value="">${esc(blank)}</option>` : '') +
    opts.map((o) => `<option value="${esc(o.value)}">${esc(o.label)}</option>`).join('');

  // filters
  const filterForm = document.getElementById('filters');
  filterForm.innerHTML = (cfg.filters || []).map((f) => f.type === 'select'
    ? `<div class="col-6 col-md-auto"><select class="form-select" name="${f.name}" aria-label="${esc(f.label)}"></select></div>`
    : f.type === 'date'
      ? `<div class="col-6 col-md-auto"><input type="date" class="form-control" name="${f.name}" aria-label="${esc(f.label)}"></div>`
      : `<div class="col-12 col-md-4"><div class="input-group"><span class="input-group-text"><i class="bi bi-search"></i></span>
         <input class="form-control" name="${f.name}" placeholder="${esc(f.label)}" aria-label="${esc(f.label)}"></div></div>`).join('') +
    `<div class="col-auto"><button type="button" class="btn btn-outline-secondary" id="clear-filters">Clear</button></div>`;
  (cfg.filters || []).filter((f) => f.type === 'select').forEach(async (f) => {
    try {
      filterForm.elements[f.name].innerHTML = optionsHtml(await loadOptions(f), f.label);
    } catch (e) { toast(e.message, 'danger'); }
  });

  let rows = [];
  const query = () => {
    const p = new URLSearchParams();
    for (const f of cfg.filters || []) {
      const v = filterForm.elements[f.name].value.trim();
      if (v) p.set(f.name, v);
    }
    const s = p.toString();
    return cfg.endpoint + (s ? '?' + s : '');
  };

  async function load() {
    try {
      rows = await api('GET', query());
    } catch (e) { toast(e.message, 'danger'); return; }
    const tbody = document.getElementById('rows');
    tbody.innerHTML = rows.map((r, i) => `<tr>
      ${cfg.columns.map((c) => `<td>${c.render(r)}</td>`).join('')}
      <td class="text-end actions">
        ${(cfg.rowActions || []).filter((a) => !a.show || a.show(r)).map((a) =>
    `<button class="btn btn-sm ${a.cls || 'btn-outline-secondary'}" data-act="${a.label}" data-i="${i}" title="${esc(a.label)}"><i class="bi ${a.icon}"></i></button>`).join(' ')}
        <button class="btn btn-sm btn-outline-primary" data-act="edit" data-i="${i}" title="Edit"><i class="bi bi-pencil"></i></button>
        <button class="btn btn-sm btn-outline-danger" data-act="delete" data-i="${i}" title="Delete"><i class="bi bi-trash"></i></button>
      </td></tr>`).join('');
    document.getElementById('empty').classList.toggle('d-none', rows.length > 0);
    document.getElementById('count').textContent = rows.length ? `${rows.length} record(s)` : '';
  }

  let timer;
  filterForm.addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(load, 300); });
  filterForm.addEventListener('submit', (e) => e.preventDefault());
  document.getElementById('clear-filters').onclick = () => { filterForm.reset(); load(); };

  // form modal
  const modalEl = document.getElementById('form-modal');
  const modal = new bootstrap.Modal(modalEl);
  const form = document.getElementById('form');
  let editing = null;

  const fieldHtml = (f) => {
    const id = 'f-' + f.name;
    const req = f.required ? ' <span class="text-danger">*</span>' : '';
    let input;
    if (f.type === 'textarea') input = `<textarea class="form-control" id="${id}" name="${f.name}" rows="3"></textarea>`;
    else if (f.type === 'select' || f.type === 'bool') input = `<select class="form-select" id="${id}" name="${f.name}"></select>`;
    else input = `<input class="form-control" id="${id}" name="${f.name}" type="${f.type || 'text'}"${f.step ? ` step="${f.step}"` : ''}>`;
    return `<div class="col-12 col-md-${f.col || 6}"><label class="form-label" for="${id}">${esc(f.label)}${req}</label>${input}
      <div class="invalid-feedback"></div>${f.help ? `<div class="form-text">${esc(f.help)}</div>` : ''}</div>`;
  };
  document.getElementById('form-fields').innerHTML = cfg.fields.map(fieldHtml).join('');

  const toInput = (f, v) => {
    if (v === null || v === undefined) return '';
    if (f.type === 'datetime-local') return String(v).slice(0, 16);
    if (f.type === 'time') return String(v).slice(0, 5);
    return String(v);
  };

  async function openForm(row) {
    editing = row;
    form.reset();
    clearErrors();
    document.getElementById('form-title').textContent = (row ? 'Edit ' : 'Add ') + cfg.singular;
    for (const f of cfg.fields) {
      const el = form.elements[f.name];
      if (f.type === 'select') {
        try {
          el.innerHTML = optionsHtml(await loadOptions(f), f.required ? 'Select…' : '— None —');
        } catch (e) { toast(e.message, 'danger'); }
      } else if (f.type === 'bool') {
        el.innerHTML = `<option value="true">${esc(f.trueLabel || 'Yes')}</option><option value="false">${esc(f.falseLabel || 'No')}</option>`;
      }
      el.value = row ? toInput(f, row[f.name]) : (f.default ?? '');
    }
    modal.show();
  }

  function clearErrors() {
    document.getElementById('form-error').classList.add('d-none');
    form.querySelectorAll('.is-invalid').forEach((e) => e.classList.remove('is-invalid'));
  }

  function values() {
    const out = {};
    for (const f of cfg.fields) {
      const raw = form.elements[f.name].value;
      let v = typeof raw === 'string' ? raw.trim() : raw;
      if (v === '') v = null;
      else if (f.type === 'number' || (f.type === 'select' && f.numeric !== false && f.optionsUrl)) v = Number(v);
      else if (f.type === 'bool') v = v === 'true';
      out[f.name] = v;
    }
    return cfg.payload ? cfg.payload(out) : out;
  }

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    clearErrors();
    const btn = document.getElementById('save-btn');
    btn.disabled = true;
    try {
      const body = values();
      if (editing) await api('PUT', `${cfg.endpoint}/${editing.id}`, body);
      else await api('POST', cfg.endpoint, body);
      modal.hide();
      toast(`${cfg.singular} ${editing ? 'updated' : 'created'} successfully`);
      await load();
    } catch (err) {
      const box = document.getElementById('form-error');
      box.textContent = err.message;
      box.classList.remove('d-none');
      for (const [name, msg] of Object.entries(err.fieldErrors || {})) {
        const el = form.elements[name];
        if (el) {
          el.classList.add('is-invalid');
          el.parentElement.querySelector('.invalid-feedback').textContent = msg;
        }
      }
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('add-btn').onclick = () => openForm(null);
  document.getElementById('rows').addEventListener('click', async (e) => {
    const btn = e.target.closest('button[data-act]');
    if (!btn) return;
    const row = rows[Number(btn.dataset.i)];
    const act = btn.dataset.act;
    try {
      if (act === 'edit') return openForm(row);
      if (act === 'delete') {
        if (!await confirmDialog(`Delete this ${cfg.singular.toLowerCase()}? This cannot be undone.`)) return;
        await api('DELETE', `${cfg.endpoint}/${row.id}`);
        toast(`${cfg.singular} deleted`);
      } else {
        const a = cfg.rowActions.find((x) => x.label === act);
        if (a.confirm && !await confirmDialog(a.confirm)) return;
        await a.run(row);
      }
      await load();
    } catch (err) { toast(err.message, 'danger'); }
  });

  load();
}
