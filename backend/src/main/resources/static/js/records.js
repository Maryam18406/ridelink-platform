// Runs all six management pages. The page's data-module attribute says which one.

const moduleName = document.getElementById('page').dataset.module;
const config = MODULES[moduleName];
const apiPath = `/api/${moduleName}`;

const form = document.getElementById('recordForm');
const modal = new bootstrap.Modal(document.getElementById('recordModal'));
const saveButton = document.getElementById('saveButton');
const input = name => form.elements[name];

let records = [];
let lookups = {};      // choices for dropdowns that come from the database
let editing = null;    // null means we are adding a new record

// ---------- Table ----------

async function loadRecords() {
    try {
        records = await api(apiPath);
        showRecords();
    } catch (error) {
        document.getElementById('rows').innerHTML =
            `<tr><td colspan="${config.columns.length + 2}">Records could not be loaded.</td></tr>`;
        showMessage('message', error.message, 'danger');
    }
}

function showRecords() {
    const search = document.getElementById('search').value.trim().toLowerCase();
    const matches = records.filter(record =>
        config.columns.some(([, read]) => String(read(record) ?? '').toLowerCase().includes(search)));

    document.getElementById('rows').innerHTML = matches.map(record => `
        <tr>
            <td>${record[config.id]}</td>
            ${config.columns.map(([, read]) => `<td>${escapeHtml(read(record))}</td>`).join('')}
            <td class="text-end text-nowrap">
                <button type="button" class="btn btn-sm btn-outline-secondary" data-action="edit" data-id="${record[config.id]}">Edit</button>
                <button type="button" class="btn btn-sm btn-outline-danger" data-action="delete" data-id="${record[config.id]}">Delete</button>
            </td>
        </tr>`).join('') || `<tr><td colspan="${config.columns.length + 2}">No records found.</td></tr>`;
}

// ---------- Form ----------

// Gets fresh dropdown choices, such as the list of drivers.
async function loadLookups() {
    for (const field of config.fields.filter(item => item.lookup)) {
        const { path, id, only } = field.lookup;
        const used = records
            .filter(record => field.onePerRecord && record !== editing)
            .map(record => record[field.name]?.[id]);
        const currentId = editing?.[field.name]?.[id];

        lookups[field.name] = (await api(path)).filter(item =>
            item[id] === currentId || (!used.includes(item[id]) && (!only || only(item))));
    }
}

// The value a field should start with.
function startValue(field) {
    if (editing) {
        const value = editing[field.name];
        if (field.lookup) return String(value?.[field.lookup.id] ?? '');
        if (field.type === 'datetime-local') return (value ?? '').slice(0, 16);
        return String(value ?? '');
    }
    const now = new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString();
    if (field.type === 'datetime-local') return now.slice(0, 16);
    if (field.type === 'date') return now.slice(0, 10);
    return field.value ?? '';
}

function fieldHtml(field) {
    const value = startValue(field);
    const common = `id="${field.name}" name="${field.name}"`;
    const option = (optionValue, label) =>
        `<option value="${escapeHtml(optionValue)}" ${optionValue === value ? 'selected' : ''}>${escapeHtml(label)}</option>`;
    let control;

    if (field.lookup) {
        const choices = lookups[field.name];
        const first = field.empty ?? (choices.length ? 'Choose...' : 'None available');
        control = `<select class="form-select" ${common}>${option('', first)}${
            choices.map(item => option(String(item[field.lookup.id]), field.lookup.label(item))).join('')}</select>`;
    } else if (field.options) {
        // Keeps an existing value that is not in our list, so editing never changes it silently.
        const choices = value && !field.options.includes(value) ? [value, ...field.options] : field.options;
        control = `<select class="form-select" ${common}>${choices.map(item => option(item, item)).join('')}</select>`;
    } else if (field.type === 'textarea') {
        control = `<textarea class="form-control" rows="3" ${common} maxlength="${field.max}"></textarea>`;
    } else {
        control = `<input class="form-control" type="${field.type ?? 'text'}" ${common}
            ${field.max ? `maxlength="${field.max}"` : ''} ${field.type === 'number' ? 'min="0" step="0.01"' : ''}>`;
    }

    return `
        <div class="mb-3">
            <label class="form-label" for="${field.name}">${field.label}${field.required || field.empty ? '' : ' (optional)'}</label>
            ${control}
            <div class="invalid-feedback"></div>
        </div>`;
}

