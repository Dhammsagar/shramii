import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/useAuth';
import { homePath } from '../routes/homePath';

export default function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <>
      <header className="navbar">
        <span className="brand">Shramii</span>
        {user && (
          <nav>
            <NavLink to={homePath(user.role)}>Dashboard</NavLink>
            <span className="user-chip">
              {user.name} · {user.role}
            </span>
            <button className="btn btn-light" onClick={handleLogout}>
              Logout
            </button>
          </nav>
        )}
      </header>
      <main className="container">
        <Outlet />
      </main>
    </>
  );
}
