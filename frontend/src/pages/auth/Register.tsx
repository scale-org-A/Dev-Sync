import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import api from '../../services/api';
import { useAuthStore } from '../../store/authStore';

const Register: React.FC = () => {
    const [username, setUsername] = useState('');
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [role, setRole] = useState('MEMBER'); // Default role
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);
    const navigate = useNavigate();
    const setTokens = useAuthStore(state => state.setTokens);
    const setUser = useAuthStore(state => state.setUser);

    const handleRegister = async (e: React.FormEvent) => {
        e.preventDefault();
        setError('');
        setLoading(true);

        try {
            const { data } = await api.post('/api/auth/register', { username, email, password, role });
            // Auto-login and redirect to dashboard after successful registration
            if (data.accessToken && data.refreshToken) {
                setTokens(data.accessToken, data.refreshToken);
                if (data.user) {
                    setUser(data.user);
                }
                navigate('/dashboard');
            } else {
                navigate('/login');
            }
        } catch (err: any) {
            setError(err.response?.data?.message || 'Registration failed. Please try again.');
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="flex h-screen items-center justify-center bg-vscode-bg text-vscode-fg overflow-y-auto py-10">
            <div className="w-full max-w-md p-8 border border-vscode-border rounded-lg bg-vscode-sidebar shadow-lg">
                <div className="mb-6 text-center">
                    <h2 className="text-2xl font-bold">Join DevSync</h2>
                    <p className="text-vscode-fg opacity-70 mt-2 text-sm">Create an account to start collaborating</p>
                </div>

                {error && (
                    <div className="mb-4 text-sm text-vscode-error bg-red-900 bg-opacity-20 p-3 rounded">
                        {error}
                    </div>
                )}

                <form onSubmit={handleRegister} className="space-y-4">
                    <div>
                        <label className="block text-sm font-medium mb-1" htmlFor="username">Username</label>
                        <input
                            id="username"
                            type="text"
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-vscode-inputFg focus:outline-none focus:border-vscode-inputBorder"
                            value={username}
                            onChange={(e) => setUsername(e.target.value)}
                            required
                        />
                    </div>
                    <div>
                        <label className="block text-sm font-medium mb-1" htmlFor="email">Email</label>
                        <input
                            id="email"
                            type="email"
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-vscode-inputFg focus:outline-none focus:border-vscode-inputBorder"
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
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-vscode-inputFg focus:outline-none focus:border-vscode-inputBorder"
                            value={password}
                            onChange={(e) => setPassword(e.target.value)}
                            required
                        />
                    </div>
                    <div>
                        <label className="block text-sm font-medium mb-1" htmlFor="role">Role</label>
                        <select
                            id="role"
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-vscode-inputFg focus:outline-none focus:border-vscode-inputBorder"
                            value={role}
                            onChange={(e) => setRole(e.target.value)}
                        >
                            <option value="MEMBER">Team Member</option>
                            <option value="TEAM_LEAD">Team Lead</option>
                        </select>
                    </div>
                    <button
                        type="submit"
                        disabled={loading}
                        className="w-full bg-vscode-buttonBg hover:bg-vscode-buttonHover text-vscode-buttonFg font-medium py-2 px-4 rounded mt-4 transition-colors disabled:opacity-50"
                    >
                        {loading ? 'Creating Account...' : 'Create Account'}
                    </button>
                </form>

                <div className="mt-6 text-center text-sm">
                    Already have an account? <Link to="/login" className="text-blue-400 hover:text-blue-300">Sign in</Link>
                </div>
            </div>
        </div>
    );
};

export default Register;
