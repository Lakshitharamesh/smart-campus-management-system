import { useEffect, useState } from 'react';
import { apiRequest } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { CalendarDays, MapPin, ShieldAlert } from 'lucide-react';

export default function EventsAndLogsPage() {
  const { user } = useAuth();
  const [events, setEvents] = useState([]);
  const [logs, setLogs] = useState([]);
  const [facilities, setFacilities] = useState([]);

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [location, setLocation] = useState('');
  const [category, setCategory] = useState('EVENT');

  const [scanFacilityId, setScanFacilityId] = useState('');
  const [badgeCode, setBadgeCode] = useState('STU-3001');

  const canPostEvent = ['ADMIN', 'FACULTY', 'FACILITY_STAFF'].includes(user?.role);
  const canViewLogs = ['ADMIN', 'FACILITY_STAFF'].includes(user?.role);

  const loadData = async () => {
    const ev = await apiRequest('/events');
    setEvents(ev);
    if (canViewLogs) {
      const [lg, fac] = await Promise.all([apiRequest('/access-logs'), apiRequest('/facilities')]);
      setLogs(lg);
      setFacilities(fac);
      if (fac.length > 0 && !scanFacilityId) setScanFacilityId(fac[0].id);
    }
  };

  useEffect(() => {
    loadData().catch(console.error);
  }, []);

  const handleCreateEvent = async (e) => {
    e.preventDefault();
    await apiRequest('/events', {
      method: 'POST',
      body: JSON.stringify({ title, description, location, category }),
    });
    setTitle('');
    setDescription('');
    setLocation('');
    await loadData();
  };

  const handleRsvp = async (eventId) => {
    await apiRequest(`/events/${eventId}/rsvp`, {
      method: 'POST',
      body: JSON.stringify({ status: 'GOING' }),
    });
    await loadData();
  };

  const handleSimulateScan = async (e) => {
    e.preventDefault();
    await apiRequest('/access-logs/simulate-scan', {
      method: 'POST',
      body: JSON.stringify({ facilityId: Number(scanFacilityId), badgeCode, action: 'ENTRY' }),
    });
    await loadData();
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-slate-900">Campus Events, Notices & Access Logs</h2>
        <p className="text-sm text-slate-500">Stay updated with campus announcements, RSVP to events, and monitor security logs.</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {canPostEvent && (
          <form onSubmit={handleCreateEvent} className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-3 h-fit">
            <h3 className="font-bold text-slate-800">Post Notice / Event</h3>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Title"
              required
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
            <input
              type="text"
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              placeholder="Location (e.g. Main Auditorium)"
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value)}
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            >
              <option value="EVENT">EVENT</option>
              <option value="NOTICE">NOTICE</option>
              <option value="ALERT">ALERT</option>
            </select>
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Details..."
              rows={3}
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
            <button
              type="submit"
              className="w-full py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold"
            >
              Publish
            </button>
          </form>
        )}

        <div className={`${canPostEvent ? 'lg:col-span-2' : 'lg:col-span-3'} space-y-3`}>
          {events.map((ev) => (
            <div key={ev.id} className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-blue-50 text-blue-700">
                    {ev.category}
                  </span>
                  <h3 className="font-bold text-slate-900">{ev.title}</h3>
                </div>
                <p className="text-sm text-slate-600">{ev.description}</p>
                <div className="flex items-center gap-4 text-xs text-slate-500 pt-1">
                  <span className="flex items-center gap-1"><MapPin className="w-3.5 h-3.5" /> {ev.location}</span>
                  <span className="flex items-center gap-1"><CalendarDays className="w-3.5 h-3.5" /> {new Date(ev.eventTime).toLocaleString()}</span>
                  <span>By {ev.createdBy}</span>
                </div>
              </div>
              <button
                onClick={() => handleRsvp(ev.id)}
                className={`px-4 py-2 rounded-lg text-xs font-semibold shrink-0 ${
                  ev.myRsvp
                    ? 'bg-emerald-100 text-emerald-800'
                    : 'bg-slate-900 text-white hover:bg-slate-700'
                }`}
              >
                {ev.myRsvp ? `Going (${ev.rsvpCount})` : `RSVP (${ev.rsvpCount})`}
              </button>
            </div>
          ))}
        </div>
      </div>

      {canViewLogs && (
        <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <h3 className="font-bold text-slate-800 flex items-center gap-2">
              <ShieldAlert className="w-5 h-5 text-blue-600" /> Security Access Logs
            </h3>
            <form onSubmit={handleSimulateScan} className="flex items-center gap-2">
              <select
                value={scanFacilityId}
                onChange={(e) => setScanFacilityId(e.target.value)}
                className="px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs"
              >
                {facilities.map((f) => (
                  <option key={f.id} value={f.id}>{f.name}</option>
                ))}
              </select>
              <input
                type="text"
                value={badgeCode}
                onChange={(e) => setBadgeCode(e.target.value)}
                placeholder="Badge Code"
                className="px-2.5 py-1.5 rounded-lg border border-slate-300 text-xs w-32"
              />
              <button
                type="submit"
                className="px-3 py-1.5 rounded-lg bg-slate-900 text-white text-xs font-semibold hover:bg-slate-700"
              >
                Simulate Tap
              </button>
            </form>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 text-xs text-slate-500 uppercase">
                <tr>
                  <th className="py-2 pr-3">Badge Code</th>
                  <th className="py-2 pr-3">User</th>
                  <th className="py-2 pr-3">Facility</th>
                  <th className="py-2 pr-3">Action</th>
                  <th className="py-2">Timestamp</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {logs.map((lg) => (
                  <tr key={lg.id}>
                    <td className="py-2.5 pr-3 font-mono text-xs">{lg.badgeCode}</td>
                    <td className="py-2.5 pr-3 text-slate-800">{lg.user ? lg.user.name : 'Unrecognized Badge'}</td>
                    <td className="py-2.5 pr-3 text-slate-600">{lg.facility?.name}</td>
                    <td className="py-2.5 pr-3">
                      <span
                        className={`px-2 py-0.5 rounded text-xs font-semibold ${
                          lg.action === 'DENIED' ? 'bg-red-100 text-red-700' : 'bg-emerald-100 text-emerald-700'
                        }`}
                      >
                        {lg.action}
                      </span>
                    </td>
                    <td className="py-2.5 text-xs text-slate-500">{new Date(lg.timestamp).toLocaleString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
