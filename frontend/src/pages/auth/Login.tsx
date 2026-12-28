import React, { useState } from 'react';
import { useNavigate, Link, useLocation } from 'react-router-dom';
import { useAuthStore } from '../../store/authStore';
import api from '../../services/api';

const Login: React.FC = () => {
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);
    const navigate = useNavigate();
    const location = useLocation();
    const setTokens = useAuthStore(state => state.setTokens);
    const setUser = useAuthStore(state => state.setUser);

    const handleLogin = async (e: React.FormEvent) => {
        e.preventDefault();
        setError('');
        setLoading(true);

        try {
            const { data } = await api.post('/api/auth/login', { email, password });
            setTokens(data.accessToken, data.refreshToken);
            if (data.user) {
                setUser(data.user);
            }

            // Handle auto-join from invite link
            const params = new URLSearchParams(location.search);
            const next = params.get('next');
            if (next && next.startsWith('/invite/')) {
                const token = next.split('/invite/')[1];
                if (token) {
                    try {
                        await api.post(`/api/invite/${token}/join`);
                        navigate('/dashboard');
                        return;
                    } catch (joinErr) {
                        console.error('Auto-join failed', joinErr);
                    }
                }
            }

            // For now, redirect to dashboard
            navigate('/dashboard');
        } catch (err: any) {
            setError(err.response?.data?.message || 'Login failed. Please check your credentials.');
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="flex h-screen items-center justify-center bg-vscode-bg text-vscode-fg">
            <div className="w-full max-w-md p-8 border border-vscode-border rounded-lg bg-vscode-sidebar shadow-lg">
                <div className="mb-6 text-center">
                    <h2 className="text-2xl font-bold">Sign In to DevSync</h2>
                    <p className="text-vscode-fg opacity-70 mt-2 text-sm">Verify your identity to connect to your workspace</p>
                </div>

                {error && (
                    <div className="mb-4 text-sm text-vscode-error bg-red-900 bg-opacity-20 p-3 rounded">
                        {error}
                    </div>
                )}

                <form onSubmit={handleLogin} className="space-y-4">
                    <div>
                        <label className="block text-sm font-medium mb-1" htmlFor="email">Email</label>
                        <input
                            id="email"
                            type="email"
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-vscode-inputFg focus:outline-none focus:border-vscode-inputBorder transition-colors"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            required
                        />
                    </div>
                    <div>
                        <label className="block text-sm font-medium mb-1" htmlFor="password">Password</label>
                        <input
                            id="password"
                            type="password"
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-vscode-inputFg focus:outline-none focus:border-vscode-inputBorder transition-colors"
                            value={password}
                            onChange={(e) => setPassword(e.target.value)}
                            required
                        />
                    </div>
                    <button
                        type="submit"
                        disabled={loading}
                        className="w-full bg-vscode-buttonBg hover:bg-vscode-buttonHover text-vscode-buttonFg font-medium py-2 px-4 rounded transition-colors disabled:opacity-50"
                    >
                        {loading ? 'Signing In...' : 'Sign In'}
                    </button>
                </form>

                <div className="mt-6 text-center text-sm">
                    Don't have an account? <Link to="/register" className="text-blue-400 hover:text-blue-300">Create one</Link>
                </div>
            </div>
        </div>
    );
};

export default Login;
