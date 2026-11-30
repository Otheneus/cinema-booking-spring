// Tiny fetch wrapper: adds the JWT and parses JSON / ProblemDetail errors.
const KEY = 'cinema.auth';

export function loadAuth() {
    try {
        return JSON.parse(localStorage.getItem(KEY));
    } catch {
        return null;
    }
}

export function saveAuth(auth) {
    if (auth) localStorage.setItem(KEY, JSON.stringify(auth));
    else localStorage.removeItem(KEY);
}

export async function api(path, { method = 'GET', body, token } = {}) {
    const headers = {};
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    if (token) headers['Authorization'] = `Bearer ${token}`;
    const res = await fetch(path, {
        method,
        headers,
        body: body === undefined ? undefined : JSON.stringify(body),
    });
    let data = null;
    const text = await res.text();
    if (text) {
        try { data = JSON.parse(text); } catch { data = text; }
    }
    return { ok: res.ok, status: res.status, data };
}

/** Human message from a failed call. */
export function errorText(r) {
    if (r.data && typeof r.data === 'object') return r.data.detail || r.data.title || `Error ${r.status}`;
    return `Error ${r.status}`;
}
