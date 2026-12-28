import React, { useState } from 'react';
import { Link2, AlertCircle, CheckCircle2 } from 'lucide-react';
import api from '../../services/api';

const JoinWithLink: React.FC = () => {
    const [inviteUrl, setInviteUrl] = useState('');
    const [status, setStatus] = useState<'idle' | 'loading' | 'success' | 'error'>('idle');
    const [message, setMessage] = useState('');

    const handleJoin = async (e: React.FormEvent) => {
        e.preventDefault();

        if (!inviteUrl.trim()) return;

        // Extract token from URL or use as raw token
        let token = inviteUrl.trim();
        try {
            if (token.includes('/invite/')) {
                const url = new URL(token);
                token = url.pathname.split('/invite/')[1] || token;
            }
        } catch (e) {
            // Not a valid URL, treat as raw token
        }

        if (!token) {
            setStatus('error');
            setMessage('Invalid invite link or token.');
            return;
        }

        setStatus('loading');
        try {
            // Optional: Preview first to verify, then join. Or just join directly.
            await api.post(`/api/invite/${token}/join`);
            setStatus('success');
            setMessage('Join request submitted. Awaiting Team Lead approval.');
            setInviteUrl(''); // Clear input
        } catch (err: any) {
            setStatus('error');
            setMessage(err.response?.data?.message || 'Failed to join group.');
        }
    };

    return (
        <div className="bg-vscode-sidebar border border-vscode-border rounded-lg p-5">
            <h2 className="text-lg font-semibold mb-3 border-b border-vscode-border pb-2 flex items-center gap-2">
                <Link2 className="w-5 h-5 text-blue-400" />
                Join a Workspace
            </h2>
            <p className="text-sm opacity-70 mb-4">
                Have an invite link? Paste it below to request access.
            </p>

            <form onSubmit={handleJoin} className="flex gap-3">
                <input
                    type="text"
                    placeholder="e.g. http://localhost:5173/invite/xyz123..."
                    value={inviteUrl}
                    onChange={(e) => setInviteUrl(e.target.value)}
                    className="flex-1 bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-sm focus:outline-none focus:border-vscode-inputBorder"
                />
                <button
                    type="submit"
                    disabled={status === 'loading'}
                    className="bg-vscode-buttonBg hover:bg-vscode-buttonHover text-white py-2 px-4 rounded text-sm font-medium transition-colors disabled:opacity-50"
                >
                    {status === 'loading' ? 'Joining...' : 'Request Join'}
                </button>
            </form>

            {status === 'success' && (
                <div className="mt-3 text-sm text-vscode-success flex items-start gap-2 bg-green-900 bg-opacity-20 p-2 rounded">
                    <CheckCircle2 className="w-4 h-4 mt-0.5 shrink-0" />
                    <span>{message}</span>
                </div>
            )}

            {status === 'error' && (
                <div className="mt-3 text-sm text-vscode-error flex items-start gap-2 bg-red-900 bg-opacity-20 p-2 rounded">
                    <AlertCircle className="w-4 h-4 mt-0.5 shrink-0" />
                    <span>{message}</span>
                </div>
            )}
        </div>
    );
};

export default JoinWithLink;
