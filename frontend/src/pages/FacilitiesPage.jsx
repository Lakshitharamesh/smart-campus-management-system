import { useEffect, useState } from 'react';
import { apiRequest } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Building2, Users, Check, X } from 'lucide-react';

export default function FacilitiesPage() {
  const { user } = useAuth();
  const [facilities, setFacilities] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [selectedFacility, setSelectedFacility] = useState('');
  const [title, setTitle] = useState('');
  const [startTime, setStartTime] = useState('');
  const [endTime, setEndTime] = useState('');
  const [message, setMessage] = useState({ type: '', text: '' });

  const canApprove = user?.role === 'ADMIN' || user?.role === 'FACILITY_STAFF';

  const loadData = async () => {
    const [f, b] = await Promise.all([apiRequest('/facilities'), apiRequest('/bookings')]);
    setFacilities(f);
    setBookings(b);
    if (f.length > 0 && !selectedFacility) setSelectedFacility(f[0].id);
  };

  useEffect(() => {
    loadData().catch(console.error);
  }, []);

  const handleBook = async (e) => {
    e.preventDefault();
    setMessage({ type: '', text: '' });
    try {
      await apiRequest('/bookings', {
        method: 'POST',
        body: JSON.stringify({
          facilityId: Number(selectedFacility),
          title,
          startTime,
          endTime,
        }),
      });
      setTitle('');
      setMessage({ type: 'success', text: 'Booking submitted successfully!' });
      await loadData();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  };

  const updateStatus = async (id, status) => {
    try {
      await apiRequest(`/bookings/${id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      await loadData();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-slate-900">Smart Classrooms & Facility Booking</h2>
        <p className="text-sm text-slate-500">Browse campus rooms, check capacity, and book conflict-free slots.</p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {facilities.map((f) => (
          <div key={f.id} className="bg-white rounded-xl border border-slate-200 p-4 shadow-sm space-y-2">
            <div className="flex items-start justify-between">
              <div className="p-2 rounded-lg bg-blue-50 text-blue-600">
                <Building2 className="w-5 h-5" />
              </div>
              <span className="px-2 py-0.5 text-[11px] font-semibold rounded bg-slate-100 text-slate-700">
                {f.type}
              </span>
            </div>
            <h3 className="font-bold text-slate-900 text-sm">{f.name}</h3>
            <p className="text-xs text-slate-500">
              {f.building} · Room {f.roomNumber}
            </p>
            <div className="flex items-center gap-1.5 text-xs text-slate-600 pt-1">
              <Users className="w-3.5 h-3.5" /> Capacity: {f.capacity}
            </div>
            <p className="text-[11px] text-slate-400">{f.amenities}</p>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <form onSubmit={handleBook} className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-4">
          <h3 className="font-bold text-slate-800">Request Room Booking</h3>
          {message.text && (
            <div
              className={`p-2.5 rounded-lg text-xs font-medium ${
                message.type === 'success' ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'
              }`}
            >
              {message.text}
            </div>
          )}
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Facility</label>
            <select
              value={selectedFacility}
              onChange={(e) => setSelectedFacility(e.target.value)}
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            >
              {facilities.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.name} ({f.building})
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Purpose / Title</label>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g. Robotics Club Workshop"
              required
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Start Time</label>
            <input
              type="datetime-local"
              value={startTime}
              onChange={(e) => setStartTime(e.target.value)}
              required
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">End Time</label>
            <input
              type="datetime-local"
              value={endTime}
              onChange={(e) => setEndTime(e.target.value)}
              required
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
          </div>
          <button
            type="submit"
            className="w-full py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold"
          >
            Submit Booking
          </button>
        </form>

        <div className="lg:col-span-2 bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
          <h3 className="font-bold text-slate-800 mb-4">
            {canApprove ? 'All Campus Bookings & Approvals' : 'My Bookings'}
          </h3>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 text-xs text-slate-500 uppercase">
                <tr>
                  <th className="py-2 pr-3">Title</th>
                  <th className="py-2 pr-3">Facility</th>
                  <th className="py-2 pr-3">Window</th>
                  <th className="py-2 pr-3">Status</th>
                  {canApprove && <th className="py-2">Action</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {bookings.map((b) => (
                  <tr key={b.id}>
                    <td className="py-3 pr-3 font-medium text-slate-900">{b.title}</td>
                    <td className="py-3 pr-3 text-slate-600">{b.facility?.name}</td>
                    <td className="py-3 pr-3 text-xs text-slate-500">
                      {new Date(b.startTime).toLocaleString()}
                    </td>
                    <td className="py-3 pr-3">
                      <span
                        className={`px-2 py-0.5 rounded text-xs font-semibold ${
                          b.status === 'APPROVED'
                            ? 'bg-emerald-100 text-emerald-700'
                            : b.status === 'REJECTED'
                            ? 'bg-red-100 text-red-700'
                            : 'bg-amber-100 text-amber-700'
                        }`}
                      >
                        {b.status}
                      </span>
                    </td>
                    {canApprove && (
                      <td className="py-3 flex gap-1.5">
                        {b.status === 'PENDING' && (
                          <>
                            <button
                              onClick={() => updateStatus(b.id, 'APPROVED')}
                              className="p-1.5 rounded bg-emerald-50 text-emerald-700 hover:bg-emerald-100"
                              title="Approve"
                            >
                              <Check className="w-4 h-4" />
                            </button>
                            <button
                              onClick={() => updateStatus(b.id, 'REJECTED')}
                              className="p-1.5 rounded bg-red-50 text-red-700 hover:bg-red-100"
                              title="Reject"
                            >
                              <X className="w-4 h-4" />
                            </button>
                          </>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
