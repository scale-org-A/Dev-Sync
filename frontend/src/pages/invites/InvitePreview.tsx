import React, { useEffect, useState } from 'react';
import { useParams, useNavigate, useLocation } from 'react-router-dom';
import api from '../../services/api';
import { Users, Clock, AlertCircle, CheckCircle2 } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';

const InvitePreview: React.FC = () => {
    const { token } = useParams<{ token: string }>();
    const [invite, setInvite] = useState<any>(null);
    const [error, setError] = useState('');
    const [joining, setJoining] = useState(false);
    const [success, setSuccess] = useState(false);
    const [loading, setLoading] = useState(true);
    const navigate = useNavigate();
    const location = useLocation();
    const isAuthenticated = useAuthStore(state => state.isAuthenticated());

    useEffect(() => {
        const fetchInvite = async () => {
            try {
                const { data } = await api.get(`/api/invite/${token}`);
                setInvite(data);
            } catch (err: any) {
                setError(err.response?.data?.message || 'Invalid or expired invite link.');
            } finally {
                setLoading(false);
            }
        };
        fetchInvite();
    }, [token]);

    const handleJoinClick = async () => {
        if (!isAuthenticated) {
            // Redirect to login with ?next= param
            navigate(`/login?next=${encodeURIComponent(location.pathname)}`);
            return;
        }

        setJoining(true);
        setError('');
        try {
            await api.post(`/api/invite/${token}/join`);
            setSuccess(true);
            setTimeout(() => {
                navigate('/dashboard');
            }, 3000);
        } catch (err: any) {
            setError(err.response?.data?.message || 'Failed to join group.');
        } finally {
            setJoining(false);
        }
    };

    if (loading) {
        return (
            <div className="flex h-screen items-center justify-center bg-vscode-bg text-vscode-fg">
                <div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-blue-400"></div>
            </div>
        );
    }

    return (
        <div className="flex h-screen items-center justify-center bg-vscode-bg text-vscode-fg p-4">
            <div className="w-full max-w-md p-8 border border-vscode-border rounded-lg bg-vscode-sidebar shadow-2xl text-center">
                <Users className="w-16 h-16 text-blue-400 mx-auto mb-6" />

                {error && !success && (
                    <div className="mb-6 p-4 bg-red-900 bg-opacity-20 border border-vscode-error rounded text-left flex items-start gap-3 text-vscode-error">
                        <AlertCircle className="w-5 h-5 shrink-0 mt-0.5" />
                        <div>
                            <h3 className="font-semibold text-sm">Failed to connect</h3>
                            <p className="text-xs opacity-80 mt-1">{error}</p>
                        </div>
                    </div>
                )}

                {success && (
                    <div className="mb-6 p-4 bg-green-900 bg-opacity-20 border border-vscode-success rounded text-left flex items-start gap-3 text-vscode-success">
                        <CheckCircle2 className="w-5 h-5 shrink-0 mt-0.5" />
                        <div>
                            <h3 className="font-semibold text-sm">Join Request Submitted</h3>
                            <p className="text-xs opacity-80 mt-1">
                                Your request is now pending approval by the Team Lead. Redirecting to dashboard...
                            </p>
                        </div>
                    </div>
                )}

                {!invite && loading === false ? (
                    <div>
                        <h2 className="text-xl font-bold mb-2">Invite Not Found</h2>
                        <p className="text-sm opacity-70 mb-6 font-mono text-center">token: {token}</p>
                        <button onClick={() => navigate('/login')} className="text-blue-400 hover:underline text-sm">Return to Login</button>
                    </div>
                ) : invite ? (
                    <div>
                        <h2 className="text-2xl font-bold mb-2">You've been invited!</h2>
                        <p className="text-sm opacity-80 mb-6">
                            Join <span className="font-semibold text-white text-base">"{invite.groupName}"</span> on DevSync.
                        </p>

                        <div className="bg-vscode-inputBg border border-vscode-border rounded p-4 mb-6 text-left space-y-3">
                            <div className="flex items-center gap-2 text-sm">
                                <span className="opacity-60 w-24">Workspace:</span>
                                <span className="font-medium truncate">{invite.groupName}</span>
                            </div>
                            <div className="flex items-center gap-2 text-sm">
                                <span className="opacity-60 w-24">Expires:</span>
                                <span className="font-medium truncate flex items-center gap-1">
                                    <Clock className="w-3.5 h-3.5" />
                                    {new Date(invite.expiresAt).toLocaleString()}
                                </span>
                            </div>
                        </div>

                        {!success && (
                            <button
                                onClick={handleJoinClick}
                                disabled={joining}
                                className="w-full bg-blue-600 hover:bg-blue-700 disabled:opacity-50 text-white py-2.5 px-4 rounded font-medium transition-colors shadow-lg shadow-blue-900/20"
                            >
                                {joining ? 'Processing...' : (isAuthenticated ? 'Accept Invite & Join' : 'Sign in to Join')}
                            </button>
                        )}

                        {!isAuthenticated && !success && (
                            <p className="mt-4 text-xs opacity-60 text-center">
                                You must be signed in to accept this invite.
                            </p>
                        )}
                    </div>
                ) : null}
            </div>
        </div>
    );
};

export default InvitePreview;
