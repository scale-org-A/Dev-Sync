import React, { useEffect, useState } from 'react';
import { useAppStore } from '../../store/appStore';
import { useAuthStore } from '../../store/authStore';
import api from '../../services/api';
import { Activity, Clock, Users, Calendar } from 'lucide-react';

interface ActivityLogItem {
    id: string;
    userId: string;
    username: string;
    groupId: string;
    filePath: string;
    branchName: string;
    activityNote: string;
    loggedAt: string;
}

interface WorkLogItem {
    userId: string;
    username: string;
    date: string;
    firstActivityAt: string;
    lastActivityAt: string;
    activeMinutes: number;
}

type TabType = 'timeline' | 'insights';

const ActivityLog: React.FC = () => {
    const currentGroupId = useAppStore(state => state.currentGroupId);
    const user = useAuthStore(state => state.user);
    const isLead = user?.role === 'TEAM_LEAD';

    const [activeTab, setActiveTab] = useState<TabType>('timeline');

    // State
    const [logs, setLogs] = useState<ActivityLogItem[]>([]);
    const [workLogs, setWorkLogs] = useState<WorkLogItem[]>([]);
    const [loading, setLoading] = useState(false);

    useEffect(() => {
        if (currentGroupId) {
            if (activeTab === 'timeline') {
                fetchLogs();
            } else if (activeTab === 'insights' && isLead) {
                fetchWorkLogs();
            }
        }
    }, [currentGroupId, activeTab]);

    const fetchLogs = async () => {
        setLoading(true);
        try {
            const { data } = await api.get(`/api/groups/${currentGroupId}/activities`);
            setLogs(data.content || []);
        } catch (error) {
            console.error('Failed to fetch activity logs', error);
            // Mocks
            setLogs([
                { id: '1', userId: 'user-2', username: 'john_doe', groupId: 'g1', filePath: 'src/main.tsx', branchName: 'feature/nav', activityNote: 'Edited file', loggedAt: new Date().toISOString() },
                { id: '2', userId: 'user-1', username: 'jane_smith', groupId: 'g1', filePath: 'src/App.tsx', branchName: 'main', activityNote: 'Viewed file', loggedAt: new Date(Date.now() - 600000).toISOString() },
            ]);
        } finally {
            setLoading(false);
        }
    };

    const fetchWorkLogs = async () => {
        setLoading(true);
        try {
            const { data } = await api.get(`/api/groups/${currentGroupId}/activities/work-logs`);
            setWorkLogs(data || []);
        } catch (error) {
            console.error('Failed to fetch work logs', error);
            // Mocks
            setWorkLogs([
                {
                    userId: 'user-2', username: 'john_doe', date: new Date().toISOString().split('T')[0],
                    firstActivityAt: new Date(Date.now() - 7200000).toISOString(),
                    lastActivityAt: new Date().toISOString(),
                    activeMinutes: 120
                },
                {
                    userId: 'user-1', username: 'jane_smith', date: new Date().toISOString().split('T')[0],
                    firstActivityAt: new Date(Date.now() - 14400000).toISOString(),
                    lastActivityAt: new Date(Date.now() - 3600000).toISOString(),
                    activeMinutes: 180
                },
            ]);
        } finally {
            setLoading(false);
        }
    };

    // Helper to format minutes into hours & minutes
    const formatDuration = (minutes: number) => {
        if (minutes < 60) return `${minutes}m`;
        const h = Math.floor(minutes / 60);
        const m = minutes % 60;
        return m > 0 ? `${h}h ${m}m` : `${h}h`;
    };

    if (!currentGroupId) {
        return <div className="p-6 opacity-50">Please select a group first.</div>;
    }

    return (
        <div className="p-6 max-w-5xl mx-auto">
            <h1 className="text-2xl font-bold mb-6 flex items-center gap-2">
                <Activity className="w-6 h-6 text-purple-400" />
                Team Activity
            </h1>

            {/* Tabs */}
            <div className="flex gap-4 border-b border-vscode-border mb-6">
                <button
                    onClick={() => setActiveTab('timeline')}
                    className={`pb-2 px-1 text-sm font-medium transition-colors border-b-2 ${activeTab === 'timeline'
                            ? 'border-purple-400 text-purple-400'
                            : 'border-transparent text-vscode-fg opacity-70 hover:opacity-100'
                        }`}
                >
                    <div className="flex items-center gap-2">
                        <Activity className="w-4 h-4" /> Live Timeline
                    </div>
                </button>
                {isLead && (
                    <button
                        onClick={() => setActiveTab('insights')}
                        className={`pb-2 px-1 text-sm font-medium transition-colors border-b-2 ${activeTab === 'insights'
                                ? 'border-purple-400 text-purple-400'
                                : 'border-transparent text-vscode-fg opacity-70 hover:opacity-100'
                            }`}
                    >
                        <div className="flex items-center gap-2">
                            <Users className="w-4 h-4" /> Team Insights
                        </div>
                    </button>
                )}
            </div>

            {/* Content area */}
            <div>
                {activeTab === 'timeline' && (
                    <div className="relative pl-6 border-l-2 border-vscode-border space-y-8">
                        {loading && logs.length === 0 ? (
                            <div className="opacity-50 text-sm">Loading timeline...</div>
                        ) : logs.length === 0 ? (
                            <div className="opacity-50 text-sm">No recent activity detected.</div>
                        ) : (
                            logs.map(log => (
                                <div key={log.id} className="relative">
                                    {/* Timeline dot */}
                                    <div className="absolute -left-[35px] bg-vscode-sidebar border-2 border-purple-500 rounded-full w-4 h-4 mt-1.5"></div>

                                    <div className="bg-vscode-sidebar border border-vscode-border rounded-lg p-4 shadow-sm hover:border-vscode-active transition-colors">
                                        <div className="flex justify-between items-start mb-2">
                                            <div className="font-semibold text-sm text-blue-300">
                                                {log.username || log.userId}
                                            </div>
                                            <div className="text-xs opacity-60 flex items-center gap-1">
                                                <Clock className="w-3 h-3" />
                                                {new Date(log.loggedAt).toLocaleTimeString()}
                                                <span className="mx-1 opacity-50">•</span>
                                                {new Date(log.loggedAt).toLocaleDateString()}
                                            </div>
                                        </div>

                                        <div className="flex items-center gap-2 text-sm mb-3">
                                            <span className="px-2 py-0.5 rounded text-xs shrink-0 font-medium bg-vscode-bg border border-vscode-border">
                                                {log.activityNote || 'Edited File'}
                                            </span>
                                            <span className="font-mono text-xs opacity-90 truncate" title={log.filePath}>
                                                {log.filePath}
                                            </span>
                                        </div>

                                        {log.branchName && (
                                            <div className="text-xs opacity-60 bg-vscode-bg inline-block px-2 py-1 rounded">
                                                Branch: <span className="font-mono">{log.branchName}</span>
                                            </div>
                                        )}
                                    </div>
                                </div>
                            ))
                        )}
                    </div>
                )}

                {activeTab === 'insights' && isLead && (
                    <div className="bg-vscode-sidebar border border-vscode-border rounded-lg shadow-sm overflow-hidden">
                        <div className="p-4 border-b border-vscode-border flex justify-between items-center bg-vscode-bg/50">
                            <h2 className="font-semibold text-sm flex items-center gap-2">
                                <Calendar className="w-4 h-4 text-purple-400" />
                                Daily Member Work Logs (Last 30 Days)
                            </h2>
                        </div>

                        {loading && workLogs.length === 0 ? (
                            <div className="p-8 text-center opacity-50 text-sm">Loading insights...</div>
                        ) : workLogs.length === 0 ? (
                            <div className="p-8 text-center opacity-50 text-sm">No work logged in the last 30 days.</div>
                        ) : (
                            <div className="overflow-x-auto">
                                <table className="w-full text-left text-sm">
                                    <thead>
                                        <tr className="border-b border-vscode-border bg-vscode-bg">
                                            <th className="px-4 py-3 font-medium opacity-70">Date</th>
                                            <th className="px-4 py-3 font-medium opacity-70">Member</th>
                                            <th className="px-4 py-3 font-medium opacity-70">First Activity</th>
                                            <th className="px-4 py-3 font-medium opacity-70">Last Activity</th>
                                            <th className="px-4 py-3 font-medium opacity-70 text-right">Approx. Time</th>
                                        </tr>
                                    </thead>
                                    <tbody className="divide-y divide-vscode-border">
                                        {workLogs.map((wl, i) => (
                                            <tr key={i} className="hover:bg-vscode-bg transition-colors">
                                                <td className="px-4 py-3 whitespace-nowrap">
                                                    {new Date(wl.date).toLocaleDateString()}
                                                </td>
                                                <td className="px-4 py-3 font-medium text-blue-300">
                                                    {wl.username || wl.userId}
                                                </td>
                                                <td className="px-4 py-3 opacity-80 whitespace-nowrap">
                                                    {new Date(wl.firstActivityAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                                                </td>
                                                <td className="px-4 py-3 opacity-80 whitespace-nowrap">
                                                    {new Date(wl.lastActivityAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                                                </td>
                                                <td className="px-4 py-3 text-right">
                                                    <span className="inline-block bg-purple-500/20 text-purple-300 px-2.5 py-1 rounded text-xs font-semibold">
                                                        {formatDuration(wl.activeMinutes)}
                                                    </span>
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        )}
                    </div>
                )}
            </div>
        </div>
    );
};

export default ActivityLog;
