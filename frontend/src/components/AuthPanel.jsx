import React, { useState } from 'react';
import { api, errorText } from '../api';

export default function AuthPanel({ setAuth }) {
    const [mode, setMode] = useState('login');
    const [form, setForm] = useState({ username: '', password: '', fullName: '', phone: '' });
    const [error, setError] = useState('');

    const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

    const submit = async (e) => {
        e.preventDefault();
        setError('');
        const body = mode === 'login'
            ? { username: form.username, password: form.password }
            : form;
        const r = await api(`/api/auth/${mode}`, { method: 'POST', body });
        if (r.ok) setAuth(r.data);
        else setError(errorText(r));
    };

    return (
        <div>
            <ul className="nav nav-tabs mb-3">
                {['login', 'register'].map((m) => (
                    <li className="nav-item" key={m}>
                        <button className={`nav-link ${mode === m ? 'active' : ''}`} onClick={() => setMode(m)}>
                            {m === 'login' ? 'Log in' : 'Register'}
                        </button>
                    </li>
                ))}
            </ul>
            {error && <div className="alert alert-danger py-2">{error}</div>}
            <form onSubmit={submit}>
                <input className="form-control mb-2" placeholder="Username" value={form.username}
                       onChange={set('username')} required />
                <input className="form-control mb-2" type="password" placeholder="Password" value={form.password}
                       onChange={set('password')} required />
                {mode === 'register' && (
                    <>
                        <input className="form-control mb-2" placeholder="Name and surname" value={form.fullName}
                               onChange={set('fullName')} required />
                        <input className="form-control mb-2" placeholder="Phone number" value={form.phone}
                               onChange={set('phone')} required />
                    </>
                )}
                <button type="submit" className="btn btn-primary w-100">
                    {mode === 'login' ? 'Log in' : 'Create account'}
                </button>
            </form>
        </div>
    );
}
