/**
 * VS Code Webview API wrapper.
 * This class abstracts the `acquireVsCodeApi()` interactions.
 */
class VSCodeAPIWrapper {
    private readonly vsCodeApi: any;

    constructor() {
        // Check if running inside VS Code Webview
        if (typeof acquireVsCodeApi === 'function') {
            this.vsCodeApi = acquireVsCodeApi();
        } else {
            // Mock for standard browser testing
            this.vsCodeApi = {
                postMessage: (message: any) => {
                    console.log('[Mock VSCode API] postMessage called:', message);
                },
                getState: () => {
                    console.log('[Mock VSCode API] getState called');
                    return {};
                },
                setState: (state: any) => {
                    console.log('[Mock VSCode API] setState called with:', state);
                }
            };
        }
    }

    /**
     * Post a message to the extension host.
     */
    public postMessage(message: any) {
        this.vsCodeApi.postMessage(message);
    }

    /**
     * Get persistent state.
     */
    public getState() {
        return this.vsCodeApi.getState();
    }

    /**
     * Set persistent state.
     */
    public setState(state: any) {
        this.vsCodeApi.setState(state);
    }

    /**
     * Send telemetry an activity action from webview to extension.
     */
    public logActivity(file: string, action: string, branch?: string) {
        this.postMessage({
            type: 'FILE_ACTIVITY',
            payload: {
                file,
                action,
                branch
            }
        });
    }
}

// Export a singleton instance
export const vscodeApi = new VSCodeAPIWrapper();
