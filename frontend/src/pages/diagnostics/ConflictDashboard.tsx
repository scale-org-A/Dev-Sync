import React, { useEffect, useState } from 'react';
import { useAppStore } from '../../store/appStore';
import api from '../../services/api';
import { wsService } from '../../services/websocket';
import { AlertTriangle, GitMerge, FileCode, Users } from 'lucide-react';

interface Prediction {
    id?: string;
    sourceBranch: string;
    targetBranch: string;
    conflictProbability: number;
    severity: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
    recommendation?: string;
    predictedAt: string;
    overlappingFiles?: Array<{ filePath: string, overlapPercent: number }>;
}

const ConflictDashboard: React.FC = () => {
    const currentGroupId = useAppStore(state => state.currentGroupId);
    const [predictions, setPredictions] = useState<Prediction[]>([]);
    const [loading, setLoading] = useState(false);
    const [analyzing, setAnalyzing] = useState(false);
    const [source, setSource] = useState('');
    const [target, setTarget] = useState('main');

    useEffect(() => {
        if (currentGroupId) {
            fetchPredictions();

            // Connect to WebSocket and subscribe
            wsService.connect();
            const unsubscribe = wsService.subscribe('PREDICTION_UPDATE', (newPrediction: Prediction) => {
                // Unshift to put newest at the top
                setPredictions(prev => [newPrediction, ...prev]);
                setAnalyzing(false);
            });

            return () => {
                unsubscribe();
                wsService.disconnect();
            };
        }
    }, [currentGroupId]);

    const fetchPredictions = async () => {
        setLoading(true);
        try {
            const { data } = await api.get(`/api/groups/${currentGroupId}/predictions`);
            setPredictions(data.content || []);
        } catch (error) {
            console.error('Failed to fetch predictions', error);
        } finally {
            setLoading(false);
        }
    };

    const handleAnalyze = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!source || !target) return;

        setAnalyzing(true);
        try {
            await api.post(`/api/groups/${currentGroupId}/predictions/analyze`, {
                sourceBranch: source,
                targetBranch: target
            });
            // The result should come back via WebSocket or we could poll, but WS is preferred.
        } catch (error) {
            console.error('Failed to trigger analysis', error);
            setAnalyzing(false);
        }
    };

    const getSeverityStyle = (severity: string) => {
        switch (severity) {
            case 'CRITICAL': return 'bg-vscode-error text-white';
            case 'HIGH': return 'bg-orange-500 text-white';
            case 'MEDIUM': return 'bg-vscode-warning text-black';
            case 'LOW': return 'bg-vscode-success text-white';
            default: return 'bg-gray-500 text-white';
        }
    };

    if (!currentGroupId) {
        return <div className="p-6 opacity-50">Please select a group first.</div>;
    }

    return (
        <div className="p-6">
            <h1 className="text-2xl font-bold mb-2 flex items-center gap-2">
                <AlertTriangle className="w-6 h-6 text-vscode-warning" />
                Merge Conflict Predictor
            </h1>
            <p className="text-sm opacity-70 mb-6">Live AI-driven risk analysis combining real-time editor activity and Git histories.</p>

            {/* Manual Trigger Panel */}
            <div className="bg-vscode-sidebar border border-vscode-border rounded-lg p-5 mb-8 shadow-sm">
                <h2 className="text-sm font-semibold mb-3 flex items-center gap-2">
                    <GitMerge className="w-4 h-4" />
                    Analyze Specific Branches
                </h2>
                <form onSubmit={handleAnalyze} className="flex grid grid-cols-1 md:grid-cols-3 gap-4 items-end">
                    <div>
                        <label className="block text-xs opacity-70 mb-1">Source Branch</label>
                        <input
                            value={source} onChange={e => setSource(e.target.value)}
                            placeholder="e.g., feature/login"
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-1.5 text-sm focus:outline-none focus:border-vscode-inputBorder"
                        />
                    </div>
                    <div>
                        <label className="block text-xs opacity-70 mb-1">Target Branch</label>
                        <input
                            value={target} onChange={e => setTarget(e.target.value)}
                            placeholder="e.g., main"
                            className="w-full bg-vscode-inputBg border border-vscode-border rounded px-3 py-1.5 text-sm focus:outline-none focus:border-vscode-inputBorder"
                        />
                    </div>
                    <button
                        type="submit" disabled={analyzing}
                        className="w-full bg-vscode-buttonBg hover:bg-vscode-buttonHover text-white py-1.5 rounded text-sm font-medium transition-colors disabled:opacity-50"
                    >
                        {analyzing ? 'Analyzing Risk...' : 'Analyze Risk'}
                    </button>
                </form>
            </div>

            {/* Predictions Feed */}
            <div className="space-y-4">
                {loading && predictions.length === 0 ? (
                    <div className="text-center opacity-50 text-sm py-8">Loading predictions...</div>
                ) : predictions.length === 0 ? (
                    <div className="text-center opacity-50 text-sm py-8 border border-vscode-border border-dashed rounded-lg bg-vscode-sidebar">
                        No conflict predictions found. Everything looks safe!
                    </div>
                ) : (
                    predictions.map((pred, i) => (
                        <div key={pred.id || i} className="bg-vscode-sidebar border border-vscode-border rounded-lg p-5 shadow-sm">
                            <div className="flex justify-between items-start mb-4">
                                <div className="flex gap-3 items-center">
                                    <div className={`px-2.5 py-1 text-xs font-bold rounded flex items-center gap-1 ${getSeverityStyle(pred.severity)}`}>
                                        <AlertTriangle className="w-3 h-3" />
                                        {pred.severity} RISK ({(pred.conflictProbability * 100).toFixed(1)}%)
                                    </div>
                                    <div className="text-xs opacity-60">
                                        Predicted: {new Date(pred.predictedAt).toLocaleString()}
                                    </div>
                                </div>
                            </div>

                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 mb-4">
                                <div className="bg-vscode-bg border border-vscode-border rounded p-3">
                                    <div className="text-xs opacity-70 mb-1 flex items-center gap-1"><GitMerge className="w-3 h-3" /> Branches</div>
                                    <div className="font-mono text-sm">{pred.sourceBranch} → {pred.targetBranch}</div>
                                </div>
                                {pred.recommendation && (
                                    <div className="bg-vscode-bg border border-vscode-border rounded p-3">
                                        <div className="text-xs opacity-70 mb-1 flex items-center gap-1"><Users className="w-3 h-3" /> AI Recommendation</div>
                                        <div className="text-sm font-medium">{pred.recommendation}</div>
                                    </div>
                                )}
                            </div>

                            {pred.overlappingFiles && pred.overlappingFiles.length > 0 && (
                                <div>
                                    <div className="text-xs font-semibold opacity-70 mb-2 mt-4 uppercase tracking-wider flex items-center gap-1">
                                        <FileCode className="w-3 h-3" /> Overlapping Files
                                    </div>
                                    <div className="space-y-2">
                                        {pred.overlappingFiles.map((file, j) => (
                                            <div key={j} className="flex justify-between items-center bg-vscode-bg px-3 py-1.5 rounded border border-vscode-border border-l-2 border-l-vscode-warning">
                                                <span className="font-mono text-xs">{file.filePath}</span>
                                                <span className="text-xs opacity-70">{(file.overlapPercent * 100).toFixed(0)}% code overlap</span>
                                            </div>
                                        ))}
                                    </div>
                                </div>
                            )}
                        </div>
                    ))
                )}
            </div>
        </div>
    );
};

export default ConflictDashboard;
