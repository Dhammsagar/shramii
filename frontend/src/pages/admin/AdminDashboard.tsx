import { useCallback, useEffect, useState } from 'react';
import { getErrorMessage } from '../../api/client';
import { assignAgent, getAgents, getAllOrders } from '../../api/orders';
import { ErrorMessage, Loader, SuccessMessage } from '../../components/Feedback';
import OrderTable from '../../components/OrderTable';
import Pagination from '../../components/Pagination';
import { usePagedData } from '../../hooks/usePagedData';
import type { Agent, Order } from '../../types';

interface AssignProps {
  order: Order;
  agents: Agent[];
  onAssign: (orderId: number, agentId: number) => Promise<void>;
}

function AssignControl({ order, agents, onAssign }: AssignProps) {
  const [agentId, setAgentId] = useState('');
  const [busy, setBusy] = useState(false);

  if (order.status !== 'PAID') {
    return <span className="muted">{order.status === 'CREATED' ? 'Awaiting payment' : '—'}</span>;
  }

  const submit = async () => {
    setBusy(true);
    await onAssign(order.id, Number(agentId));
    setBusy(false);
  };

  return (
    <div className="inline-form">
      <select value={agentId} onChange={(e) => setAgentId(e.target.value)} aria-label={`Agent for order ${order.id}`}>
        <option value="">Select agent</option>
        {agents.map((agent) => (
          <option key={agent.id} value={agent.id}>
            {agent.name} {agent.available ? '' : '(busy)'}
          </option>
        ))}
      </select>
      <button className="btn btn-primary" disabled={!agentId || busy} onClick={submit}>
        {busy ? 'Assigning...' : 'Assign'}
      </button>
    </div>
  );
}

export default function AdminDashboard() {
  const orders = usePagedData(getAllOrders);
  const [agents, setAgents] = useState<Agent[]>([]);
  const [agentsError, setAgentsError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const loadAgents = useCallback(async () => {
    try {
      setAgents((await getAgents()).content);
    } catch (e) {
      setAgentsError(getErrorMessage(e));
    }
  }, []);

  useEffect(() => {
    void loadAgents();
  }, [loadAgents]);

  const { reload } = orders;
  const handleAssign = useCallback(
    async (orderId: number, agentId: number) => {
      setActionError(null);
      setMessage(null);
      try {
        const updated = await assignAgent(orderId, agentId);
        setMessage(`Order #${updated.id} assigned to ${updated.agentName}`);
        await Promise.all([reload(), loadAgents()]);
      } catch (e) {
        setActionError(getErrorMessage(e));
      }
    },
    [reload, loadAgents],
  );

  // stable function -> OrderTable (memo) does not re-render without a reason
  const renderActions = useCallback(
    (order: Order) => <AssignControl order={order} agents={agents} onAssign={handleAssign} />,
    [agents, handleAssign],
  );

  return (
    <div className="dashboard">
      <h2>Admin dashboard</h2>
      <SuccessMessage message={message} />
      <ErrorMessage message={actionError} />

      <section className="card">
        <h3>All orders</h3>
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

      <section className="card">
        <h3>Delivery agents</h3>
        <ErrorMessage message={agentsError} />
        <ul className="agent-list">
          {agents.map((agent) => (
            <li key={agent.id}>
              <span>
                {agent.name} <span className="muted">({agent.email})</span>
              </span>
              <span className={agent.available ? 'badge badge-paid' : 'badge badge-assigned'}>
                {agent.available ? 'Available' : 'On delivery'}
              </span>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
