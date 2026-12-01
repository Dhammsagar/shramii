import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import type { Order } from '../types';
import OrderTable from './OrderTable';

const order: Order = {
  id: 12,
  description: 'Laptop',
  pickupAddress: 'Kothrud',
  deliveryAddress: 'Baner',
  amount: 499.5,
  status: 'ASSIGNED',
  customerId: 4,
  customerName: 'Asha',
  agentId: 2,
  agentName: 'Ravi Agent',
  createdAt: '2026-12-01T10:00:00Z',
  updatedAt: '2026-12-01T10:05:00Z',
};

describe('OrderTable', () => {
  it('renders one row per order with status and agent', () => {
    render(<OrderTable orders={[order]} renderActions={() => <button>Track</button>} />);

    expect(screen.getByText('Laptop')).toBeInTheDocument();
    expect(screen.getByText('ASSIGNED')).toBeInTheDocument();
    expect(screen.getByText('Ravi Agent')).toBeInTheDocument();
    expect(screen.getByText('₹499.50')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Track' })).toBeInTheDocument();
  });

  it('shows an empty state when there are no orders', () => {
    render(<OrderTable orders={[]} />);
    expect(screen.getByText('No orders yet.')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });
});
