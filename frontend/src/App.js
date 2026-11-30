import React, { useState } from 'react';
import AuthPanel from './components/AuthPanel';
import EditProfile from './components/EditProfile';
import AdminScreeningDashboard from './components/AdminScreeningDashboard';
import SeatMap from './components/SeatMap';
import { loadAuth, saveAuth } from './api';

function App() {
    const [auth, setAuthState] = useState(loadAuth()); // { token, user }
    const [refresh, setRefresh] = useState(0); // bump to reload screening lists

    const setAuth = (a) => {
        saveAuth(a);
        setAuthState(a);
    };
    const isAdmin = auth?.user?.role === 'ADMIN';

    return (
        <div className="bg-light min-vh-100 pb-5">
            <nav className="navbar navbar-dark bg-dark mb-5 shadow-sm">
                <div className="container">
                    <span className="navbar-brand mb-0 h1 fs-2">🎬 Cinema Booking</span>
                    {auth && (
                        <div className="text-white">
                            <span className="me-3">
                                {auth.user.username}
                                {isAdmin && <span className="badge bg-danger ms-2">admin</span>}
                            </span>
                            <button className="btn btn-sm btn-outline-light" onClick={() => setAuth(null)}>
                                Log out
                            </button>
                        </div>
                    )}
                    <a className="btn btn-sm btn-outline-info ms-2" href="/swagger-ui.html">API docs</a>
                </div>
            </nav>

            <div className="container">
                <div className="row g-4">
                    <div className="col-lg-6">
                        <div className="card shadow border-0">
                            <div className="card-header bg-primary text-white py-3">
                                <h5 className="mb-0">{auth ? 'My Profile' : 'Log in / Register'}</h5>
                            </div>
                            <div className="card-body p-4">
                                {auth
                                    ? <EditProfile auth={auth} setAuth={setAuth} />
                                    : <AuthPanel setAuth={setAuth} />}
                            </div>
                        </div>
                    </div>

                    {isAdmin && (
                        <div className="col-lg-6">
                            <div className="card shadow border-0 h-100">
                                <div className="card-header bg-danger text-white py-3">
                                    <h5 className="mb-0">Administrator Portal</h5>
                                </div>
                                <div className="card-body p-4">
                                    <AdminScreeningDashboard token={auth.token} onChange={() => setRefresh((x) => x + 1)} />
                                </div>
                            </div>
                        </div>
                    )}

                    <div className="col-12">
                        <div className="card shadow border-0">
                            <div className="card-header bg-dark text-white py-3">
                                <h5 className="mb-0">Book Seats</h5>
                            </div>
                            <div className="card-body p-4">
                                <SeatMap token={auth?.token} refresh={refresh} />
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
}

export default App;
