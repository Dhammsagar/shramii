import { useState, type ChangeEvent, type FormEvent } from 'react';
import { getErrorMessage } from '../../api/client';
import { createOrder } from '../../api/orders';
import { ErrorMessage } from '../../components/Feedback';
import type { Order } from '../../types';

interface Form {
  description: string;
  pickupAddress: string;
  deliveryAddress: string;
  amount: string;
}

const EMPTY: Form = { description: '', pickupAddress: '', deliveryAddress: '', amount: '' };

function validate(form: Form): string | null {
  if (!form.description.trim() || !form.pickupAddress.trim() || !form.deliveryAddress.trim()) {
    return 'All fields are required';
  }
  const amount = Number(form.amount);
  if (!Number.isFinite(amount) || amount < 1 || amount > 100000) {
    return 'Amount must be between ₹1 and ₹1,00,000';
  }
  if (!/^\d+(\.\d{1,2})?$/.test(form.amount)) {
    return 'Amount can have at most 2 decimal places';
  }
  return null;
}

export default function CreateOrderForm({ onCreated }: { onCreated: (order: Order) => void }) {
  const [form, setForm] = useState<Form>(EMPTY);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const update = (field: keyof Form) => (e: ChangeEvent<HTMLInputElement>) =>
    setForm((prev) => ({ ...prev, [field]: e.target.value }));

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    const validationError = validate(form);
    setError(validationError);
    if (validationError) return;

    setSubmitting(true);
    try {
      const order = await createOrder({
        description: form.description.trim(),
        pickupAddress: form.pickupAddress.trim(),
        deliveryAddress: form.deliveryAddress.trim(),
        amount: Number(form.amount),
      });
      setForm(EMPTY);
      onCreated(order);
    } catch (e) {
      setError(getErrorMessage(e));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form className="card order-form" onSubmit={handleSubmit} noValidate>
      <h3>Create an order</h3>
      <ErrorMessage message={error} />
      <div className="grid">
        <input placeholder="What are we delivering?" value={form.description} onChange={update('description')} aria-label="Description" />
        <input placeholder="Pickup address" value={form.pickupAddress} onChange={update('pickupAddress')} aria-label="Pickup address" />
        <input placeholder="Delivery address" value={form.deliveryAddress} onChange={update('deliveryAddress')} aria-label="Delivery address" />
        <input placeholder="Amount (₹)" inputMode="decimal" value={form.amount} onChange={update('amount')} aria-label="Amount" />
      </div>
      <button className="btn btn-primary" type="submit" disabled={submitting}>
        {submitting ? 'Creating...' : 'Create order'}
      </button>
    </form>
  );
}
