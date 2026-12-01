export type Role = 'ADMIN' | 'AGENT' | 'CUSTOMER';

export type OrderStatus = 'CREATED' | 'PAID' | 'ASSIGNED' | 'DELIVERED';

export interface User {
  id: number;
  name: string;
  email: string;
  role: Role;
}

export interface AuthResponse {
  token: string;
  user: User;
}

export interface Order {
  id: number;
  description: string;
  pickupAddress: string;
  deliveryAddress: string;
  amount: number;
  status: OrderStatus;
  customerId: number;
  customerName: string;
  agentId: number | null;
  agentName: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface Agent {
  id: number;
  name: string;
  email: string;
  available: boolean;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface CreateOrderPayload {
  description: string;
  pickupAddress: string;
  deliveryAddress: string;
  amount: number;
}

export interface PaymentOrder {
  razorpayOrderId: string;
  amount: number;
  currency: string;
  keyId: string;
}

export interface VerifyPaymentPayload {
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}

export interface LatLng {
  lat: number;
  lng: number;
}

export interface LocationUpdate extends LatLng {
  orderId: number;
  timestamp: string;
}

export interface ApiErrorBody {
  status: number;
  error: string;
  message: string;
  timestamp: string;
}
