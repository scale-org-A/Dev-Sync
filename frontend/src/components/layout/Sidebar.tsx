import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuthStore } from '../../store/authStore';
import {
    Home,
    Users,
    CheckSquare,
    GitCommit,
    AlertTriangle,
    Activity,
    UserPlus
} from 'lucide-react';
import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

function cn(...inputs: ClassValue[]) {
    return twMerge(clsx(inputs));
}

const navItems = [
    { name: 'Dashboard', path: '/dashboard', icon: Home },
    { name: 'Groups', path: '/groups', icon: Users },
    { name: 'Members', path: '/members', icon: UserPlus },
    { name: 'Tasks', path: '/tasks', icon: CheckSquare },
    { name: 'Git Activity', path: '/git', icon: GitCommit },
    { name: 'Conflicts', path: '/conflicts', icon: AlertTriangle },
    { name: 'Activity Logs', path: '/activities', icon: Activity },
];

const Sidebar: React.FC = () => {
    const user = useAuthStore(state => state.user);
    const logout = useAuthStore(state => state.logout);
    const navigate = useNavigate();

    const handleLogout = () => {
        logout();
        navigate('/login');
    };

    return (
        <aside className="w-64 bg-vscode-sidebar border-r border-vscode-border flex flex-col h-full">
            <div className="p-4 border-b border-vscode-border mb-4">
                <h1 className="text-xl font-bold text-vscode-fg flex items-center gap-2">
                    <GitCommit className="w-6 h-6 text-vscode-buttonBg" />
                    DevSync
                </h1>
            </div>

            <nav className="flex-1 overflow-y-auto px-2 space-y-1">
                {navItems.map((item) => {
                    const Icon = item.icon;
                    return (
                        <NavLink
                            key={item.path}
                            to={item.path}
                            className={({ isActive }) =>
                                cn(
                                    'flex items-center gap-3 px-3 py-2 rounded-md text-sm transition-colors',
                                    isActive
                                        ? 'bg-vscode-active text-white'
                                        : 'text-vscode-fg hover:bg-vscode-hover hover:text-white'
                                )
                            }
                        >
                            <Icon className="w-4 h-4" />
                            {item.name}
                        </NavLink>
                    );
                })}
            </nav>

            <div className="p-4 border-t border-vscode-border mt-auto">
                <div className="flex items-center gap-3">
                    <div className="w-8 h-8 rounded-full bg-vscode-buttonBg shrink-0 flex items-center justify-center text-white font-bold text-sm">
                        {user?.username?.charAt(0).toUpperCase() || 'U'}
                    </div>
                    <div className="flex flex-col min-w-0">
                        <span className="text-sm font-medium truncate" title={user?.username || 'User'}>
                            {user?.username || 'User'}
                        </span>
                        <button
                            onClick={handleLogout}
                            className="text-xs text-vscode-fg opacity-70 hover:opacity-100 hover:text-white transition-colors text-left"
                        >
                            Logout
                        </button>
                    </div>
                </div>
            </div>
        </aside>
    );
};

export default Sidebar;
