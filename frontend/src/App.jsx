import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import Layout from './components/Layout';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import FacilitiesPage from './pages/FacilitiesPage';
import AcademicsPage from './pages/AcademicsPage';
import IoTAndMaintenancePage from './pages/IoTAndMaintenancePage';
import EventsAndLogsPage from './pages/EventsAndLogsPage';

function ProtectedRoute({ children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route
            path="/"
            element={
              <ProtectedRoute>
                <Layout />
              </ProtectedRoute>
            }
          >
            <Route index element={<DashboardPage />} />
            <Route path="facilities" element={<FacilitiesPage />} />
            <Route path="academics" element={<AcademicsPage />} />
            <Route path="iot-maintenance" element={<IoTAndMaintenancePage />} />
            <Route path="events-logs" element={<EventsAndLogsPage />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
