import React, { useState, useEffect, useCallback } from 'react';
import { api, errorText } from '../api';

export default function AdminScreeningDashboard({ token, onChange }) {
    const [form, setForm] = useState({ filmTitle: '', startsAt: '', cinemaId: '' });
    const [cinemas, setCinemas] = useState([]);
    const [screenings, setScreenings] = useState([]);
    const [error, setError] = useState('');

    const load = useCallback(async () => {
        const r = await api('/api/screenings');
        if (r.ok) setScreenings(r.data);
    }, []);

    useEffect(() => {
        api('/api/cinemas').then((r) => r.ok && setCinemas(r.data));
        load();
    }, [load]);

    const create = async (e) => {
        e.preventDefault();
        setError('');
        const r = await api('/api/screenings', {
            method: 'POST', token,
            body: { ...form, cinemaId: Number(form.cinemaId) },
        });
        if (r.ok) {
            setForm({ filmTitle: '', startsAt: '', cinemaId: '' });
            load();
            onChange();
        } else {
            setError(errorText(r));
        }
    };

    const remove = async (id) => {
        if (!window.confirm('Delete this screening and all its bookings?')) return;
        const r = await api(`/api/screenings/${id}`, { method: 'DELETE', token });
        if (r.ok) { load(); onChange(); } else setError(errorText(r));
    };

    return (
        <div>
            {error && <div className="alert alert-danger py-2">{error}</div>}
            <form onSubmit={create} className="mb-4 p-3 border rounded bg-light">
                <h6 className="mb-3 text-muted">Schedule new film</h6>
                <input className="form-control form-control-sm mb-2" placeholder="Film title" value={form.filmTitle}
                       onChange={(e) => setForm({ ...form, filmTitle: e.target.value })} required />
                <input type="datetime-local" className="form-control form-control-sm mb-2" value={form.startsAt}
                       onChange={(e) => setForm({ ...form, startsAt: e.target.value })} required />
                <select className="form-select form-select-sm mb-3" value={form.cinemaId}
                        onChange={(e) => setForm({ ...form, cinemaId: e.target.value })} required>
                    <option value="">-- room --</option>
                    {cinemas.map((c) => (
                        <option key={c.id} value={c.id}>{c.name} ({c.rowsN} × {c.seatsM})</option>
                    ))}
                </select>
                <button type="submit" className="btn btn-sm btn-primary w-100">Create screening</button>
            </form>

            <h6 className="mb-3 text-muted">Screenings</h6>
            {screenings.length === 0 ? (
                <p className="small text-muted">No screenings yet.</p>
            ) : (
                <ul className="list-group">
                    {screenings.map((s) => (
                        <li key={s.id} className="list-group-item d-flex justify-content-between align-items-center small">
                            <div>
                                <strong>{s.filmTitle}</strong><br />
                                <span className="text-muted">
                                    {s.cinemaName} · {new Date(s.startsAt).toLocaleString()} · {s.freeSeats} free
                                </span>
                            </div>
                            <button onClick={() => remove(s.id)} className="btn btn-sm btn-danger">Delete</button>
                        </li>
                    ))}
                </ul>
            )}
        </div>
    );
}
