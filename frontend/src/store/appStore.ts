import { create } from 'zustand';

interface AppState {
    currentGroupId: string | null;
    setCurrentGroupId: (id: string | null) => void;
}

export const useAppStore = create<AppState>((set) => ({
    currentGroupId: localStorage.getItem('currentGroupId'),

    setCurrentGroupId: (id) => {
        if (id) {
            localStorage.setItem('currentGroupId', id);
        } else {
            localStorage.removeItem('currentGroupId');
        }
        set({ currentGroupId: id });
    }
}));
