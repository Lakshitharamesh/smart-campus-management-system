import { useEffect, useState } from 'react';
import { apiRequest } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { QRCodeSVG } from 'qrcode.react';
import { QrCode, CheckCircle2, Clock } from 'lucide-react';

export default function AcademicsPage() {
  const { user } = useAuth();
  const [courses, setCourses] = useState([]);
  const [sessions, setSessions] = useState([]);
  const [myRecords, setMyRecords] = useState([]);
  const [selectedSession, setSelectedSession] = useState(null);
  const [sessionRecords, setSessionRecords] = useState([]);
  const [courseStudents, setCourseStudents] = useState([]);
  const [checkInCode, setCheckInCode] = useState('');
  const [feedback, setFeedback] = useState({ type: '', text: '' });

  const isFacultyOrAdmin = user?.role === 'FACULTY' || user?.role === 'ADMIN';
  const isStudent = user?.role === 'STUDENT';

  const loadAll = async () => {
    const [c, s] = await Promise.all([apiRequest('/courses'), apiRequest('/attendance/sessions')]);
    setCourses(c);
    setSessions(s);
    if (isStudent) {
      const r = await apiRequest('/attendance/my-records');
      setMyRecords(r);
    }
  };

  useEffect(() => {
    loadAll().catch(console.error);
  }, []);

  const startSession = async (courseId) => {
    setFeedback({ type: '', text: '' });
    try {
      const created = await apiRequest('/attendance/sessions', {
        method: 'POST',
        body: JSON.stringify({ courseId, durationMinutes: 30 }),
      });
      await loadAll();
      inspectSession(created);
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  };

  const inspectSession = async (session) => {
    setSelectedSession(session);
    const [recs, students] = await Promise.all([
      apiRequest(`/attendance/sessions/${session.id}/records`),
      apiRequest(`/courses/${session.course.id}/students`),
    ]);
    setSessionRecords(recs);
    setCourseStudents(students);
  };

  const manualMark = async (studentId, status) => {
    if (!selectedSession) return;
    await apiRequest(`/attendance/sessions/${selectedSession.id}/manual`, {
      method: 'POST',
      body: JSON.stringify({ studentId, status }),
    });
    await inspectSession(selectedSession);
  };

  const handleCheckIn = async (e) => {
    e.preventDefault();
    setFeedback({ type: '', text: '' });
    try {
      await apiRequest('/attendance/checkin', {
        method: 'POST',
        body: JSON.stringify({ sessionCode: checkInCode }),
      });
      setCheckInCode('');
      setFeedback({ type: 'success', text: 'Attendance marked PRESENT!' });
      await loadAll();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-slate-900">Academic & Attendance Management</h2>
        <p className="text-sm text-slate-500">Courses, schedules, and QR / 6-digit digital attendance.</p>
      </div>

      {feedback.text && (
        <div
          className={`p-3 rounded-lg text-sm font-medium ${
            feedback.type === 'success' ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'
          }`}
        >
          {feedback.text}
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {courses.map((c) => (
          <div key={c.id} className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm flex justify-between items-start">
            <div className="space-y-1">
              <span className="text-xs font-bold text-blue-600 uppercase">{c.code} · {c.semester}</span>
              <h3 className="font-bold text-slate-900">{c.title}</h3>
              <p className="text-xs text-slate-500">
                Faculty: {c.faculty?.name} · Room: {c.facility?.name}
              </p>
              <p className="text-xs text-slate-600 flex items-center gap-1 pt-1">
                <Clock className="w-3.5 h-3.5" /> {c.scheduleDay} ({c.startTime} - {c.endTime})
              </p>
            </div>
            {isFacultyOrAdmin && (
              <button
                onClick={() => startSession(c.id)}
                className="px-3 py-2 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold flex items-center gap-1.5"
              >
                <QrCode className="w-4 h-4" /> Start Attendance
              </button>
            )}
          </div>
        ))}
      </div>

      {isStudent && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <form onSubmit={handleCheckIn} className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-4">
            <h3 className="font-bold text-slate-800">Mark Attendance (6-Digit Code / QR Token)</h3>
            <input
              type="text"
              value={checkInCode}
              onChange={(e) => setCheckInCode(e.target.value)}
              placeholder="Enter 6-digit code (e.g. 482910)"
              required
              className="w-full px-3.5 py-2.5 rounded-lg border border-slate-300 text-sm"
            />
            <button
              type="submit"
              className="px-4 py-2.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-semibold flex items-center gap-2"
            >
              <CheckCircle2 className="w-4 h-4" /> Check In
            </button>
          </form>

          <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
            <h3 className="font-bold text-slate-800 mb-3">My Attendance History</h3>
            <div className="space-y-2">
              {myRecords.map((r) => (
                <div key={r.id} className="flex items-center justify-between p-2.5 rounded-lg bg-slate-50 text-sm">
                  <div>
                    <p className="font-semibold text-slate-800">{r.session?.course?.code} - {r.session?.course?.title}</p>
                    <p className="text-xs text-slate-500">{new Date(r.markedAt).toLocaleString()} · {r.method}</p>
                  </div>
                  <span className="px-2 py-0.5 rounded bg-emerald-100 text-emerald-700 text-xs font-semibold">
                    {r.status}
                  </span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {isFacultyOrAdmin && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm space-y-3">
            <h3 className="font-bold text-slate-800">Active & Recent Sessions</h3>
            <div className="space-y-2 max-h-80 overflow-y-auto">
              {sessions.map((s) => (
                <button
                  key={s.id}
                  onClick={() => inspectSession(s)}
                  className={`w-full text-left p-3 rounded-lg border text-sm transition-colors ${
                    selectedSession?.id === s.id
                      ? 'border-blue-500 bg-blue-50'
                      : 'border-slate-200 hover:bg-slate-50'
                  }`}
                >
                  <p className="font-bold text-slate-900">{s.course?.code} · Code: {s.sessionCode}</p>
                  <p className="text-xs text-slate-500">Expires: {new Date(s.expiresAt).toLocaleTimeString()}</p>
                </button>
              ))}
            </div>
          </div>

          {selectedSession && (
            <div className="lg:col-span-2 bg-white rounded-xl border border-slate-200 p-5 shadow-sm grid grid-cols-1 md:grid-cols-3 gap-5">
              <div className="flex flex-col items-center justify-center p-4 bg-slate-50 rounded-xl border border-slate-200">
                <QRCodeSVG value={selectedSession.qrToken} size={140} />
                <p className="mt-3 text-lg font-mono font-bold text-slate-900">{selectedSession.sessionCode}</p>
                <p className="text-xs text-slate-500">Share QR or 6-digit code</p>
              </div>
              <div className="md:col-span-2">
                <h4 className="font-bold text-slate-800 mb-3">Student Roster & Manual Override</h4>
                <div className="space-y-2">
                  {courseStudents.map((st) => {
                    const rec = sessionRecords.find((r) => r.student?.id === st.id);
                    return (
                      <div key={st.id} className="flex items-center justify-between p-2.5 rounded-lg border border-slate-100 text-sm">
                        <div>
                          <p className="font-semibold text-slate-800">{st.name}</p>
                          <p className="text-xs text-slate-500">{st.campusIdCode}</p>
                        </div>
                        <div className="flex items-center gap-1.5">
                          <span className="text-xs font-semibold mr-2 text-slate-600">
                            {rec ? rec.status : 'UNMARKED'}
                          </span>
                          {['PRESENT', 'LATE', 'ABSENT'].map((status) => (
                            <button
                              key={status}
                              onClick={() => manualMark(st.id, status)}
                              className="px-2 py-1 rounded text-[11px] font-semibold bg-slate-100 hover:bg-blue-100 text-slate-700"
                            >
                              {status}
                            </button>
                          ))}
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
