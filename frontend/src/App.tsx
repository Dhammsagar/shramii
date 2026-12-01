import { lazy, Suspense } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Loader } from './components/Feedback';
import Layout from './components/Layout';
import { AuthProvider } from './context/AuthProvider';
import { useAuth } from './context/useAuth';
import ProtectedRoute from './routes/ProtectedRoute';
import { homePath } from './routes/homePath';

// Optimization: each page is downloaded only when its route is opened.
// Leaflet, STOMP and the dashboards are not part of the initial bundle.
const LoginPage = lazy(() => import('./pages/auth/LoginPage'));
const SignupPage = lazy(() => import('./pages/auth/SignupPage'));
const AdminDashboard = lazy(() => import('./pages/admin/AdminDashboard'));
const AgentDashboard = lazy(() => import('./pages/agent/AgentDashboard'));
const CustomerDashboard = lazy(() => import('./pages/customer/CustomerDashboard'));
const TrackOrderPage = lazy(() => import('./pages/customer/TrackOrderPage'));

function HomeRedirect() {
  const { user } = useAuth();
  return <Navigate to={user ? homePath(user.role) : '/login'} replace />;
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Suspense fallback={<Loader />}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/signup" element={<SignupPage />} />
            <Route element={<Layout />}>
              <Route element={<ProtectedRoute roles={['ADMIN']} />}>
                <Route path="/admin" element={<AdminDashboard />} />
              </Route>
              <Route element={<ProtectedRoute roles={['AGENT']} />}>
                <Route path="/agent" element={<AgentDashboard />} />
              </Route>
              <Route element={<ProtectedRoute roles={['CUSTOMER']} />}>
                <Route path="/customer" element={<CustomerDashboard />} />
                <Route path="/customer/track/:orderId" element={<TrackOrderPage />} />
              </Route>
            </Route>
            <Route path="*" element={<HomeRedirect />} />
          </Routes>
        </Suspense>
      </AuthProvider>
    </BrowserRouter>
  );
}
