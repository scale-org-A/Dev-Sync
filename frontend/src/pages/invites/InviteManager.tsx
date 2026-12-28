import React, { useEffect, useState } from 'react';
import { useAppStore } from '../../store/appStore';
import api from '../../services/api';
import { Link2, Trash2, Copy, Check } from 'lucide-react';

interface Invite {
    id: string;
    token: string;
    expiresAt: string;
    status: string;
}

const InviteManager: React.FC = () => {
    const currentGroupId = useAppStore(state => state.currentGroupId);
    const [invites, setInvites] = useState<Invite[]>([]);
    const [loading, setLoading] = useState(false);
    const [copiedToken, setCopiedToken] = useState<string | null>(null);

    useEffect(() => {
        if (currentGroupId) {
            fetchInvites();
        }
    }, [currentGroupId]);

    const fetchInvites = async () => {
        setLoading(true);
        try {
            const { data } = await api.get(`/api/groups/${currentGroupId}/invites`);
            setInvites(data || []);
        } catch (error) {
            console.error('Failed to fetch invites', error);
            // Mocks
            setInvites([
                { id: '1', token: 'xyz123abc', expiresAt: new Date(Date.now() + 86400000).toISOString(), status: 'ACTIVE' },
                { id: '2', token: 'expired456', expiresAt: new Date(Date.now() - 86400000).toISOString(), status: 'EXPIRED' },
            ]);
        } finally {
            setLoading(false);
        }
    };

    const handleGenerate = async (e: React.FormEvent) => {
        e.preventDefault();
        const ttlHours = parseInt((e.target as any).ttlHours.value, 10);
        const maxUses = parseInt((e.target as any).maxUses.value, 10);
        try {
            const { data } = await api.post(`/api/groups/${currentGroupId}/invites`, {
                ttlHours,
                maxUses: isNaN(maxUses) ? -1 : maxUses,
            });
            setInvites([data, ...invites]);
        } catch (error) {
            console.error('Failed to generate invite', error);
        }
    };

    const handleRevoke = async (token: string) => {
        try {
            await api.delete(`/api/groups/${currentGroupId}/invites/${token}`);
            setInvites(invites.filter(i => i.token !== token));
        } catch (error) {
            console.error('Failed to revoke invite', error);
        }
    };

    const copyToClipboard = (token: string) => {
        const link = `${window.location.origin}/invite/${token}`;
        navigator.clipboard.writeText(link);
        setCopiedToken(token);
        setTimeout(() => setCopiedToken(null), 2000);
    };

    if (!currentGroupId) {
        return <div className="p-6 opacity-50">Please select a group first.</div>;
    }

    return (
        <div className="p-6 max-w-4xl mx-auto">
            <h1 className="text-2xl font-bold mb-6 flex items-center gap-2">
                <Link2 className="w-6 h-6 text-blue-400" />
                Invite Management
            </h1>

            <div className="bg-vscode-sidebar border border-vscode-border rounded-lg p-5 mb-8 shadow-sm">
                <h2 className="text-sm font-semibold mb-3">Generate New Invite Link</h2>
                <form onSubmit={handleGenerate} className="flex gap-4 items-end">
                    <div>
                        <label className="block text-xs opacity-70 mb-1">Expires In (Hours)</label>
                        <input
                            name="ttlHours" type="number" defaultValue={24} min={1} max={720}
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-1.5 text-sm focus:outline-none focus:border-vscode-inputBorder"
                        />
                    </div>
                    <div>
                        <label className="block text-xs opacity-70 mb-1">Max Uses (-1 for unlimited)</label>
                        <input
                            name="maxUses" type="number" defaultValue={-1} min={-1}
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-1.5 text-sm focus:outline-none focus:border-vscode-inputBorder"
                        />
                    </div>
                    <button
                        type="submit"
                        className="bg-vscode-buttonBg hover:bg-vscode-buttonHover text-white py-1.5 px-4 rounded text-sm font-medium transition-colors"
                    >
                        Generate Link
                    </button>
                </form>
            </div>

            <div className="bg-vscode-sidebar border border-vscode-border rounded-lg overflow-hidden shadow-sm">
                <div className="p-3 border-b border-vscode-border bg-vscode-bg bg-opacity-50">
                    <div className="text-sm font-medium">Active & Recent Invites</div>
                </div>
                <div className="divide-y divide-vscode-border">
                    {loading && invites.length === 0 && (
                        <div className="p-6 text-center opacity-50 text-sm">Loading invites...</div>
                    )}
                    {invites.length === 0 && !loading && (
                        <div className="p-6 text-center opacity-50 text-sm">No invites found.</div>
                    )}
                    {invites.map(invite => {
                        const isExpired = new Date(invite.expiresAt) < new Date() || invite.status === 'REVOKED';
                        return (
                            <div key={invite.id || invite.token} className={`p-4 flex items-center justify-between ${isExpired ? 'opacity-60 bg-vscode-bg' : 'hover:bg-vscode-bg transition-colors'}`}>
                                <div>
                                    <div className="flex items-center gap-3 mb-1">
                                        <span className="font-mono text-sm">{invite.token}</span>
                                        <span className={`text-[10px] px-1.5 py-0.5 rounded uppercase font-bold ${isExpired ? 'bg-vscode-error bg-opacity-20 text-vscode-error' : 'bg-vscode-success bg-opacity-20 text-vscode-success'
                                            }`}>
                                            {isExpired ? 'Expired' : 'Active'}
                                        </span>
                                    </div>
                                    <div className="text-xs opacity-70">
                                        Expires: {new Date(invite.expiresAt).toLocaleString()}
                                    </div>
                                </div>

                                <div className="flex items-center gap-2">
                                    {!isExpired && (
                                        <button
                                            onClick={() => copyToClipboard(invite.token)}
                                            className="p-1.5 bg-vscode-buttonBg bg-opacity-10 text-blue-400 hover:bg-opacity-30 rounded transition-colors"
                                            title="Copy Link"
                                        >
                                            {copiedToken === invite.token ? <Check className="w-4 h-4" /> : <Copy className="w-4 h-4" />}
                                        </button>
                                    )}
                                    <button
                                        onClick={() => handleRevoke(invite.token)}
                                        disabled={isExpired}
                                        className="p-1.5 text-vscode-error hover:bg-red-900 hover:bg-opacity-30 rounded transition-colors disabled:opacity-20"
                                        title="Revoke Invite"
                                    >
                                        <Trash2 className="w-4 h-4" />
                                    </button>
                                </div>
                            </div>
                        );
                    })}
                </div>
            </div>
        </div>
    );
};

export default InviteManager;
