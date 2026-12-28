import React, { useEffect, useState, useCallback } from 'react';
import { useAppStore } from '../../store/appStore';
import api from '../../services/api';
import { Users, Plus, Check, X, Link2, Copy, Trash2 } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';

// ─── Types ───────────────────────────────────────────────────────────────────

interface Group {
    id: string;
    name: string;
    description: string;
    createdById: string;
    memberCount: number;
}

interface Member {
    id: string;
    userId: string;
    username: string;
    approvalStatus: 'PENDING' | 'APPROVED' | 'REJECTED';
    joinedAt: string;
}

interface Invite {
    token: string;
    inviteUrl: string;
    groupId: string;
    groupName: string;
    expiresAt: string;
    maxUses: number;
    usedCount: number;
    valid: boolean;
}

type MemberFilter = 'PENDING' | 'APPROVED' | 'REJECTED';
type DetailTab = 'members' | 'invites';

// ─── Status badge helper ──────────────────────────────────────────────────────

const StatusBadge: React.FC<{ status: string }> = ({ status }) => {
    const styles: Record<string, string> = {
        PENDING: 'bg-yellow-500/20 text-yellow-400',
        APPROVED: 'bg-green-500/20 text-green-400',
        REJECTED: 'bg-red-500/20 text-red-400',
    };
    return (
        <span className={`text-[10px] font-bold uppercase px-1.5 py-0.5 rounded ${styles[status] ?? 'bg-gray-500/20 text-gray-400'}`}>
            {status}
        </span>
    );
};

// ─── Main component ───────────────────────────────────────────────────────────

