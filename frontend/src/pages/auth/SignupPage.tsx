import { useState, type ChangeEvent, type FormEvent } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { getErrorMessage } from '../../api/client';
import { ErrorMessage } from '../../components/Feedback';
import { useAuth } from '../../context/useAuth';
import { homePath } from '../../routes/homePath';
import { validateEmail, validatePassword } from './validation';

interface Form {
  name: string;
  email: string;
  password: string;
  confirm: string;
}

type Errors = Partial<Record<keyof Form, string | null>>;

function validate(form: Form): Errors {
  return {
    name: form.name.trim() ? null : 'Name is required',
    email: validateEmail(form.email),
    password: validatePassword(form.password, 8),
    confirm: form.password === form.confirm ? null : 'Passwords do not match',
  };
}

export default function SignupPage() {
  const { user, signup } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState<Form>({ name: '', email: '', password: '', confirm: '' });
  const [errors, setErrors] = useState<Errors>({});
  const [serverError, setServerError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (user) {
    return <Navigate to={homePath(user.role)} replace />;
  }

  const update = (field: keyof Form) => (e: ChangeEvent<HTMLInputElement>) =>
    setForm((prev) => ({ ...prev, [field]: e.target.value }));

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    const fieldErrors = validate(form);
    setErrors(fieldErrors);
    if (Object.values(fieldErrors).some(Boolean)) return;

    setSubmitting(true);
    setServerError(null);
    try {
      const created = await signup(form.name.trim(), form.email.trim(), form.password);
      navigate(homePath(created.role), { replace: true });
    } catch (error) {
      setServerError(getErrorMessage(error));
      setSubmitting(false);
    }
  };

  const fields: { key: keyof Form; label: string; type: string; autoComplete: string }[] = [
    { key: 'name', label: 'Full name', type: 'text', autoComplete: 'name' },
    { key: 'email', label: 'Email', type: 'email', autoComplete: 'email' },
    { key: 'password', label: 'Password (min 8 characters)', type: 'password', autoComplete: 'new-password' },
    { key: 'confirm', label: 'Confirm password', type: 'password', autoComplete: 'new-password' },
  ];

  return (
    <div className="auth-page">
      <form className="card auth-card" onSubmit={handleSubmit} noValidate>
        <h1>Create account</h1>
        <p className="muted">Sign up as a customer</p>
        <ErrorMessage message={serverError} />

        {fields.map(({ key, label, type, autoComplete }) => (
          <div key={key} className="field">
            <label htmlFor={key}>{label}</label>
            <input id={key} type={type} value={form[key]} onChange={update(key)} autoComplete={autoComplete} />
            {errors[key] && <span className="field-error">{errors[key]}</span>}
          </div>
        ))}

        <button className="btn btn-primary" type="submit" disabled={submitting}>
          {submitting ? 'Creating account...' : 'Sign up'}
        </button>
        <p className="muted">
          Already registered? <Link to="/login">Log in</Link>
        </p>
      </form>
    </div>
  );
}
