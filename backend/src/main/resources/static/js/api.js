// Shared helpers used by every page.

// Calls the backend. Throws an error with a readable message if it fails.
async function api(path, method = 'GET', body = null) {
    const options = { method };
    if (body) {
        options.headers = { 'Content-Type': 'application/json' };
        options.body = JSON.stringify(body);
    }

    let response;
    try {
        response = await fetch(path, options);
    } catch {
        throw new Error('Cannot reach the server. Is the backend running?');
    }

    // DELETE and some 404 responses have an empty body.
    const text = await response.text();
    let data = null;
    try {
        data = text ? JSON.parse(text) : null;
    } catch {
        data = null;
    }

    if (!response.ok) {
        const error = new Error(data?.message || data?.error || `Request failed (${response.status})`);
        error.status = response.status;
        error.fields = data?.errors || {};
        throw error;
    }
    return data;
}

// Makes text safe to place inside HTML.
function escapeHtml(value) {
    const div = document.createElement('div');
    div.textContent = value ?? '';
    return div.innerHTML.replaceAll('"', '&quot;');
}

// Shows a message. Type is a Bootstrap color: success, danger, or warning.
function showMessage(id, text, type = 'success') {
    const box = document.getElementById(id);
    box.className = text ? `alert alert-${type}` : '';
    box.textContent = text;
}

function fullName(person) {
    return person ? `${person.firstName} ${person.lastName}` : 'Unassigned';
}

function formatMoney(value) {
    return Number(value ?? 0).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function formatDate(value) {
    return value ? new Date(value).toLocaleString('en-US', { dateStyle: 'medium', timeStyle: 'short' }) : '';
}

// For dates without a time, such as 2026-12-25.
function formatDay(value) {
    return value ? new Date(`${value}T00:00`).toLocaleDateString('en-US', { dateStyle: 'medium' }) : '';
}
