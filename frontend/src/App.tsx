import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import MainLayout from './components/layout/MainLayout';

import Dashboard from './pages/Dashboard';
import GroupsManager from './pages/groups/GroupsManager';
import TaskBoard from './pages/tasks/TaskBoard';
import GitActivity from './pages/git/GitActivity';
import ConflictDashboard from './pages/diagnostics/ConflictDashboard';
import ActivityLog from './pages/diagnostics/ActivityLog';
import Login from './pages/auth/Login';
import Register from './pages/auth/Register';
import InviteManager from './pages/invites/InviteManager';
import InvitePreview from './pages/invites/InvitePreview';
import MembersList from './pages/members/MembersList';

function App() {
    return (
        <Router>
            <Routes>
                <Route path="/login" element={<Login />} />
                <Route path="/register" element={<Register />} />
                {/* Public invite preview — no sidebar shell */}
                <Route path="/invite/:token" element={<InvitePreview />} />

                <Route path="/" element={<MainLayout />}>
                    <Route index element={<Navigate to="/dashboard" replace />} />
                    <Route path="dashboard" element={<Dashboard />} />
                    <Route path="groups" element={<GroupsManager />} />
                    <Route path="members" element={<MembersList />} />
                    <Route path="invites" element={<InviteManager />} />
                    <Route path="tasks" element={<TaskBoard />} />
                    <Route path="git" element={<GitActivity />} />
                    <Route path="conflicts" element={<ConflictDashboard />} />
                    <Route path="activities" element={<ActivityLog />} />
                </Route>
            </Routes>
        </Router>
    );
}

export default App;
