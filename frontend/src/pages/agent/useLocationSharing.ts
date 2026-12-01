import { useEffect, useState } from 'react';
import { createStompClient } from '../../api/socket';
import type { ApiErrorBody, LatLng } from '../../types';
import { simulatedPoint } from './simulatedRoute';

const SEND_INTERVAL_MS = 3000;

/**
 * While orderId is not null: connects to STOMP and sends a location to /app/location every 3 s.
 * Cleanup (orderId changes or component unmounts) stops the timer and closes the socket.
 */
export function useLocationSharing(orderId: number | null, token: string | null) {
  const [connected, setConnected] = useState(false);
  const [lastSent, setLastSent] = useState<LatLng | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (orderId === null || !token) return;

    const client = createStompClient(token);
    let timer: number | undefined;
    let step = 0;

    const stopTimer = () => {
      if (timer !== undefined) window.clearInterval(timer);
      timer = undefined;
    };

    const sendNext = () => {
      if (!client.connected) return;
      const point = simulatedPoint(step++);
      client.publish({ destination: '/app/location', body: JSON.stringify({ orderId, ...point }) });
      setLastSent(point);
    };

    client.onConnect = () => {
      setConnected(true);
      setError(null);
      client.subscribe('/user/queue/errors', (message) => {
        setError((JSON.parse(message.body) as ApiErrorBody).message);
      });
      stopTimer(); // avoid two timers after a reconnect
      sendNext();
      timer = window.setInterval(sendNext, SEND_INTERVAL_MS);
    };
    client.onWebSocketClose = () => {
      setConnected(false);
      stopTimer();
    };
    client.onStompError = (frame) => setError(frame.headers.message ?? 'Live connection error');

    client.activate();

    return () => {
      stopTimer();
      void client.deactivate();
      setConnected(false);
    };
  }, [orderId, token]);

  return { connected, lastSent, error };
}
