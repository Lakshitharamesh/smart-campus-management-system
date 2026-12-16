import { useEffect, useState } from 'react';
import { apiRequest } from '../api/client';
import { useAuth } from '../context/AuthContext';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  Title,
  Tooltip,
  Legend,
} from 'chart.js';
import { Line } from 'react-chartjs-2';
import { Thermometer, Zap, Users, AlertTriangle, RefreshCw } from 'lucide-react';

ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement, Title, Tooltip, Legend);

export default function IoTAndMaintenancePage() {
  const { user } = useAuth();
  const [telemetry, setTelemetry] = useState([]);
  const [selectedFacilityId, setSelectedFacilityId] = useState(null);
  const [history, setHistory] = useState([]);
  const [tickets, setTickets] = useState([]);
  const [facilities, setFacilities] = useState([]);

  const [ticketFacility, setTicketFacility] = useState('');
  const [ticketTitle, setTicketTitle] = useState('');
  const [ticketDesc, setTicketDesc] = useState('');
  const [ticketPriority, setTicketPriority] = useState('MEDIUM');

  const isStaffOrAdmin = user?.role === 'ADMIN' || user?.role === 'FACILITY_STAFF';

  const loadTelemetry = async () => {
    const latest = await apiRequest('/iot/latest');
    setTelemetry(latest);
    if (latest.length > 0 && !selectedFacilityId) {
      setSelectedFacilityId(latest[0].facility.id);
    }
  };

  const loadTickets = async () => {
    const [tk, fac] = await Promise.all([apiRequest('/tickets'), apiRequest('/facilities')]);
    setTickets(tk);
    setFacilities(fac);
    if (fac.length > 0 && !ticketFacility) setTicketFacility(fac[0].id);
  };

  useEffect(() => {
    loadTelemetry().catch(console.error);
    loadTickets().catch(console.error);
    const interval = setInterval(() => {
      loadTelemetry().catch(console.error);
    }, 5000);
    return () => clearInterval(interval);
  }, []);

  useEffect(() => {
    if (!selectedFacilityId) return;
    apiRequest(`/iot/history/${selectedFacilityId}`)
      .then((data) => setHistory([...data].reverse()))
      .catch(console.error);
  }, [selectedFacilityId, telemetry]);

  const createTicket = async (e) => {
    e.preventDefault();
    await apiRequest('/tickets', {
      method: 'POST',
      body: JSON.stringify({
        facilityId: Number(ticketFacility),
        title: ticketTitle,
        description: ticketDesc,
        priority: ticketPriority,
      }),
    });
    setTicketTitle('');
    setTicketDesc('');
    await loadTickets();
  };

  const updateTicketStatus = async (id, status) => {
    await apiRequest(`/tickets/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    });
    await loadTickets();
  };

  const lineData = {
    labels: history.map((h) => new Date(h.recordedAt).toLocaleTimeString()),
    datasets: [
      {
        label: 'Energy (kWh)',
        data: history.map((h) => h.energyKwh),
        borderColor: 'rgb(245, 158, 11)',
        backgroundColor: 'rgba(245, 158, 11, 0.2)',
        tension: 0.3,
      },
      {
        label: 'Temperature (°C)',
        data: history.map((h) => h.temperatureC),
        borderColor: 'rgb(37, 99, 235)',
        backgroundColor: 'rgba(37, 99, 235, 0.2)',
        tension: 0.3,
      },
    ],
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">Smart IoT Telemetry & Maintenance</h2>
          <p className="text-sm text-slate-500">Auto-polling live sensor data every 5 seconds from Spring Boot simulator.</p>
        </div>
        <button
          onClick={() => loadTelemetry()}
          className="px-3 py-2 rounded-lg bg-white border border-slate-300 text-xs font-semibold flex items-center gap-1.5 hover:bg-slate-50"
        >
          <RefreshCw className="w-3.5 h-3.5" /> Refresh Now
        </button>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {telemetry.map((t) => (
          <button
            key={t.facility.id}
            onClick={() => setSelectedFacilityId(t.facility.id)}
            className={`text-left bg-white rounded-xl border p-4 shadow-sm transition-all ${
              selectedFacilityId === t.facility.id ? 'border-blue-500 ring-2 ring-blue-100' : 'border-slate-200'
            }`}
          >
            <div className="flex items-center justify-between mb-2">
              <h3 className="font-bold text-slate-900 text-sm truncate">{t.facility.name}</h3>
              <span
                className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                  t.alertLevel === 'CRITICAL'
                    ? 'bg-red-100 text-red-700'
                    : t.alertLevel === 'WARNING'
                    ? 'bg-amber-100 text-amber-700'
                    : 'bg-emerald-100 text-emerald-700'
                }`}
              >
                {t.alertLevel}
              </span>
            </div>
            <div className="grid grid-cols-3 gap-2 text-xs text-slate-600 pt-1">
              <div className="flex items-center gap-1">
                <Users className="w-3.5 h-3.5 text-blue-500" /> {t.occupancyCount}/{t.facility.capacity}
              </div>
              <div className="flex items-center gap-1">
                <Thermometer className="w-3.5 h-3.5 text-rose-500" /> {t.temperatureC}°C
              </div>
              <div className="flex items-center gap-1">
                <Zap className="w-3.5 h-3.5 text-amber-500" /> {t.energyKwh}
              </div>
            </div>
            <p className="text-[11px] text-slate-400 mt-2">
              HVAC: {t.hvacStatus} · Lights: {t.lightingOn ? 'ON' : 'OFF'}
            </p>
          </button>
        ))}
      </div>

      <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
        <h3 className="font-bold text-slate-800 mb-4">Sensor Trend (Selected Facility)</h3>
        <div className="h-64">
          <Line data={lineData} options={{ responsive: true, maintainAspectRatio: false }} />
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <form onSubmit={createTicket} className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-3">
          <h3 className="font-bold text-slate-800 flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 text-amber-500" /> Report Maintenance Issue
          </h3>
          <select
            value={ticketFacility}
            onChange={(e) => setTicketFacility(e.target.value)}
            className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
          >
            {facilities.map((f) => (
              <option key={f.id} value={f.id}>{f.name}</option>
            ))}
          </select>
          <input
            type="text"
            value={ticketTitle}
            onChange={(e) => setTicketTitle(e.target.value)}
            placeholder="Issue title"
            required
            className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
          />
          <textarea
            value={ticketDesc}
            onChange={(e) => setTicketDesc(e.target.value)}
            placeholder="Describe the issue..."
            rows={3}
            className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
          />
          <select
            value={ticketPriority}
            onChange={(e) => setTicketPriority(e.target.value)}
            className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
          >
            <option value="LOW">LOW Priority</option>
            <option value="MEDIUM">MEDIUM Priority</option>
            <option value="HIGH">HIGH Priority</option>
          </select>
          <button
            type="submit"
            className="w-full py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold"
          >
            Submit Ticket
          </button>
        </form>

        <div className="lg:col-span-2 bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
          <h3 className="font-bold text-slate-800 mb-3">Maintenance Tickets</h3>
          <div className="space-y-3">
            {tickets.map((tk) => (
              <div key={tk.id} className="p-3.5 rounded-lg border border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-slate-900 text-sm">{tk.title}</span>
                    <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-slate-100 text-slate-700">
                      {tk.priority}
                    </span>
                  </div>
                  <p className="text-xs text-slate-500 mt-0.5">
                    {tk.facility?.name} · Reported by {tk.reportedBy?.name}
                  </p>
                  {tk.description && <p className="text-xs text-slate-600 mt-1">{tk.description}</p>}
                </div>
                <div className="flex items-center gap-2">
                  <span
                    className={`px-2.5 py-1 rounded text-xs font-semibold ${
                      tk.status === 'RESOLVED'
                        ? 'bg-emerald-100 text-emerald-700'
                        : tk.status === 'IN_PROGRESS'
                        ? 'bg-blue-100 text-blue-700'
                        : 'bg-amber-100 text-amber-700'
                    }`}
                  >
                    {tk.status}
                  </span>
                  {isStaffOrAdmin && tk.status !== 'RESOLVED' && (
                    <button
                      onClick={() =>
                        updateTicketStatus(tk.id, tk.status === 'OPEN' ? 'IN_PROGRESS' : 'RESOLVED')
                      }
                      className="px-2.5 py-1 rounded bg-slate-900 text-white text-xs font-semibold hover:bg-slate-700"
                    >
                      {tk.status === 'OPEN' ? 'Start' : 'Resolve'}
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