const GroupsManager: React.FC = () => {
    const [groups, setGroups] = useState<Group[]>([]);
    const [members, setMembers] = useState<Member[]>([]);
    const [invites, setInvites] = useState<Invite[]>([]);
    const [loading, setLoading] = useState(false);
    const [createError, setCreateError] = useState('');
    const [memberFilter, setMemberFilter] = useState<MemberFilter>('PENDING');
    const [activeTab, setActiveTab] = useState<DetailTab>('members');
    const [copiedToken, setCopiedToken] = useState<string | null>(null);
    const [actionLoading, setActionLoading] = useState<string | null>(null);

    const currentGroupId = useAppStore(state => state.currentGroupId);
    const setCurrentGroupId = useAppStore(state => state.setCurrentGroupId);
    const user = useAuthStore(state => state.user);
    const isLead = user?.role === 'TEAM_LEAD';

    // ── Data fetching ─────────────────────────────────────────────────────────

    const fetchGroups = useCallback(async () => {
        setLoading(true);
        try {
            const { data } = await api.get('/api/groups');
            const list: Group[] = data.content || data;
            setGroups(list);
            if (!currentGroupId && list.length > 0) {
                setCurrentGroupId(list[0].id);
            }
        } catch (err) {
            console.error('Failed to fetch groups', err);
        } finally {
            setLoading(false);
        }
    }, [currentGroupId, setCurrentGroupId]);

    const fetchMembers = useCallback(async (groupId: string, status: MemberFilter) => {
        try {
            const { data } = await api.get(`/api/groups/${groupId}/members`, {
                params: { status },
            });
            setMembers(data.content || data);
        } catch (err) {
            console.error('Failed to fetch members', err);
        }
    }, []);

    const fetchInvites = useCallback(async (groupId: string) => {
        try {
            const { data } = await api.get(`/api/groups/${groupId}/invites`);
            setInvites(data || []);
        } catch (err) {
            console.error('Failed to fetch invites', err);
        }
    }, []);

    useEffect(() => { fetchGroups(); }, []);

    useEffect(() => {
        if (!currentGroupId) return;
        setMembers([]);
        setInvites([]);
        fetchMembers(currentGroupId, memberFilter);
        if (isLead) fetchInvites(currentGroupId);
    }, [currentGroupId]);

    useEffect(() => {
        if (currentGroupId) fetchMembers(currentGroupId, memberFilter);
    }, [memberFilter]);

    // ── Group creation ────────────────────────────────────────────────────────

    const handleCreateGroup = async (e: React.FormEvent) => {
        e.preventDefault();
        setCreateError('');
        const name = (e.target as any).groupName.value;
        const desc = (e.target as any).groupDesc.value;
        const repoUrl = (e.target as any).repoUrl.value;
        try {
            const payload: any = { name, description: desc };
            if (repoUrl) payload.repositoryUrl = repoUrl;

            const { data } = await api.post('/api/groups', payload);
            setGroups(prev => [...prev, data]);
            setCurrentGroupId(data.id);
            (e.target as HTMLFormElement).reset();
        } catch (err: any) {
            setCreateError(
                err.response?.status === 403
                    ? 'Only TEAM_LEAD users can create groups.'
                    : err.response?.data?.message || 'Failed to create group.'
            );
        }
    };

    // ── Member approval / rejection ───────────────────────────────────────────

    const updateMemberStatus = async (userId: string, status: 'APPROVED' | 'REJECTED') => {
        if (!currentGroupId) return;
        setActionLoading(userId);
        try {
            await api.put(`/api/groups/${currentGroupId}/members/${userId}/status`, { status });
            // Optimistically remove from current list if filter no longer matches
            setMembers(prev => prev.filter(m => m.userId !== userId));
        } catch (err) {
            console.error('Failed to update member status', err);
        } finally {
            setActionLoading(null);
        }
    };

    // ── Invite generation ─────────────────────────────────────────────────────

    const handleGenerateInvite = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!currentGroupId) return;
        const ttlHours = parseInt((e.target as any).ttlHours.value, 10);
        const maxUsesRaw = (e.target as any).maxUses.value;
        const maxUses = maxUsesRaw === '' || maxUsesRaw === '0' ? -1 : parseInt(maxUsesRaw, 10);
        try {
            const { data } = await api.post(`/api/groups/${currentGroupId}/invites`, { ttlHours, maxUses });
            setInvites(prev => [data, ...prev]);
            (e.target as HTMLFormElement).reset();
        } catch (err) {
            console.error('Failed to generate invite', err);
        }
    };

    const handleRevokeInvite = async (token: string) => {
        if (!currentGroupId) return;
        try {
            await api.delete(`/api/groups/${currentGroupId}/invites/${token}`);
            setInvites(prev => prev.filter(i => i.token !== token));
        } catch (err) {
            console.error('Failed to revoke invite', err);
        }
    };

    const copyInviteLink = (token: string) => {
        const link = `${window.location.origin}/invite/${token}`;
        navigator.clipboard.writeText(link);
        setCopiedToken(token);
        setTimeout(() => setCopiedToken(null), 2000);
    };

    // ── Render ────────────────────────────────────────────────────────────────

    const currentGroup = groups.find(g => g.id === currentGroupId);

    return (
        <div className="p-6 h-full">
            <h1 className="text-2xl font-bold mb-6 flex items-center gap-2">
                <Users className="w-6 h-6" />
                Group Management
            </h1>

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                {/* ── Left: group list ─────────────────────────────────── */}
                <div className="flex flex-col gap-6 lg:col-span-1">
                    <div className="border border-vscode-border rounded-lg bg-vscode-sidebar p-4 h-fit">
                        <h2 className="text-lg font-semibold mb-4 border-b border-vscode-border pb-2">Your Groups</h2>

                        {loading && <p className="text-sm opacity-50 mb-4">Loading groups…</p>}

                        <ul className="space-y-2 mb-6">
                            {groups.length === 0 && !loading && (
                                <p className="text-sm opacity-60">No groups found.</p>
                            )}
                            {groups.map(g => (
                                <li
                                    key={g.id}
                                    onClick={() => setCurrentGroupId(g.id)}
                                    className={`p-3 rounded-md cursor-pointer transition-colors ${currentGroupId === g.id
                                        ? 'bg-vscode-active text-white'
                                        : 'bg-vscode-bg hover:bg-vscode-hover hover:text-white'
                                        }`}
                                >
                                    <div className="font-medium">{g.name}</div>
                                    <div className="text-xs opacity-70 truncate">{g.description}</div>
                                    {g.memberCount > 0 && (
                                        <div className="text-xs opacity-50 mt-0.5">{g.memberCount} member{g.memberCount !== 1 ? 's' : ''}</div>
                                    )}
                                </li>
                            ))}
                        </ul>

                        {/* Create group form — TEAM_LEAD only */}
                        {isLead ? (
                            <div className="border-t border-vscode-border pt-4">
                                <h3 className="font-medium text-sm mb-2 flex items-center gap-1">
                                    <Plus className="w-4 h-4" /> Create New Group
                                </h3>
                                {createError && (
                                    <div className="mb-3 text-xs text-red-400 bg-red-900/20 p-2 rounded">
                                        {createError}
                                    </div>
                                )}
                                <form onSubmit={handleCreateGroup} className="space-y-2">
                                    <input
                                        name="groupName"
                                        placeholder="Group Name"
                                        required
                                        className="w-full bg-vscode-inputBg border border-vscode-border rounded px-2 py-1 text-sm focus:outline-none focus:border-vscode-inputBorder"
                                    />
                                    <input
                                        name="groupDesc"
                                        placeholder="Description (optional)"
                                        className="w-full bg-vscode-inputBg border border-vscode-border rounded px-2 py-1 text-sm focus:outline-none focus:border-vscode-inputBorder"
                                    />
                                    <input
                                        name="repoUrl"
                                        type="url"
                                        placeholder="Git Repository URL (optional)"
                                        className="w-full bg-vscode-inputBg border border-vscode-border rounded px-2 py-1 text-sm focus:outline-none focus:border-vscode-inputBorder"
                                    />
                                    <button
                                        type="submit"
                                        className="w-full bg-vscode-buttonBg hover:bg-vscode-buttonHover text-vscode-buttonFg py-1 rounded text-sm transition-colors mt-2"
                                    >
                                        Create Group
                                    </button>
                                </form>
                            </div>
                        ) : null}
                    </div>

                </div>

                {/* ── Right: group detail ──────────────────────────────── */}
                <div className="lg:col-span-2 border border-vscode-border rounded-lg bg-vscode-sidebar">
                    {!currentGroup ? (
                        <div className="flex h-64 items-center justify-center opacity-40 text-sm">
                            Select a group to view details
                        </div>
                    ) : (
                        <>
                            {/* Header */}
                            <div className="px-5 pt-5 pb-0">
                                <h2 className="text-lg font-semibold">{currentGroup.name}</h2>
                                {currentGroup.description && (
                                    <p className="text-sm opacity-60 mt-0.5">{currentGroup.description}</p>
                                )}
                            </div>

                            {/* Tabs */}
                            <div className="flex gap-0 border-b border-vscode-border mt-4 px-5">
                                {(['members', 'invites'] as DetailTab[]).map(tab => (
                                    (tab === 'invites' && !isLead) ? null : (
                                        <button
                                            key={tab}
                                            onClick={() => setActiveTab(tab)}
                                            className={`px-4 py-2 text-sm font-medium capitalize transition-colors border-b-2 -mb-px ${activeTab === tab
                                                ? 'border-blue-400 text-blue-400'
                                                : 'border-transparent opacity-60 hover:opacity-100'
                                                }`}
                                        >
                                            {tab === 'invites' ? (
                                                <span className="flex items-center gap-1.5"><Link2 className="w-3.5 h-3.5" />Invite Links</span>
                                            ) : (
                                                <span className="flex items-center gap-1.5"><Users className="w-3.5 h-3.5" />Members</span>
                                            )}
                                        </button>
                                    )
                                ))}
                            </div>

                            <div className="p-5">
                                {/* ── MEMBERS TAB ── */}
                                {activeTab === 'members' && (
                                    <div>
                                        {/* Filter buttons */}
                                        <div className="flex items-center gap-2 mb-4">
                                            <span className="text-xs opacity-50">Filter:</span>
                                            {(['PENDING', 'APPROVED', 'REJECTED'] as MemberFilter[]).map(f => (
                                                <button
                                                    key={f}
                                                    onClick={() => setMemberFilter(f)}
                                                    className={`text-xs px-2.5 py-1 rounded-full border transition-colors ${memberFilter === f
                                                        ? 'bg-vscode-buttonBg border-vscode-buttonBg text-white'
                                                        : 'border-vscode-border opacity-60 hover:opacity-100'
                                                        }`}
                                                >
                                                    {f}
                                                </button>
                                            ))}
                                        </div>

                                        {members.length === 0 ? (
                                            <p className="text-sm opacity-50 py-4 text-center">
                                                No {memberFilter.toLowerCase()} members.
                                            </p>
                                        ) : (
                                            <div className="space-y-2">
                                                {members.map(m => (
                                                    <div
                                                        key={m.id}
                                                        className="flex items-center justify-between p-3 bg-vscode-bg rounded-lg border border-vscode-border"
                                                    >
                                                        <div>
                                                            <div className="font-medium text-sm">
                                                                {m.username || m.userId}
                                                            </div>
                                                            <div className="flex items-center gap-2 mt-1">
                                                                <StatusBadge status={m.approvalStatus} />
                                                                {m.joinedAt && (
                                                                    <span className="text-[10px] opacity-40">
                                                                        joined {new Date(m.joinedAt).toLocaleDateString()}
                                                                    </span>
                                                                )}
                                                            </div>
                                                        </div>

                                                        {/* Approve / Reject — TEAM_LEAD only, only shown for PENDING */}
                                                        {isLead && m.approvalStatus === 'PENDING' && (
                                                            <div className="flex gap-2">
                                                                <button
                                                                    title="Approve"
                                                                    disabled={actionLoading === m.userId}
                                                                    onClick={() => updateMemberStatus(m.userId, 'APPROVED')}
                                                                    className="p-1.5 rounded bg-green-500/10 text-green-400 hover:bg-green-500/25 transition-colors disabled:opacity-30"
                                                                >
                                                                    <Check className="w-4 h-4" />
                                                                </button>
                                                                <button
                                                                    title="Reject"
                                                                    disabled={actionLoading === m.userId}
                                                                    onClick={() => updateMemberStatus(m.userId, 'REJECTED')}
                                                                    className="p-1.5 rounded bg-red-500/10 text-red-400 hover:bg-red-500/25 transition-colors disabled:opacity-30"
                                                                >
                                                                    <X className="w-4 h-4" />
                                                                </button>
                                                            </div>
                                                        )}
                                                    </div>
                                                ))}
                                            </div>
                                        )}
                                    </div>
                                )}

                                {/* ── INVITE LINKS TAB (TEAM_LEAD only) ── */}
                                {activeTab === 'invites' && isLead && (
                                    <div>
                                        {/* Generate form */}
                                        <form
                                            onSubmit={handleGenerateInvite}
                                            className="bg-vscode-bg border border-vscode-border rounded-lg p-4 mb-5"
                                        >
                                            <h3 className="text-sm font-semibold mb-3">Generate New Invite Link</h3>
                                            <div className="flex flex-wrap gap-3 items-end">
                                                <div>
                                                    <label className="block text-xs opacity-60 mb-1">Expires In (hours)</label>
                                                    <input
                                                        name="ttlHours"
                                                        type="number"
                                                        defaultValue={48}
                                                        min={1}
                                                        max={720}
                                                        className="bg-vscode-inputBg border border-vscode-border rounded px-2 py-1 text-sm w-28 focus:outline-none focus:border-vscode-inputBorder"
                                                    />
                                                </div>
                                                <div>
                                                    <label className="block text-xs opacity-60 mb-1">Max Uses (blank = unlimited)</label>
                                                    <input
                                                        name="maxUses"
                                                        type="number"
                                                        placeholder="∞"
                                                        min={1}
                                                        className="bg-vscode-inputBg border border-vscode-border rounded px-2 py-1 text-sm w-28 focus:outline-none focus:border-vscode-inputBorder"
                                                    />
                                                </div>
                                                <button
                                                    type="submit"
                                                    className="bg-vscode-buttonBg hover:bg-vscode-buttonHover text-white px-4 py-1.5 rounded text-sm font-medium transition-colors"
                                                >
                                                    <Link2 className="w-4 h-4 inline mr-1.5 -mt-0.5" />
                                                    Generate
                                                </button>
                                            </div>
                                        </form>

                                        {/* Invite list */}
                                        {invites.length === 0 ? (
                                            <p className="text-sm opacity-50 text-center py-4">No invite links yet.</p>
                                        ) : (
                                            <div className="space-y-2">
                                                {invites.map(inv => {
                                                    const expired = !inv.valid || new Date(inv.expiresAt) < new Date();
                                                    return (
                                                        <div
                                                            key={inv.token}
                                                            className={`flex items-center justify-between p-3 rounded-lg border ${expired
                                                                ? 'border-vscode-border opacity-50 bg-vscode-bg'
                                                                : 'border-vscode-border bg-vscode-bg hover:border-blue-500/40 transition-colors'
                                                                }`}
                                                        >
                                                            <div className="min-w-0">
                                                                <div className="flex items-center gap-2 mb-1">
                                                                    <code className="font-mono text-xs truncate max-w-[180px]">{inv.token}</code>
                                                                    <span className={`text-[10px] font-bold uppercase px-1.5 py-0.5 rounded ${expired ? 'bg-red-500/20 text-red-400' : 'bg-green-500/20 text-green-400'
                                                                        }`}>
                                                                        {expired ? 'Expired' : 'Active'}
                                                                    </span>
                                                                </div>
                                                                <div className="text-[11px] opacity-50">
                                                                    Expires {new Date(inv.expiresAt).toLocaleString()} ·{' '}
                                                                    {inv.maxUses === -1
                                                                        ? `${inv.usedCount} uses (unlimited)`
                                                                        : `${inv.usedCount}/${inv.maxUses} uses`}
                                                                </div>
                                                            </div>
                                                            <div className="flex items-center gap-1.5 shrink-0 ml-3">
                                                                {!expired && (
                                                                    <button
                                                                        title="Copy link"
                                                                        onClick={() => copyInviteLink(inv.token)}
                                                                        className="p-1.5 text-blue-400 hover:bg-blue-400/10 rounded transition-colors"
                                                                    >
                                                                        {copiedToken === inv.token
                                                                            ? <Check className="w-4 h-4" />
                                                                            : <Copy className="w-4 h-4" />
                                                                        }
                                                                    </button>
                                                                )}
                                                                <button
                                                                    title="Revoke invite"
                                                                    disabled={expired}
                                                                    onClick={() => handleRevokeInvite(inv.token)}
                                                                    className="p-1.5 text-red-400 hover:bg-red-400/10 rounded transition-colors disabled:opacity-20"
                                                                >
                                                                    <Trash2 className="w-4 h-4" />
                                                                </button>
                                                            </div>
                                                        </div>
                                                    );
                                                })}
                                            </div>
                                        )}
                                    </div>
                                )}
                            </div>
                        </>
                    )}
                </div>
            </div>
        </div>
    );
};

export default GroupsManager;
