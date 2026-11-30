// Concurrent-booking check against a running server (local, Docker or deployed).
//   node scripts/race.mjs [baseUrl] [parallel]
// env: ADMIN_USER (default admin), ADMIN_PASSWORD (default admin123)
// Registers N users, then all N POST /book for the same seat at once.
// Passes only if exactly one gets 201 and the rest get 409.

const base = (process.argv[2] || 'http://localhost:8080').replace(/\/$/, '');
const N = Number(process.argv[3] || 100);
const admin = { username: process.env.ADMIN_USER || 'admin', password: process.env.ADMIN_PASSWORD || 'admin123' };

async function call(method, path, body, token) {
    const headers = { 'Content-Type': 'application/json' };
    if (token) headers.Authorization = `Bearer ${token}`;
    const res = await fetch(base + path, { method, headers, body: body && JSON.stringify(body) });
    const text = await res.text();
    return { status: res.status, data: text ? JSON.parse(text) : null };
}

const login = await call('POST', '/api/auth/login', admin);
if (login.status !== 200) throw new Error(`admin login failed: ${login.status}`);

const screening = await call('POST', '/api/screenings',
    { filmTitle: `Race ${new Date().toISOString()}`, startsAt: '2030-01-01T20:00:00', cinemaId: 1 }, login.data.token);
if (screening.status !== 201) throw new Error(`create screening failed: ${screening.status}`);
const id = screening.data.id;

// register users, 10 at a time
const tokens = [];
const run = Date.now().toString(36);
for (let i = 0; i < N; i += 10) {
    const batch = await Promise.all(Array.from({ length: Math.min(10, N - i) }, (_, j) =>
        call('POST', '/api/auth/register',
            { username: `race-${run}-${i + j}`, password: 'secret123', fullName: 'Racer', phone: '0' })));
    for (const r of batch) {
        if (r.status !== 201) throw new Error(`register failed: ${r.status}`);
        tokens.push(r.data.token);
    }
    console.log(`registered ${tokens.length}/${N} users`); // slow on small servers (bcrypt)
}

console.log(`screening ${id}: firing ${N} parallel bookings for row 1, seat 1 at ${base}`);
const t0 = performance.now();
const results = await Promise.all(tokens.map((t) => call('POST', `/api/screenings/${id}/seats/book`, { row: 1, seat: 1 }, t)));
const ms = (performance.now() - t0).toFixed(0);

const byStatus = {};
const byReason = {};
for (const r of results) {
    byStatus[r.status] = (byStatus[r.status] || 0) + 1;
    if (r.status === 409) byReason[r.data.reason] = (byReason[r.data.reason] || 0) + 1;
}
const map = await call('GET', `/api/screenings/${id}/seats`);
const seat = map.data.seats[0];

console.log(`done in ${ms} ms`);
console.log('status codes :', byStatus);
console.log('409 reasons  :', byReason);
console.log('seat 1-1     :', seat.booked ? 'booked' : 'FREE');

const ok = byStatus[201] === 1 && byStatus[409] === N - 1 && seat.booked;
console.log(ok ? `PASS: exactly 1 of ${N} requests booked the seat` : 'FAIL');

await call('DELETE', `/api/screenings/${id}`, undefined, login.data.token); // clean up
process.exit(ok ? 0 : 1);
