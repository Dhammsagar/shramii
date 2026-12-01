import { screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { renderWithAuth } from '../test/renderWithAuth';
import type { User } from '../types';
import ProtectedRoute from './ProtectedRoute';

function renderAdminRoute(user: User | null) {
  renderWithAuth(
    <MemoryRouter initialEntries={['/admin']}>
      <Routes>
        <Route path="/login" element={<p>Login page</p>} />
        <Route path="/customer" element={<p>Customer page</p>} />
        <Route element={<ProtectedRoute roles={['ADMIN']} />}>
          <Route path="/admin" element={<p>Admin page</p>} />
        </Route>
      </Routes>
    </MemoryRouter>,
    { user },
  );
}

describe('ProtectedRoute', () => {
  it('redirects a logged-out user to /login', () => {
    renderAdminRoute(null);
    expect(screen.getByText('Login page')).toBeInTheDocument();
    expect(screen.queryByText('Admin page')).not.toBeInTheDocument();
  });

  it('redirects a customer who types the admin URL to their own dashboard', () => {
    renderAdminRoute({ id: 4, name: 'Asha', email: 'a@test.com', role: 'CUSTOMER' });
    expect(screen.getByText('Customer page')).toBeInTheDocument();
    expect(screen.queryByText('Admin page')).not.toBeInTheDocument();
  });

  it('shows the page for the correct role', () => {
    renderAdminRoute({ id: 1, name: 'Admin', email: 'admin@test.com', role: 'ADMIN' });
    expect(screen.getByText('Admin page')).toBeInTheDocument();
  });
});
