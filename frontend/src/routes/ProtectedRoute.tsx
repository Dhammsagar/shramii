import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/useAuth';
import type { Role } from '../types';
import { homePath } from './homePath';

interface Props {
  roles: Role[];
}

/**
 * UI guard only. The real protection is on the backend (@PreAuthorize),
 * this just keeps users away from screens they cannot use.
 */
export default function ProtectedRoute({ roles }: Props) {
  const { user } = useAuth();
  const location = useLocation();

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  if (!roles.includes(user.role)) {
    return <Navigate to={homePath(user.role)} replace />;
  }
  return <Outlet />;
}
