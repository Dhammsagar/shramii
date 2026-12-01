import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { renderWithAuth } from '../../test/renderWithAuth';
import type { User } from '../../types';
import LoginPage from './LoginPage';

function renderLogin(login: (email: string, password: string) => Promise<User>) {
  return renderWithAuth(
    <MemoryRouter initialEntries={['/login']}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/customer" element={<h1>Customer home</h1>} />
      </Routes>
    </MemoryRouter>,
    { login },
  );
}

describe('LoginPage', () => {
  it('shows validation errors and does not call the API when fields are empty', async () => {
    const login = vi.fn<(email: string, password: string) => Promise<User>>();
    renderLogin(login);

    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));

    expect(screen.getByText('Email is required')).toBeInTheDocument();
    expect(screen.getByText('Password is required')).toBeInTheDocument();
    expect(login).not.toHaveBeenCalled();
  });

  it('rejects an invalid email format', async () => {
    const login = vi.fn<(email: string, password: string) => Promise<User>>();
    renderLogin(login);

    await userEvent.type(screen.getByLabelText('Email'), 'not-an-email');
    await userEvent.type(screen.getByLabelText('Password'), 'Secret@123');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));

    expect(screen.getByText('Enter a valid email')).toBeInTheDocument();
    expect(login).not.toHaveBeenCalled();
  });

  it('logs in and redirects a customer to the customer dashboard', async () => {
    const login = vi
      .fn<(email: string, password: string) => Promise<User>>()
      .mockResolvedValue({ id: 4, name: 'Asha', email: 'asha@test.com', role: 'CUSTOMER' });
    renderLogin(login);

    await userEvent.type(screen.getByLabelText('Email'), 'asha@test.com');
    await userEvent.type(screen.getByLabelText('Password'), 'Secret@123');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));

    expect(login).toHaveBeenCalledWith('asha@test.com', 'Secret@123');
    expect(await screen.findByText('Customer home')).toBeInTheDocument();
  });

  it('shows the server error when login fails', async () => {
    const login = vi
      .fn<(email: string, password: string) => Promise<User>>()
      .mockRejectedValue(new Error('Invalid email or password'));
    renderLogin(login);

    await userEvent.type(screen.getByLabelText('Email'), 'asha@test.com');
    await userEvent.type(screen.getByLabelText('Password'), 'wrong');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password');
  });
});
