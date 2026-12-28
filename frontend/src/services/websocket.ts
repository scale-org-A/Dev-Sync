class WebSocketService {
    private socket: WebSocket | null = null;
    private listeners: Map<string, Function[]> = new Map();
    private reconnectAttempts = 0;
    private maxReconnectAttempts = 5;

    connect() {
        if (this.socket && (this.socket.readyState === WebSocket.OPEN || this.socket.readyState === WebSocket.CONNECTING)) {
            return;
        }

        // Connect to Spring Boot WebSocket proxy
        const WS_URL = import.meta.env.VITE_WS_URL || 'ws://localhost:8080/ws';
        this.socket = new WebSocket(WS_URL);

        this.socket.onopen = () => {
            console.log('WebSocket connected');
            this.reconnectAttempts = 0;
        };

        this.socket.onmessage = (event) => {
            try {
                const data = JSON.parse(event.data);
                if (data.type) {
                    this.notifyListeners(data.type, data.payload || data);
                } else {
                    // generic fallback
                    this.notifyListeners('PREDICTION_UPDATE', data);
                }
            } catch (err) {
                console.error('Error parsing WS message', err);
            }
        };

        this.socket.onclose = () => {
            console.log('WebSocket disconnected');
            this.attemptReconnect();
        };

        this.socket.onerror = (error) => {
            console.error('WebSocket error:', error);
        };
    }

    private attemptReconnect() {
        if (this.reconnectAttempts < this.maxReconnectAttempts) {
            setTimeout(() => {
                console.log(`Attempting reconnect ${this.reconnectAttempts + 1}/${this.maxReconnectAttempts}`);
                this.reconnectAttempts++;
                this.connect();
            }, 5000);
        }
    }

    subscribe(type: string, callback: Function) {
        if (!this.listeners.has(type)) {
            this.listeners.set(type, []);
        }
        this.listeners.get(type)!.push(callback);

        // Return un-subscribe function
        return () => {
            const callbacks = this.listeners.get(type) || [];
            this.listeners.set(type, callbacks.filter(cb => cb !== callback));
        };
    }

    private notifyListeners(type: string, data: any) {
        const callbacks = this.listeners.get(type) || [];
        callbacks.forEach(cb => cb(data));
    }

    disconnect() {
        if (this.socket) {
            this.socket.close();
            this.socket = null;
        }
    }
}

export const wsService = new WebSocketService();
