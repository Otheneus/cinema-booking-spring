import React, { useState, useEffect, useCallback } from 'react';
import { api, errorText } from '../api';

// Seat grid for one screening. Click a free seat to book, your own seat to release.
export default function SeatMap({ token, refresh }) {
    const [screenings, setScreenings] = useState([]);
    const [screeningId, setScreeningId] = useState('');
    const [map, setMap] = useState(null); // { rowsN, seatsM, seats: [{row, seat, booked, mine}] }
    const [message, setMessage] = useState({ text: '', type: '' });

    useEffect(() => {
        api('/api/screenings').then((r) => setScreenings(r.ok ? r.data : []));
    }, [refresh]);

    const loadMap = useCallback(async (id) => {
        if (!id) { setMap(null); return; }
        const r = await api(`/api/screenings/${id}/seats`, { token });
        setMap(r.ok ? r.data : null);
    }, [token]);

    useEffect(() => { loadMap(screeningId); }, [screeningId, loadMap, refresh]);

    const seatAt = (y, x) => map.seats[(y - 1) * map.seatsM + (x - 1)];

    const clickSeat = async (s) => {
        setMessage({ text: '', type: '' });
        if (!token) { setMessage({ text: 'Log in to book seats.', type: 'warning' }); return; }
        if (s.booked && !s.mine) { setMessage({ text: 'That seat is taken.', type: 'danger' }); return; }

        const action = s.mine ? 'release' : 'book';
        const r = await api(`/api/screenings/${screeningId}/seats/${action}`, {
            method: 'POST', token, body: { row: s.row, seat: s.seat },
        });
        if (r.status === 409) {
            setMessage({ text: 'Someone else just booked that seat.', type: 'danger' });
        } else if (!r.ok) {
            setMessage({ text: errorText(r), type: 'danger' });
        }
        loadMap(screeningId);
    };

    const seatStyle = { width: 34, height: 34, padding: 0, fontSize: '.75rem' };

    return (
        <div>
            {message.text && <div className={`alert alert-${message.type} py-2`}>{message.text}</div>}

            <select className="form-select mb-3" value={screeningId} onChange={(e) => setScreeningId(e.target.value)}>
                <option value="">-- choose a screening --</option>
                {screenings.map((s) => (
                    <option key={s.id} value={s.id}>
                        {s.filmTitle} — {s.cinemaName} — {new Date(s.startsAt).toLocaleString()} ({s.freeSeats} free)
                    </option>
                ))}
            </select>

            {map && (
                <>
                    <div className="mb-2">
                        <span className="badge bg-light text-dark border me-1">Free</span>
                        <span className="badge bg-success me-1">Yours</span>
                        <span className="badge bg-secondary">Taken</span>
                    </div>
                    <div className="bg-dark text-white text-center py-1 mb-3 rounded">SCREEN</div>
                    <div style={{ overflowX: 'auto' }}>
                        <table style={{ borderCollapse: 'separate', borderSpacing: 4, margin: '0 auto' }}>
                            <tbody>
                                {Array.from({ length: map.rowsN }, (_, i) => i + 1).map((y) => (
                                    <tr key={y}>
                                        <td className="text-muted pe-2" style={{ fontSize: '.75rem' }}>R{y}</td>
                                        {Array.from({ length: map.seatsM }, (_, j) => j + 1).map((x) => {
                                            const s = seatAt(y, x);
                                            const cls = s.mine ? 'btn-success' : s.booked ? 'btn-secondary' : 'btn-outline-secondary';
                                            return (
                                                <td key={x}>
                                                    <button type="button" className={`btn btn-sm ${cls}`} style={seatStyle}
                                                            title={`Row ${y}, seat ${x}`} onClick={() => clickSeat(s)}>
                                                        {x}
                                                    </button>
                                                </td>
                                            );
                                        })}
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </>
            )}
        </div>
    );
}
