import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { getErrorMessage } from '../../api/client';
import { getLatestLocation, getOrder } from '../../api/orders';
import { createStompClient } from '../../api/socket';
import { EmptyState, ErrorMessage, Loader } from '../../components/Feedback';
import LiveMap from '../../components/LiveMap';
import StatusBadge from '../../components/StatusBadge';
import { useAuth } from '../../context/useAuth';
import type { LatLng, LocationUpdate, Order } from '../../types';

export default function TrackOrderPage() {
  const { orderId } = useParams();
  const id = Number(orderId);
  const { token } = useAuth();
  const [order, setOrder] = useState<Order | null>(null);
  const [position, setPosition] = useState<LatLng | null>(null);
  const [lastUpdate, setLastUpdate] = useState<string | null>(null);
  const [connected, setConnected] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // 1. Load order details and the last known position
  useEffect(() => {
    let cancelled = false;
    Promise.all([getOrder(id), getLatestLocation(id)])
      .then(([loadedOrder, latest]) => {
        if (cancelled) return;
        setOrder(loadedOrder);
        if (latest) {
          setPosition({ lat: latest.lat, lng: latest.lng });
          setLastUpdate(latest.timestamp);
        }
      })
      .catch((e: unknown) => !cancelled && setError(getErrorMessage(e)));
    return () => {
      cancelled = true;
    };
  }, [id]);

  // 2. Subscribe to live updates only while the order is out for delivery
  const isLive = order?.status === 'ASSIGNED';
  useEffect(() => {
    if (!isLive || !token) return;
    const client = createStompClient(token);
    client.onConnect = () => {
      setConnected(true);
      client.subscribe(`/topic/order/${id}`, (message) => {
        const update = JSON.parse(message.body) as LocationUpdate;
        setPosition({ lat: update.lat, lng: update.lng });
        setLastUpdate(update.timestamp);
      });
    };
    client.onWebSocketClose = () => setConnected(false);
    client.onStompError = (frame) => setError(frame.headers.message ?? 'Live connection error');
    client.activate();

    return () => {
      void client.deactivate(); // close the socket when leaving the page
    };
  }, [isLive, id, token]);

  if (error) return <ErrorMessage message={error} />;
  if (!order) return <Loader text="Loading order..." />;

  return (
    <div className="dashboard">
      <Link to="/customer">← Back to my orders</Link>
      <h2>
        Tracking order #{order.id} <StatusBadge status={order.status} />
      </h2>
      <p className="muted">
        {order.description} · {order.pickupAddress} → {order.deliveryAddress} · Agent: {order.agentName ?? '—'}
      </p>

      {order.status === 'DELIVERED' && <EmptyState text="This order has been delivered." />}
      {isLive && (
        <p className="muted">
          {connected ? 'Live connection active' : 'Connecting...'}
          {lastUpdate && ` · last update ${new Date(lastUpdate).toLocaleTimeString()}`}
        </p>
      )}
      {position ? (
        <LiveMap position={position} />
      ) : (
        isLive && <EmptyState text="Waiting for the agent to share location..." />
      )}
      {!isLive && order.status !== 'DELIVERED' && <EmptyState text="Tracking starts once an agent is assigned." />}
    </div>
  );
}
