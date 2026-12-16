import { useEffect, useState } from 'react';
import { apiRequest } from '../api/client';
import { useAuth } from '../context/AuthContext';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  BarElement,
  Title,
  Tooltip,
  Legend,
} from 'chart.js';
import { Bar } from 'react-chartjs-2';
import { Building2, CalendarCheck2, Zap, Wrench } from 'lucide-react';

ChartJS.register(CategoryScale, LinearScale, BarElement, Title, Tooltip, Legend);

export default function DashboardPage() {
  const { user } = useAuth();
  const [facilities, setFacilities] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [telemetry, setTelemetry] = useState([]);
  const [tickets, setTickets] = useState([]);

  useEffect(() => {
    Promise.all([
      apiRequest('/facilities'),
      apiRequest('/bookings'),
      apiRequest('/iot/latest'),
      apiRequest('/tickets'),
    ])
      .then(([f, b, t, tk]) => {
        setFacilities(f);
        setBookings(b);
        setTelemetry(t);
        setTickets(tk);
      })
      .catch(console.error);
  }, []);

  const totalEnergy = telemetry.reduce((sum, item) => sum + (item.energyKwh || 0), 0).toFixed(1);
  const openTickets = tickets.filter((t) => t.status !== 'RESOLVED').length;

  const chartData = {
    labels: telemetry.map((t) => t.facility?.name || 'Room'),
    datasets: [
      {
        label: 'Live Occupancy',
        data: telemetry.map((t) => t.occupancyCount),
        backgroundColor: 'rgba(37, 99, 235, 0.75)',
        borderRadius: 6,
      },
      {
        label: 'Room Capacity',
        data: telemetry.map((t) => t.facility?.capacity || 0),
        backgroundColor: 'rgba(148, 163, 184, 0.35)',
        borderRadius: 6,
      },
    ],
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-slate-900">Welcome, {user?.name}</h2>
        <p className="text-sm text-slate-500">
          Role: <span className="font-semibold text-slate-700">{user?.role}</span> · Department:{' '}
          {user?.department}
        </p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard icon={Building2} label="Campus Facilities" value={facilities.length} color="blue" />
        <StatCard icon={CalendarCheck2} label="Active Bookings" value={bookings.length} color="emerald" />
        <StatCard icon={Zap} label="Total Live Power" value={`${totalEnergy} kWh`} color="amber" />
        <StatCard icon={Wrench} label="Open Maintenance" value={openTickets} color="rose" />
      </div>

      <div className="bg-white rounded-xl border border-slate-200 p-6 shadow-sm">
        <h3 className="text-base font-bold text-slate-800 mb-4">
          Live Campus Occupancy vs Capacity
        </h3>
        <div className="h-72">
          <Bar
            data={chartData}
            options={{
              responsive: true,
              maintainAspectRatio: false,
              plugins: { legend: { position: 'top' } },
            }}
          />
        </div>
      </div>
    </div>
  );
}

function StatCard({ icon: Icon, label, value, color }) {
  const colors = {
    blue: 'bg-blue-50 text-blue-600',
    emerald: 'bg-emerald-50 text-emerald-600',
    amber: 'bg-amber-50 text-amber-600',
    rose: 'bg-rose-50 text-rose-600',
  };
  return (
    <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm flex items-center gap-4">
      <div className={`w-12 h-12 rounded-xl flex items-center justify-center ${colors[color]}`}>
        <Icon className="w-6 h-6" />
      </div>
      <div>
        <p className="text-xs font-medium text-slate-500 uppercase">{label}</p>
        <p className="text-2xl font-bold text-slate-900">{value}</p>
      </div>
    </div>
  );
}
