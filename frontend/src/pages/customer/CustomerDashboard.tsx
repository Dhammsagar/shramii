import { useCallback, useState } from 'react';
import { Link } from 'react-router-dom';
import { getErrorMessage } from '../../api/client';
import { getMyOrders } from '../../api/orders';
import { payForOrder } from '../../api/payments';
import { ErrorMessage, Loader, SuccessMessage } from '../../components/Feedback';
import OrderTable from '../../components/OrderTable';
import Pagination from '../../components/Pagination';
import { useAuth } from '../../context/useAuth';
import { usePagedData } from '../../hooks/usePagedData';
import type { Order } from '../../types';
import CreateOrderForm from './CreateOrderForm';

export default function CustomerDashboard() {
  const { user } = useAuth();
  const orders = usePagedData(getMyOrders);
  const [payingId, setPayingId] = useState<number | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const { reload } = orders;

  const handleCreated = useCallback(
    (order: Order) => {
      setMessage(`Order #${order.id} created. Complete the payment to continue.`);
      void reload();
    },
    [reload],
  );

  const handlePay = useCallback(
    async (order: Order) => {
      if (!user) return;
      setPayingId(order.id);
      setError(null);
      setMessage(null);
      try {
        const paid = await payForOrder(order, user);
        setMessage(`Payment verified. Order #${paid.id} is now ${paid.status}.`);
        await reload();
      } catch (e) {
        setError(getErrorMessage(e));
      } finally {
        setPayingId(null);
      }
    },
    [user, reload],
  );

  const renderActions = useCallback(
    (order: Order) => {
      switch (order.status) {
        case 'CREATED':
          return (
            <button className="btn btn-primary" disabled={payingId !== null} onClick={() => void handlePay(order)}>
              {payingId === order.id ? 'Processing...' : 'Pay now'}
            </button>
          );
        case 'PAID':
          return <span className="muted">Paid · waiting for agent</span>;
        case 'ASSIGNED':
          return (
            <Link className="btn btn-success" to={`/customer/track/${order.id}`}>
              Track live
            </Link>
          );
        case 'DELIVERED':
          return <span className="muted">Paid · delivered</span>;
      }
    },
    [payingId, handlePay],
  );

  return (
    <div className="dashboard">
      <h2>My orders</h2>
      <SuccessMessage message={message} />
      <ErrorMessage message={error} />

      <CreateOrderForm onCreated={handleCreated} />

      <section className="card">
        <h3>Order history</h3>
        <ErrorMessage message={orders.error} />
        {orders.loading && !orders.data ? (
          <Loader />
        ) : (
          orders.data && (
            <>
              <OrderTable orders={orders.data.content} renderActions={renderActions} />
              <Pagination page={orders.page} totalPages={orders.data.totalPages} onChange={orders.setPage} />
            </>
          )
        )}
      </section>
    </div>
  );
}
