import type { Agent, CreateOrderPayload, LocationUpdate, Order, Page } from '../types';
import { api } from './client';

const PAGE_SIZE = 10;

// ----- customer -----
export async function createOrder(payload: CreateOrderPayload): Promise<Order> {
  const { data } = await api.post<Order>('/orders', payload);
  return data;
}

export async function getMyOrders(page: number): Promise<Page<Order>> {
  const { data } = await api.get<Page<Order>>('/orders/my', { params: { page, size: PAGE_SIZE } });
  return data;
}

export async function getOrder(id: number): Promise<Order> {
  const { data } = await api.get<Order>(`/orders/${id}`);
  return data;
}

/** Returns null when the agent has not sent any location yet (HTTP 204). */
export async function getLatestLocation(id: number): Promise<LocationUpdate | null> {
  const response = await api.get<LocationUpdate | ''>(`/orders/${id}/location`);
  return response.status === 204 || response.data === '' ? null : response.data;
}

// ----- admin -----
export async function getAllOrders(page: number): Promise<Page<Order>> {
  const { data } = await api.get<Page<Order>>('/admin/orders', { params: { page, size: PAGE_SIZE } });
  return data;
}

export async function getAgents(): Promise<Page<Agent>> {
  const { data } = await api.get<Page<Agent>>('/admin/agents', { params: { size: 50 } });
  return data;
}

export async function assignAgent(orderId: number, agentId: number): Promise<Order> {
  const { data } = await api.patch<Order>(`/admin/orders/${orderId}/assign`, { agentId });
  return data;
}

// ----- agent -----
export async function getAgentOrders(page: number): Promise<Page<Order>> {
  const { data } = await api.get<Page<Order>>('/agent/orders', { params: { page, size: PAGE_SIZE } });
  return data;
}

export async function markDelivered(orderId: number): Promise<Order> {
  const { data } = await api.patch<Order>(`/agent/orders/${orderId}/deliver`);
  return data;
}
