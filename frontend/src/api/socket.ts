import { Client } from '@stomp/stompjs';

/** STOMP client over a plain WebSocket. The JWT is sent in the CONNECT frame. */
export function createStompClient(token: string): Client {
  return new Client({
    brokerURL: import.meta.env.VITE_WS_URL ?? 'ws://localhost:8080/ws',
    connectHeaders: { Authorization: `Bearer ${token}` },
    reconnectDelay: 5000,
    heartbeatIncoming: 10_000,
    heartbeatOutgoing: 10_000,
  });
}
