import type { Order, PaymentOrder, User, VerifyPaymentPayload } from '../types';
import { api } from './client';

const CHECKOUT_SCRIPT = 'https://checkout.razorpay.com/v1/checkout.js';

interface RazorpaySuccess {
  razorpay_order_id: string;
  razorpay_payment_id: string;
  razorpay_signature: string;
}

interface RazorpayFailure {
  error: { description: string };
}

interface RazorpayOptions {
  key: string;
  amount: number;
  currency: string;
  order_id: string;
  name: string;
  description: string;
  prefill: { name: string; email: string };
  handler: (response: RazorpaySuccess) => void;
  modal: { ondismiss: () => void };
}

interface RazorpayInstance {
  open: () => void;
  on: (event: 'payment.failed', callback: (response: RazorpayFailure) => void) => void;
}

declare global {
  interface Window {
    Razorpay?: new (options: RazorpayOptions) => RazorpayInstance;
  }
}

export async function createPaymentOrder(orderId: number): Promise<PaymentOrder> {
  const { data } = await api.post<PaymentOrder>('/payments/create-order', { orderId });
  return data;
}

export async function verifyPayment(payload: VerifyPaymentPayload): Promise<Order> {
  const { data } = await api.post<Order>('/payments/verify', payload);
  return data;
}

/** Loads Razorpay's checkout script only when the user actually clicks "Pay". */
function loadCheckoutScript(): Promise<void> {
  if (window.Razorpay) return Promise.resolve();
  return new Promise((resolve, reject) => {
    const script = document.createElement('script');
    script.src = CHECKOUT_SCRIPT;
    script.onload = () => resolve();
    script.onerror = () => reject(new Error('Could not load Razorpay checkout'));
    document.body.appendChild(script);
  });
}

/** Opens the Razorpay popup. Resolves with Razorpay's signed response; rejects if the user closes it. */
async function openCheckout(paymentOrder: PaymentOrder, orderId: number, user: User): Promise<RazorpaySuccess> {
  await loadCheckoutScript();
  const Razorpay = window.Razorpay;
  if (!Razorpay) throw new Error('Razorpay checkout is unavailable');

  return new Promise((resolve, reject) => {
    let lastError: string | null = null;
    const checkout = new Razorpay({
      key: paymentOrder.keyId,
      amount: paymentOrder.amount,
      currency: paymentOrder.currency,
      order_id: paymentOrder.razorpayOrderId,
      name: 'Shramii',
      description: `Order #${orderId}`,
      prefill: { name: user.name, email: user.email },
      handler: resolve,
      modal: { ondismiss: () => reject(new Error(lastError ?? 'Payment cancelled')) },
    });
    // The popup stays open after a failure so the user can retry; remember the reason.
    checkout.on('payment.failed', (response) => {
      lastError = `Payment failed: ${response.error.description}`;
    });
    checkout.open();
  });
}

/** Full flow: backend order -> Razorpay popup -> backend signature verification. */
export async function payForOrder(order: Order, user: User): Promise<Order> {
  const paymentOrder = await createPaymentOrder(order.id);
  const result = await openCheckout(paymentOrder, order.id, user);
  return verifyPayment({
    razorpayOrderId: result.razorpay_order_id,
    razorpayPaymentId: result.razorpay_payment_id,
    razorpaySignature: result.razorpay_signature,
  });
}
