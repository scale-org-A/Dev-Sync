import React, { useEffect, useState } from 'react';
import { useAppStore } from '../store/appStore';
import { Activity, AlertTriangle, GitCommit, CheckSquare } from 'lucide-react';
import JoinWithLink from './invites/JoinWithLink';
import api from '../services/api';

interface DashboardStats {
  activeTasks: number;
  recentCommits: number;
  highRiskConflicts: number;
  teamActivity: number;
}

const Dashboard: React.FC = () => {
    const currentGroupId = useAppStore(state => state.currentGroupId);

    const [stats, setStats] = useState<DashboardStats>({
        activeTasks: 0,
        recentCommits: 0,
        highRiskConflicts: 0,
        teamActivity: 0,
    });
    
    const [recentPredictions, setRecentPredictions] = useState<any[]>([]);
    const [liveActivities, setLiveActivities] = useState<any[]>([]);

    useEffect(() => {
        if (!currentGroupId) return;

        const fetchData = async () => {
            try {
                const [tasksRes, commitsRes, predictsRes, activitiesRes] = await Promise.all([
                    api.get(`/api/groups/${currentGroupId}/tasks`),
                    api.get(`/api/groups/${currentGroupId}/git/commits`),
                    api.get(`/api/groups/${currentGroupId}/predictions`),
                    api.get(`/api/groups/${currentGroupId}/activities`)
                ]);

                setStats({
                    activeTasks: tasksRes.data.totalElements || 0,
                    recentCommits: commitsRes.data.totalElements || 0,
                    highRiskConflicts: predictsRes.data.totalElements || 0,
                    teamActivity: activitiesRes.data.totalElements || 0,
                });

                setRecentPredictions(predictsRes.data.content?.slice(0, 5) || []);
                setLiveActivities(activitiesRes.data.content?.slice(0, 5) || []);
            } catch (error) {
                console.error("Failed to fetch dashboard data:", error);
            }
        };

        fetchData();
        
    }, [currentGroupId]);

    const statCards = [
        { label: 'Active Tasks', value: stats.activeTasks.toString(), icon: CheckSquare, color: 'text-blue-400' },
        { label: 'Recent Commits', value: stats.recentCommits.toString(), icon: GitCommit, color: 'text-green-400' },
        { label: 'High Risk Conflicts', value: stats.highRiskConflicts.toString(), icon: AlertTriangle, color: 'text-vscode-error' },
        { label: 'Team Activity', value: stats.teamActivity.toString(), icon: Activity, color: 'text-purple-400' },
    ];

    return (
        <div className="p-6">
            <div className="mb-8">
                <h1 className="text-2xl font-bold mb-2">Workspace Overview</h1>
                <p className="text-vscode-fg opacity-70">
                    {currentGroupId ? 'Monitoring active project health and team synchronization.' : 'Please select a group from the Groups tab to see relevant data.'}
                </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
                {statCards.map((stat, i) => (
                    <div key={i} className="bg-vscode-sidebar border border-vscode-border rounded-lg p-4 flex items-center justify-between shadow-sm">
                        <div>
                            <div className="text-sm opacity-70 mb-1">{stat.label}</div>
                            <div className="text-2xl font-bold">{stat.value}</div>
                        </div>
                        <div className={`p-3 rounded-full bg-vscode-bg ${stat.color}`}>
                            <stat.icon className="w-6 h-6" />
                        </div>
                    </div>
                ))}
            </div>

            <div className="mb-8 max-w-2xl">
                <JoinWithLink />
            </div>

            {currentGroupId && (
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                    <div className="bg-vscode-sidebar border border-vscode-border rounded-lg p-5">
                        <h2 className="text-lg font-semibold mb-4 border-b border-vscode-border pb-2 flex items-center gap-2">
                            <AlertTriangle className="w-5 h-5 text-vscode-warning" />
                            Recent Conflict Predictions
                        </h2>
                        <div className="space-y-3">
                            {recentPredictions.length === 0 ? (
                                <div className="text-sm opacity-60">No recent conflict predictions.</div>
                            ) : (
                                recentPredictions.map((pred, i) => (
                                    <div key={i} className="flex justify-between items-center p-3 bg-vscode-bg rounded border border-vscode-border">
                                        <div>
                                            <div className="font-medium text-sm">{pred.sourceBranch} → {pred.targetBranch}</div>
                                            <div className="text-xs opacity-70">
                                                {pred.conflictingFiles?.length || 0} conflicting files
                                            </div>
                                        </div>
                                        {pred.severity === 'HIGH' && (
                                            <div className="text-vscode-error font-bold text-sm bg-vscode-error bg-opacity-10 px-2 py-1 rounded">
                                                High Risk
                                            </div>
                                        )}
                                        {pred.severity === 'MEDIUM' && (
                                            <div className="text-vscode-warning font-bold text-sm bg-vscode-warning bg-opacity-10 px-2 py-1 rounded">
                                                Medium Risk
                                            </div>
                                        )}
                                        {pred.severity === 'LOW' && (
                                            <div className="text-vscode-success font-bold text-sm bg-vscode-success bg-opacity-10 px-2 py-1 rounded">
                                                Low Risk
                                            </div>
                                        )}
                                    </div>
                                ))
                            )}
                        </div>
                    </div>

                    <div className="bg-vscode-sidebar border border-vscode-border rounded-lg p-5">
                        <h2 className="text-lg font-semibold mb-4 border-b border-vscode-border pb-2 flex items-center gap-2">
                            <Activity className="w-5 h-5 text-vscode-success" />
                            Live Activity
                        </h2>
                        <div className="space-y-4">
                            {liveActivities.length === 0 ? (
                                <div className="text-sm opacity-60">No recent activity.</div>
                            ) : (
                                liveActivities.map((act, i) => (
                                    <div key={i} className="flex gap-3 text-sm">
                                        <div className="mt-1 w-2 h-2 rounded-full bg-vscode-success shrink-0" />
                                        <span className="opacity-80">
                                            <span className="font-semibold">{act.username}</span> {act.activityNote} on <span className="font-mono text-xs">{act.fileName || act.filePath}</span>
                                        </span>
                                    </div>
                                ))
                            )}
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default Dashboard;
