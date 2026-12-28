import React, { useEffect, useState } from 'react';
import api from '../../services/api';
import { Users, Shield, Clock } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';

interface Group {
    id: string;
    name: string;
    createdById: string;
}

interface Member {
    id: string;
    userId: string;
    username: string;
    groupId: string;
    groupName: string;
    approvalStatus: string;
    joinedAt: string;
}

const MembersList: React.FC = () => {
    const [members, setMembers] = useState<Member[]>([]);
    const [loading, setLoading] = useState(true);
    const user = useAuthStore(state => state.user);

    useEffect(() => {
        fetchAllMembers();
    }, []);

    const fetchAllMembers = async () => {
        setLoading(true);
        try {
            // 1. Fetch all groups
            const { data: groupsData } = await api.get('/api/groups');
            const groups: Group[] = groupsData.content || groupsData;

            // 2. Fetch APPROVED members for each group
            const allMembers: Member[] = [];

            await Promise.all(
                groups.map(async (group) => {
                    try {
                        const { data } = await api.get(`/api/groups/${group.id}/members`, {
                            params: { status: 'APPROVED' }
                        });
                        const groupMembers = data.content || data;

                        groupMembers.forEach((m: any) => {
                            allMembers.push({
                                ...m,
                                groupId: group.id,
                                groupName: group.name
                            });
                        });
                    } catch (err) {
                        console.error(`Failed to fetch members for group ${group.id}`, err);
                    }
                })
            );

            // Deduplicate members if a user is in multiple groups, or just show them per group.
            // Sorting by date joined
            allMembers.sort((a, b) => new Date(b.joinedAt).getTime() - new Date(a.joinedAt).getTime());

            setMembers(allMembers);
        } catch (error) {
            console.error('Failed to load members', error);
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="p-6 h-full overflow-y-auto">
            <h1 className="text-2xl font-bold mb-6 flex items-center gap-2">
                <Users className="w-6 h-6" />
                Team Members
            </h1>

            <div className="bg-vscode-sidebar border border-vscode-border rounded-lg shadow-sm">
                <div className="p-4 border-b border-vscode-border bg-vscode-bg bg-opacity-50">
                    <p className="text-sm opacity-80">
                        View all approved members across your workspaces.
                    </p>
                </div>

                <div className="p-0">
                    {loading ? (
                        <div className="p-8 text-center text-sm opacity-50 flex items-center justify-center gap-2">
                            <Clock className="w-4 h-4 animate-spin" />
                            Loading members...
                        </div>
                    ) : members.length === 0 ? (
                        <div className="p-8 text-center text-sm opacity-50 flex flex-col items-center gap-3">
                            <Users className="w-8 h-8 opacity-20" />
                            <p>No approved members found in your groups yet.</p>
                        </div>
                    ) : (
                        <div className="overflow-x-auto">
                            <table className="w-full text-left text-sm whitespace-nowrap">
                                <thead className="bg-vscode-bg bg-opacity-50 border-b border-vscode-border">
                                    <tr>
                                        <th className="px-6 py-3 font-medium opacity-70">User</th>
                                        <th className="px-6 py-3 font-medium opacity-70">Workspace</th>
                                        <th className="px-6 py-3 font-medium opacity-70">Status</th>
                                        <th className="px-6 py-3 font-medium opacity-70">Joined Date</th>
                                    </tr>
                                </thead>
                                <tbody className="divide-y divide-vscode-border">
                                    {members.map((member, idx) => (
                                        <tr key={`${member.userId}-${member.groupId}-${idx}`} className="hover:bg-vscode-bg transition-colors">
                                            <td className="px-6 py-4">
                                                <div className="flex items-center gap-3">
                                                    <div className="w-8 h-8 rounded-full bg-blue-500/20 text-blue-400 flex items-center justify-center font-bold text-xs">
                                                        {(member.username || member.userId).charAt(0).toUpperCase()}
                                                    </div>
                                                    <div className="font-medium text-vscode-fg">
                                                        {member.username || member.userId}
                                                        {member.userId === user?.id && " (You)"}
                                                    </div>
                                                </div>
                                            </td>
                                            <td className="px-6 py-4">
                                                <span className="bg-vscode-buttonBg bg-opacity-20 text-blue-400 px-2.5 py-1 rounded text-xs">
                                                    {member.groupName}
                                                </span>
                                            </td>
                                            <td className="px-6 py-4">
                                                <div className="flex items-center gap-1.5 text-vscode-success bg-vscode-success bg-opacity-10 px-2 py-1 rounded inline-flex text-xs font-semibold">
                                                    <Shield className="w-3.5 h-3.5" />
                                                    APPROVED
                                                </div>
                                            </td>
                                            <td className="px-6 py-4 opacity-70 text-xs">
                                                {new Date(member.joinedAt).toLocaleDateString(undefined, {
                                                    year: 'numeric',
                                                    month: 'long',
                                                    day: 'numeric'
                                                })}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
};

export default MembersList;
