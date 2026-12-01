import type { Role } from '../types';

export function homePath(role: Role): string {
  switch (role) {
    case 'ADMIN':
      return '/admin';
    case 'AGENT':
      return '/agent';
    case 'CUSTOMER':
      return '/customer';
  }
}
