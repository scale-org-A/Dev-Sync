import React, { useEffect, useState } from 'react';
import { useAppStore } from '../../store/appStore';
import api from '../../services/api';
import { GitCommit, RefreshCw, Filter, GitBranch, ChevronDown, Check } from 'lucide-react';

interface Commit {
    id: string;
    commitHash: string;
    shortMessage: string;
    authorName: string;
    branchName: string;
    committedAt: string;
}

interface Branch {
    id: string;
    branchName: string;
    lastUpdated: string;
}

const GitActivity: React.FC = () => {
    const currentGroupId = useAppStore(state => state.currentGroupId);

    // State 
    const [commits, setCommits] = useState<Commit[]>([]);
    const [branches, setBranches] = useState<Branch[]>([]);

    // Loading States
    const [loading, setLoading] = useState(false);
    const [syncing, setSyncing] = useState(false);
    const [syncError, setSyncError] = useState('');

    // Group context checking
    const [hasRepo, setHasRepo] = useState(true);
    const [isFetchingGroup, setIsFetchingGroup] = useState(true);

    // Filters
    const [selectedBranch, setSelectedBranch] = useState<string>('');
    const [isFilterOpen, setIsFilterOpen] = useState(false);

    useEffect(() => {
        if (currentGroupId) {
            checkGroupRepo();
        }
    }, [currentGroupId]);

    useEffect(() => {
        if (currentGroupId && hasRepo) {
            fetchBranches();
            fetchCommits(selectedBranch);
            setIsFilterOpen(false);
        }
    }, [currentGroupId, hasRepo, selectedBranch]);

    const checkGroupRepo = async () => {
        setIsFetchingGroup(true);
        setHasRepo(true);
        setSyncError('');
        try {
            const { data } = await api.get(`/api/groups/${currentGroupId}`);
            if (!data.repositoryUrl) {
                setHasRepo(false);
            }
        } catch (error) {
            console.error('Failed to fetch group details', error);
        } finally {
            setIsFetchingGroup(false);
        }
    };

    const fetchBranches = async () => {
        try {
            const { data } = await api.get(`/api/groups/${currentGroupId}/git/branches`);
            setBranches(data || []);
        } catch (error) {
            console.error('Failed to fetch branches', error);
        }
    };

    const fetchCommits = async (branch?: string) => {
        setLoading(true);
        try {
            const url = branch
                ? `/api/groups/${currentGroupId}/git/commits?branch=${encodeURIComponent(branch)}`
                : `/api/groups/${currentGroupId}/git/commits`;
            const { data } = await api.get(url);
            setCommits(data.content || []);
        } catch (error) {
            console.error('Failed to fetch commits', error);
            setCommits([]);
        } finally {
            setLoading(false);
        }
    };

    const handleSync = async () => {
        setSyncing(true);
        setSyncError('');
        try {
            await api.post(`/api/groups/${currentGroupId}/git/sync`);
            // Poll for fresh data after triggering sync
            setTimeout(() => {
                fetchBranches();
                fetchCommits(selectedBranch);
                setSyncing(false);
            }, 2000);
        } catch (error: any) {
            console.error('Failed to sync commits', error);
            setSyncError(error.response?.data?.message || 'Failed to sync repository');
            setSyncing(false);
        }
    };

    if (!currentGroupId) {
        return <div className="p-6 opacity-50">Please select a group first.</div>;
    }

    if (isFetchingGroup) {
        return <div className="p-6 opacity-50 text-sm">Loading workspace settings...</div>;
    }

    if (!hasRepo) {
        return (
            <div className="p-6 h-full flex items-center justify-center">
                <div className="bg-vscode-sidebar border border-vscode-border rounded-lg p-8 max-w-md text-center shadow-lg">
                    <div className="w-12 h-12 bg-vscode-active/20 text-vscode-active rounded-full flex items-center justify-center mx-auto mb-4">
                        <GitBranch className="w-6 h-6" />
                    </div>
                    <h2 className="text-xl font-bold mb-2">No Repository Linked</h2>
                    <p className="text-sm opacity-70 mb-6">
                        This workspace does not have a Git repository attached to it. A Team Lead must configure a repository URL to enable Git Activity tracking.
                    </p>
                    <div className="bg-vscode-bg p-3 rounded text-xs opacity-70 border border-vscode-border">
                        Hint: A repository URL can be attached when creating a new workspace.
                    </div>
                </div>
            </div>
        );
    }

    return (
        <div className="p-6">
            <div className="flex justify-between items-center mb-6">
                <div>
                    <h1 className="text-2xl font-bold flex items-center gap-2 mb-1">
                        <GitCommit className="w-6 h-6" />
                        Git Activity
                    </h1>
                    <p className="text-sm opacity-70">Recent repository history mapped to your group</p>
                </div>
                <div className="flex flex-col items-end gap-2">
                    <button
                        onClick={handleSync}
                        disabled={syncing}
                        className="flex items-center gap-2 bg-vscode-sidebar border border-vscode-border hover:bg-vscode-hover text-vscode-fg px-3 py-1.5 rounded transition-colors text-sm disabled:opacity-50 shadow-sm"
                    >
                        <RefreshCw className={`w-4 h-4 ${syncing ? 'animate-spin' : ''}`} />
                        {syncing ? 'Syncing...' : 'Sync Now'}
                    </button>
                    {syncError && <span className="text-xs text-red-400">{syncError}</span>}
                </div>
            </div>

            <div className="bg-vscode-sidebar border border-vscode-border rounded-lg overflow-visible shadow-sm">
                <div className="p-3 border-b border-vscode-border bg-opacity-50 bg-vscode-bg flex items-center justify-between">
                    <div className="text-sm font-medium">Commit History</div>

                    <div className="relative">
                        <button
                            onClick={() => setIsFilterOpen(!isFilterOpen)}
                            className={`flex items-center gap-1.5 text-xs px-2.5 py-1.5 rounded transition-colors border ${selectedBranch || isFilterOpen
                                    ? 'bg-vscode-active text-white border-vscode-active'
                                    : 'border-vscode-border hover:bg-vscode-bg opacity-80 hover:opacity-100'
                                }`}
                        >
                            <Filter className="w-3 h-3" />
                            {selectedBranch || 'All Branches'}
                            <ChevronDown className="w-3 h-3 ml-1 opacity-70" />
                        </button>

                        {isFilterOpen && (
                            <div className="absolute right-0 mt-1 w-48 bg-vscode-sidebar border border-vscode-border rounded-md shadow-xl z-10 py-1 max-h-60 overflow-y-auto">
                                <button
                                    onClick={() => setSelectedBranch('')}
                                    className="w-full text-left px-3 py-2 text-xs hover:bg-vscode-bg transition-colors flex items-center justify-between"
                                >
                                    <span>All Branches</span>
                                    {selectedBranch === '' && <Check className="w-3 h-3 text-vscode-active" />}
                                </button>
                                <div className="h-px bg-vscode-border my-1 w-full" />
                                {branches.length === 0 ? (
                                    <div className="px-3 py-2 text-xs opacity-50">No branches found</div>
                                ) : (
                                    branches.map(b => (
                                        <button
                                            key={b.id}
                                            onClick={() => setSelectedBranch(b.branchName)}
                                            className="w-full text-left px-3 py-2 text-xs hover:bg-vscode-bg transition-colors flex items-center justify-between"
                                        >
                                            <span className="truncate pr-2">{b.branchName}</span>
                                            {selectedBranch === b.branchName && <Check className="w-3 h-3 text-vscode-active shrink-0" />}
                                        </button>
                                    ))
                                )}
                            </div>
                        )}
                    </div>
                </div>

                <div className="divide-y divide-vscode-border">
                    {commits.length === 0 && !loading && (
                        <div className="p-6 text-center opacity-50 text-sm">No commits found for this group.</div>
                    )}

                    {loading && commits.length === 0 ? (
                        <div className="p-6 text-center opacity-50 text-sm">Loading commits...</div>
                    ) : (
                        commits.map(commit => (
                            <div key={commit.id} className="p-4 hover:bg-vscode-bg transition-colors flex items-start gap-4">
                                <div className="mt-1 flex-shrink-0">
                                    <div className="w-2 h-2 rounded-full bg-vscode-active ring-4 ring-vscode-bg"></div>
                                </div>
                                <div className="flex-1">
                                    <div className="flex items-center gap-2 mb-1">
                                        <span className="font-semibold text-sm">{commit.shortMessage}</span>
                                        <span className="text-xs font-mono bg-vscode-bg border border-vscode-border px-1.5 py-0.5 rounded opacity-70">
                                            {commit.commitHash.substring(0, 7)}
                                        </span>
                                    </div>
                                    <div className="flex items-center gap-3 text-xs opacity-70">
                                        <span className="flex items-center gap-1">
                                            <span className="font-medium">{commit.authorName}</span>
                                        </span>
                                        <span className="flex items-center gap-1 bg-vscode-active bg-opacity-20 text-blue-300 px-1.5 py-0.5 rounded">
                                            <GitCommit className="w-3 h-3" /> {commit.branchName}
                                        </span>
                                        <span>{new Date(commit.committedAt).toLocaleString()}</span>
                                    </div>
                                </div>
                            </div>
                        ))
                    )}
                </div>
            </div>
        </div>
    );
};

export default GitActivity;
