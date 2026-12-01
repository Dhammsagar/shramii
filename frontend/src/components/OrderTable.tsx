import { memo, type ReactNode } from 'react';
import type { Order } from '../types';
import { EmptyState } from './Feedback';
import StatusBadge from './StatusBadge';

interface Props {
  orders: Order[];
  showCustomer?: boolean;
  renderActions?: (order: Order) => ReactNode;
}

const currency = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });

/** memo: re-renders only when the orders array or the action renderer changes. */
function OrderTable({ orders, showCustomer = false, renderActions }: Props) {
  if (orders.length === 0) {
    return <EmptyState text="No orders yet." />;
  }

  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            <th>#</th>
            <th>Item</th>
            <th>Route</th>
            <th>Amount</th>
            <th>Status</th>
            {showCustomer && <th>Customer</th>}
            <th>Agent</th>
            {renderActions && <th>Action</th>}
          </tr>
        </thead>
        <tbody>
          {orders.map((order) => (
            <tr key={order.id}>
              <td>{order.id}</td>
              <td>{order.description}</td>
              <td>
                {order.pickupAddress} → {order.deliveryAddress}
              </td>
              <td>{currency.format(order.amount)}</td>
              <td>
                <StatusBadge status={order.status} />
              </td>
              {showCustomer && <td>{order.customerName}</td>}
              <td>{order.agentName ?? '—'}</td>
              {renderActions && <td>{renderActions(order)}</td>}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default memo(OrderTable);
