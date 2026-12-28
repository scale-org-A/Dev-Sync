import React, { useEffect, useState } from 'react';
import { useAppStore } from '../../store/appStore';
import api from '../../services/api';
import { CheckSquare, Clock, CheckCircle, Plus, X } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';

interface Member {
    userId: string;
    username: string;
}

interface Task {
    id: string;
    title: string;
    description: string;
    status: 'OPEN' | 'IN_PROGRESS' | 'DONE';
    assignedToId: string;
    assignedToUsername?: string;
}

const TaskBoard: React.FC = () => {
    const currentGroupId = useAppStore(state => state.currentGroupId);
    const [tasks, setTasks] = useState<Task[]>([]);

    const user = useAuthStore(state => state.user);
    const isLead = user?.role === 'TEAM_LEAD';

    const [isModalOpen, setIsModalOpen] = useState(false);
    const [members, setMembers] = useState<Member[]>([]);
    const [createLoading, setCreateLoading] = useState(false);
    const [createError, setCreateError] = useState('');

    useEffect(() => {
        if (currentGroupId) {
            fetchTasks();
            if (isLead) fetchMembers();
        }
    }, [currentGroupId, isLead]);

    const fetchMembers = async () => {
        try {
            const { data } = await api.get(`/api/groups/${currentGroupId}/members`, {
                params: { status: 'APPROVED' }
            });
            setMembers(data.content || data);
        } catch (error) {
            console.error('Failed to fetch members', error);
        }
    };

    const handleCreateTask = async (e: React.FormEvent) => {
        e.preventDefault();
        setCreateError('');
        setCreateLoading(true);

        const form = e.target as HTMLFormElement;
        const title = (form.elements.namedItem('title') as HTMLInputElement).value;
        const description = (form.elements.namedItem('description') as HTMLTextAreaElement).value;
        const assignedToId = (form.elements.namedItem('assignedToId') as HTMLSelectElement).value;
        const dueDate = (form.elements.namedItem('dueDate') as HTMLInputElement).value;

        try {
            const payload: any = { title, description };
            if (assignedToId) payload.assignedToId = assignedToId;
            if (dueDate) payload.dueDate = new Date(dueDate).toISOString();

            const { data } = await api.post(`/api/groups/${currentGroupId}/tasks`, payload);
            setTasks([data, ...tasks]);
            setIsModalOpen(false);
            form.reset();
        } catch (err: any) {
            setCreateError(err.response?.data?.message || 'Failed to create task');
        } finally {
            setCreateLoading(false);
        }
    };

    const updateTaskStatus = async (taskId: string, newStatus: string) => {
        try {
            await api.patch(`/api/groups/${currentGroupId}/tasks/${taskId}/status`, null, {
                params: { status: newStatus }
            });
            setTasks(tasks.map(t => t.id === taskId ? { ...t, status: newStatus as any } : t));
        } catch (err) {
            console.error('Failed to update task status', err);
        }
    };

    const fetchTasks = async () => {
        try {
            const { data } = await api.get(`/api/groups/${currentGroupId}/tasks`);
            setTasks(data.content || []);
        } catch (error) {
            console.error('Failed to fetch tasks', error);
        }
    };

    const columns = [
        { title: 'To Do', status: 'OPEN', icon: CheckSquare, color: 'text-vscode-fg' },
        { title: 'In Progress', status: 'IN_PROGRESS', icon: Clock, color: 'text-blue-400' },
        { title: 'Done', status: 'DONE', icon: CheckCircle, color: 'text-vscode-success' }
    ];

    if (!currentGroupId) {
        return <div className="p-6 opacity-50">Please select a group first.</div>;
    }

    return (
        <div className="p-6 h-full flex flex-col">
            <div className="flex justify-between items-center mb-6">
                <h1 className="text-2xl font-bold flex items-center gap-2">
                    <CheckSquare className="w-6 h-6" />
                    Task Board
                </h1>
                {isLead && (
                    <button
                        onClick={() => setIsModalOpen(true)}
                        className="flex items-center gap-2 bg-vscode-buttonBg hover:bg-vscode-buttonHover text-vscode-buttonFg px-3 py-1.5 rounded transition-colors text-sm"
                    >
                        <Plus className="w-4 h-4" /> New Task
                    </button>
                )}
            </div>

            <div className="flex-1 grid grid-cols-1 md:grid-cols-3 gap-6 overflow-hidden pb-4">
                {columns.map(col => {
                    const colTasks = tasks.filter(t => t.status === col.status);

                    return (
                        <div key={col.status} className="bg-vscode-sidebar rounded-lg border border-vscode-border flex flex-col max-h-full">
                            <div className="p-3 border-b border-vscode-border flex justify-between items-center shrink-0">
                                <h2 className="font-semibold flex items-center gap-2 text-sm">
                                    <col.icon className={`w-4 h-4 ${col.color}`} />
                                    {col.title}
                                </h2>
                                <span className="bg-vscode-bg px-2 py-0.5 rounded text-xs opacity-70">
                                    {colTasks.length}
                                </span>
                            </div>

                            <div className="p-3 flex-1 overflow-y-auto space-y-3">
                                {colTasks.map(task => (
                                    <div key={task.id} className="bg-vscode-bg p-3 rounded border border-vscode-border hover:border-vscode-active cursor-pointer transition-colors shadow-sm">
                                        <h3 className="font-medium text-sm mb-1">{task.title}</h3>
                                        <p className="text-xs opacity-70 mb-3">{task.description}</p>
                                        <div className="flex justify-between items-center text-xs">
                                            <div className="flex items-center gap-1 opacity-60">
                                                <div className="w-5 h-5 rounded-full bg-vscode-buttonBg flex items-center justify-center text-[10px] text-white" title={task.assignedToUsername || 'Unassigned'}>
                                                    {task.assignedToUsername ? task.assignedToUsername.charAt(0).toUpperCase() : 'U'}
                                                </div>
                                            </div>
                                            <select
                                                className="bg-vscode-inputBg border border-vscode-border rounded py-0.5 px-1 cursor-pointer focus:outline-none"
                                                value={task.status}
                                                onChange={(e) => updateTaskStatus(task.id, e.target.value)}
                                            >
                                                <option value="OPEN">To Do</option>
                                                <option value="IN_PROGRESS">In Progress</option>
                                                <option value="DONE">Done</option>
                                            </select>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </div>
                    );
                })}
            </div>

            {/* Create Task Modal */}
            {isModalOpen && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm">
                    <div className="bg-vscode-sidebar border border-vscode-border rounded-lg shadow-xl w-full max-w-md overflow-hidden flex flex-col max-h-[90vh]">
                        <div className="p-4 border-b border-vscode-border flex justify-between items-center bg-vscode-bg/50">
                            <h2 className="font-semibold">Create New Task</h2>
                            <button onClick={() => setIsModalOpen(false)} className="text-vscode-fg opacity-70 hover:opacity-100 transition-opacity p-1">
                                <X className="w-4 h-4" />
                            </button>
                        </div>
                        <div className="p-4 overflow-y-auto">
                            {createError && (
                                <div className="mb-4 text-xs text-red-400 bg-red-900/20 p-2.5 rounded border border-red-900/50">
                                    {createError}
                                </div>
                            )}
                            <form id="create-task-form" onSubmit={handleCreateTask} className="space-y-4">
                                <div>
                                    <label className="block text-xs font-medium opacity-70 mb-1.5">Task Title *</label>
                                    <input required name="title" autoFocus className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-sm focus:outline-none focus:border-blue-500 transition-colors" placeholder="e.g. Implement authentication UI" />
                                </div>
                                <div>
                                    <label className="block text-xs font-medium opacity-70 mb-1.5">Description</label>
                                    <textarea name="description" rows={3} className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-sm focus:outline-none focus:border-blue-500 transition-colors resize-none" placeholder="Add more details about this task..." />
                                </div>
                                <div className="grid grid-cols-2 gap-4">
                                    <div>
                                        <label className="block text-xs font-medium opacity-70 mb-1.5">Assignee</label>
                                        <select name="assignedToId" className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-sm focus:outline-none focus:border-blue-500 transition-colors">
                                            <option value="">Unassigned</option>
                                            {members.map(m => (
                                                <option key={m.userId} value={m.userId}>{m.username || m.userId}</option>
                                            ))}
                                        </select>
                                    </div>
                                    <div>
                                        <label className="block text-xs font-medium opacity-70 mb-1.5">Due Date</label>
                                        <input type="datetime-local" name="dueDate" className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-2 text-sm focus:outline-none focus:border-blue-500 transition-colors [color-scheme:dark]" />
                                    </div>
                                </div>
                            </form>
                        </div>
                        <div className="p-4 border-t border-vscode-border bg-vscode-bg/50 flex justify-end gap-3 mt-auto">
                            <button type="button" onClick={() => setIsModalOpen(false)} className="px-4 py-2 rounded text-sm font-medium hover:bg-vscode-bg transition-colors border border-transparent hover:border-vscode-border">
                                Cancel
                            </button>
                            <button form="create-task-form" type="submit" disabled={createLoading} className="bg-vscode-buttonBg hover:bg-vscode-buttonHover text-white px-5 py-2 rounded text-sm font-medium transition-colors disabled:opacity-50 flex items-center gap-2">
                                {createLoading ? 'Creating...' : 'Create Task'}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default TaskBoard;
