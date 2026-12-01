import { useCallback, useState } from 'react';
import { getErrorMessage } from '../../api/client';
import { getAgentOrders, markDelivered } from '../../api/orders';
import { ErrorMessage, Loader, SuccessMessage } from '../../components/Feedback';
import OrderTable from '../../components/OrderTable';
import Pagination from '../../components/Pagination';
import { useAuth } from '../../context/useAuth';
import { usePagedData } from '../../hooks/usePagedData';
import type { Order } from '../../types';
import { useLocationSharing } from './useLocationSharing';

export default function AgentDashboard() {
  const { token } = useAuth();
  const orders = usePagedData(getAgentOrders);
  const [sharingOrderId, setSharingOrderId] = useState<number | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const sharing = useLocationSharing(sharingOrderId, token);

  const { reload } = orders;
  const handleDelivered = useCallback(
    async (orderId: number) => {
      setActionError(null);
      try {
        await markDelivered(orderId);
        setSharingOrderId((current) => (current === orderId ? null : current));
        setMessage(`Order #${orderId} marked as delivered`);
        await reload();
      } catch (e) {
        setActionError(getErrorMessage(e));
      }
    },
    [reload],
  );

  const renderActions = useCallback(
    (order: Order) => {
      if (order.status !== 'ASSIGNED') {
        return <span className="muted">Completed</span>;
      }
      const isSharing = sharingOrderId === order.id;
      return (
        <div className="inline-form">
          <button
            className={isSharing ? 'btn btn-light' : 'btn btn-primary'}
            onClick={() => setSharingOrderId(isSharing ? null : order.id)}
          >
            {isSharing ? 'Stop sharing' : 'Share location'}
          </button>
          <button className="btn btn-success" onClick={() => void handleDelivered(order.id)}>
            Mark delivered
          </button>
        </div>
      );
    },
    [sharingOrderId, handleDelivered],
  );

  return (
    <div className="dashboard">
      <h2>Agent dashboard</h2>
      <SuccessMessage message={message} />
      <ErrorMessage message={actionError ?? sharing.error} />

      {sharingOrderId !== null && (
        <div className="card live-panel">
          <strong>Order #{sharingOrderId}:</strong>{' '}
          {sharing.connected ? 'sharing live location every 3 seconds' : 'connecting...'}
          {sharing.lastSent && (
            <span className="muted">
              {' '}
              · last sent {sharing.lastSent.lat}, {sharing.lastSent.lng}
            </span>
          )}
        </div>
      )}

      <section className="card">
        <h3>My assigned orders</h3>
        <ErrorMessage message={orders.error} />
        {orders.loading && !orders.data ? (
          <Loader />
        ) : (
          orders.data && (
            <>
              <OrderTable orders={orders.data.content} showCustomer renderActions={renderActions} />
              <Pagination page={orders.page} totalPages={orders.data.totalPages} onChange={orders.setPage} />
            </>
          )
        )}
      </section>
    </div>
  );
}
