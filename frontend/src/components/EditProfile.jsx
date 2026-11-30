import React, { useState, useEffect, useCallback } from 'react';
import { api, errorText } from '../api';

// Profile edit with optimistic concurrency: the version we loaded goes back
// with the update; if someone saved in between, the API answers 409.
export default function EditProfile({ auth, setAuth }) {
    const [user, setUser] = useState(null);
    const [message, setMessage] = useState({ text: '', type: '' });

    const load = useCallback(async () => {
        const r = await api('/api/users/me', { token: auth.token });
        if (r.status === 401) setAuth(null); // token expired
        else if (r.ok) setUser(r.data);
    }, [auth.token, setAuth]);

    useEffect(() => { load(); }, [load]);

    const save = async (e) => {
        e.preventDefault();
        const r = await api('/api/users/me', {
            method: 'PUT', token: auth.token,
            body: { fullName: user.fullName, phone: user.phone, version: user.version },
        });
        if (r.ok) {
            setUser(r.data);
            setMessage({ text: 'Profile saved.', type: 'success' });
        } else {
            setMessage({ text: errorText(r), type: 'danger' });
        }
    };

    const remove = async () => {
        if (!window.confirm('Delete your account? Your bookings are released.')) return;
        const r = await api(`/api/users/me?version=${user.version}`, { method: 'DELETE', token: auth.token });
        if (r.ok) setAuth(null);
        else setMessage({ text: errorText(r), type: 'danger' });
    };

    if (!user) return <p className="text-muted">Loading…</p>;

    return (
        <form onSubmit={save}>
            {message.text && <div className={`alert alert-${message.type} py-2`}>{message.text}</div>}
            <label className="form-label text-muted small mb-1">
                {user.username} · id {user.id} · version {user.version}
            </label>
            <input className="form-control mb-2" value={user.fullName}
                   onChange={(e) => setUser({ ...user, fullName: e.target.value })} required />
            <input className="form-control mb-3" value={user.phone}
                   onChange={(e) => setUser({ ...user, phone: e.target.value })} required />
            <div className="d-flex gap-2">
                <button type="submit" className="btn btn-success">Save</button>
                <button type="button" className="btn btn-outline-secondary" onClick={() => { setMessage({}); load(); }}>
                    Reload
                </button>
                <button type="button" className="btn btn-danger ms-auto" onClick={remove}>Delete account</button>
            </div>
        </form>
    );
}