async function openForm(record = null) {
    editing = record;
    showMessage('message', '');
    try {
        await loadLookups();
    } catch (error) {
        showMessage('message', error.message, 'danger');
        return;
    }

    document.getElementById('modalTitle').textContent = `${record ? 'Edit' : 'Add'} ${config.single}`;
    document.getElementById('formFields').innerHTML = config.fields.map(fieldHtml).join('');
    showMessage('formMessage', '');

    config.fields.forEach(field => {
        if (!field.lookup && !field.options) input(field.name).value = startValue(field);
        if (field.copy) {
            input(field.name).addEventListener('change', event => {
                const chosen = lookups[field.name].find(item => String(item[field.lookup.id]) === event.target.value);
                if (chosen) input(field.copy.to).value = chosen[field.copy.from];
            });
        }
    });
    modal.show();
}

function showFieldError(name, text) {
    input(name).classList.add('is-invalid');
    input(name).nextElementSibling.textContent = text;
}

// Checks the form before sending it. Returns true when everything is fine.
function isValid() {
    let valid = true;
    config.fields.forEach(field => {
        const control = input(field.name);
        const value = control.value.trim();
        let problem = '';

        if (control.validity.badInput) problem = 'Enter a valid value.';
        else if (field.required && !value) problem = `${field.label} is required.`;
        else if (value && field.pattern && !field.pattern.test(value)) problem = field.hint;
        else if (value && field.type === 'number' && !control.validity.valid) {
            problem = 'Enter an amount of 0 or more, with up to 2 decimals.';
        }

        if (problem) {
            showFieldError(field.name, problem);
            valid = false;
        }
    });
    return valid;
}

// Turns the form into the JSON shape the API expects.
function readForm() {
    const record = {};
    config.fields.forEach(field => {
        const value = input(field.name).value.trim();
        if (!value) record[field.name] = null;
        else if (field.lookup) record[field.name] = { [field.lookup.id]: Number(value) };
        else if (field.type === 'number' || field.number) record[field.name] = Number(value);
        else record[field.name] = value;
    });
    return record;
}

async function saveRecord(event) {
    event.preventDefault();
    showMessage('formMessage', '');
    config.fields.forEach(field => input(field.name).classList.remove('is-invalid'));
    if (!isValid()) return;

    saveButton.disabled = true;
    try {
        if (editing) await api(`${apiPath}/${editing[config.id]}`, 'PUT', readForm());
        else await api(apiPath, 'POST', readForm());

        modal.hide();
        showMessage('message', `The ${config.single} was ${editing ? 'updated' : 'added'}.`);
        await loadRecords();
    } catch (error) {
        const known = config.fields.filter(field => error.fields?.[field.name]);
        known.forEach(field => showFieldError(field.name, error.fields[field.name]));
        if (!known.length) {
            showMessage('formMessage', error.status === 409 ? config.duplicate : error.message, 'danger');
        }
    } finally {
        saveButton.disabled = false;
    }
}

async function deleteRecord(record) {
    if (!confirm(`Delete ${config.single} #${record[config.id]}? This cannot be undone.`)) return;
    try {
        await api(`${apiPath}/${record[config.id]}`, 'DELETE');
        showMessage('message', `The ${config.single} was deleted.`);
        await loadRecords();
    } catch (error) {
        showMessage('message', error.status === 409 ? config.inUse : error.message, 'danger');
    }
}

// ---------- Start ----------

document.getElementById('headings').innerHTML =
    ['ID', ...config.columns.map(([title]) => title)].map(title => `<th>${title}</th>`).join('') +
    '<th class="text-end">Actions</th>';
document.getElementById('addButton').textContent = `Add ${config.single}`;
document.getElementById('addButton').addEventListener('click', () => openForm());
document.getElementById('search').addEventListener('input', showRecords);
form.addEventListener('submit', saveRecord);
document.getElementById('rows').addEventListener('click', event => {
    const button = event.target.closest('button[data-action]');
    if (!button) return;
    const record = records.find(item => item[config.id] === Number(button.dataset.id));
    if (button.dataset.action === 'edit') openForm(record);
    else deleteRecord(record);
});

loadRecords();
