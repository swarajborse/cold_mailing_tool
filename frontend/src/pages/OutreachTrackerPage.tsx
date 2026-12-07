import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Kanban,
  AlertCircle,
  Calendar,
  Plus,
  X,
  CheckCircle2,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from 'recharts';
import toast from 'react-hot-toast';
import { outreachApi, startupApi } from '../api/services';
import { EmptyState } from '../components/EmptyState';
import type { OutreachAnalytics, OutreachRecord, OutreachStatus, StartupSummary } from '../types';

const STATUS_OPTIONS: OutreachStatus[] = [
  'DRAFT',
  'READY',
  'TEST_SENT',
  'FOLLOW_UP',
  'REPLIED',
  'CLOSED',
];

export const OutreachTrackerPage: React.FC = () => {
  const [records, setRecords] = useState<OutreachRecord[]>([]);
  const [analytics, setAnalytics] = useState<OutreachAnalytics | null>(null);
  const [startups, setStartups] = useState<StartupSummary[]>([]);
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [newStartupId, setNewStartupId] = useState<number>(0);
  const [newFounderId, setNewFounderId] = useState<number>(0);
  const [newSubject, setNewSubject] = useState('');
  const [newStatus, setNewStatus] = useState<OutreachStatus>('DRAFT');
  const [newFollowUpDate, setNewFollowUpDate] = useState('');
  const [newNotes, setNewNotes] = useState('');

  const loadAll = async () => {
    try {
      const [recs, stats, stPage] = await Promise.all([
        outreachApi.list(),
        outreachApi.analytics(),
        startupApi.listStartups({ page: 0, size: 100, sortBy: 'name' }),
      ]);
      setRecords(recs);
      setAnalytics(stats);
      setStartups(stPage.items);
      if (stPage.items[0] && newStartupId === 0) {
        setNewStartupId(stPage.items[0].id);
        setNewFounderId(stPage.items[0].founders[0]?.id || 0);
      }
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to load outreach tracker.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleUpdateRecord = async (
    rec: OutreachRecord,
    updates: { status?: OutreachStatus; notes?: string; nextFollowUpDate?: string | null }
  ) => {
    try {
      const updated = await outreachApi.update(rec.id, {
        status: updates.status ?? rec.status,
        notes: updates.notes !== undefined ? updates.notes : rec.notes || undefined,
        nextFollowUpDate:
          updates.nextFollowUpDate !== undefined
            ? updates.nextFollowUpDate
            : rec.nextFollowUpDate || null,
      });
      setRecords((prev) => prev.map((r) => (r.id === updated.id ? updated : r)));
      const stats = await outreachApi.analytics();
      setAnalytics(stats);
      toast.success('Outreach record updated');
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Update failed.');
    }
  };

  const handleCreateRecord = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await outreachApi.create({
        startupId: newStartupId,
        founderId: newFounderId,
        emailSubject: newSubject,
        status: newStatus,
        notes: newNotes || undefined,
        nextFollowUpDate: newFollowUpDate || null,
      });
      toast.success('Outreach entry created!');
      setModalOpen(false);
      setNewSubject('');
      setNewNotes('');
      await loadAll();
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not create outreach record.');
    }
  };

  const filteredRecords = statusFilter
    ? records.filter((r) => r.status === statusFilter)
    : records;

  const chartData = analytics
    ? Object.entries(analytics.statusBreakdown).map(([k, v]) => ({ status: k, count: v }))
    : [];

  const selectedModalStartup = startups.find((s) => s.id === newStartupId);

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading Outreach Tracker...</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-navy-900">Outreach Tracker</h1>
          <p className="mt-1 text-sm text-slate-500">
            Manage outreach stages, follow-up dates, and manual response notes.
          </p>
        </div>
        <button
          onClick={() => setModalOpen(true)}
          className="inline-flex items-center gap-2 rounded-xl bg-navy-900 px-4 py-2 text-sm font-semibold text-white hover:bg-navy-800"
        >
          <Plus className="h-4 w-4" /> Log Manual Outreach
        </button>
      </div>

      {/* Transparency Banner */}
      <div className="flex items-start gap-2.5 rounded-xl border border-sky-200 bg-sky-50 px-4 py-3 text-xs text-sky-900">
        <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-sky-700" />
        <span>{analytics?.honestyNotice}</span>
      </div>

      {/* KPI Metrics */}
      {analytics && (
        <div className="grid gap-3 sm:grid-cols-4 lg:grid-cols-7">
          {[
            { label: 'Companies', value: analytics.totalCompaniesDiscovered },
            { label: 'Matches ≥60%', value: analytics.totalRelevantMatches },
            { label: 'Generated', value: analytics.emailsGenerated },
            { label: 'Drafts Saved', value: analytics.draftsSaved },
            { label: 'Test Sends', value: analytics.testEmailsSent },
            { label: 'Follow-Ups', value: analytics.followUpsScheduled },
            { label: 'Manual Replies', value: analytics.responsesRecorded },
          ].map((stat) => (
            <div key={stat.label} className="rounded-xl border border-slate-200 bg-white p-3.5 shadow-card">
              <p className="text-[11px] font-medium text-slate-500">{stat.label}</p>
              <p className="mt-1 text-xl font-bold text-navy-900">{stat.value}</p>
            </div>
          ))}
        </div>
      )}

      {/* Chart */}
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
        <h2 className="text-sm font-semibold text-navy-900">Status Distribution</h2>
        <div className="mt-3 h-44 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
              <XAxis dataKey="status" tick={{ fontSize: 11, fill: '#475569' }} />
              <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#475569' }} />
              <Tooltip />
              <Bar dataKey="count" fill="#4F46E5" radius={[6, 6, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Filter & Records Table */}
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base font-semibold text-navy-900">
            Outreach Records ({filteredRecords.length})
          </h2>
          <select
            aria-label="Filter outreach by status"
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-medium text-slate-700"
          >
            <option value="">All Statuses</option>
            {STATUS_OPTIONS.map((st) => (
              <option key={st} value={st}>
                {st}
              </option>
            ))}
          </select>
        </div>

        {filteredRecords.length === 0 ? (
          <EmptyState
            icon={Kanban}
            title="No outreach records yet"
            description="Generate an email and trigger a safe test-send or log a manual outreach item."
            action={
              <Link
                to="/discover"
                className="rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white"
              >
                Discover Startups
              </Link>
            }
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500">
                  <th className="py-2.5 pr-4 font-semibold">Company & Founder</th>
                  <th className="py-2.5 pr-4 font-semibold">Subject</th>
                  <th className="py-2.5 pr-4 font-semibold">Status</th>
                  <th className="py-2.5 pr-4 font-semibold">Follow-Up Date</th>
                  <th className="py-2.5 pr-4 font-semibold">Notes</th>
                  <th className="py-2.5 font-semibold">Mode</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredRecords.map((rec) => (
                  <tr key={rec.id} className="align-top">
                    <td className="py-3 pr-4">
                      <Link
                        to={`/startups/${rec.startupId}`}
                        className="font-semibold text-navy-900 hover:text-brand-600"
                      >
                        {rec.startupName}
                      </Link>
                      <p className="text-slate-500">{rec.founderName}</p>
                    </td>
                    <td className="py-3 pr-4 max-w-xs">
                      <p className="font-medium text-slate-800">{rec.emailSubject}</p>
                      {rec.emailDraftId && (
                        <Link
                          to={`/emails/${rec.emailDraftId}`}
                          className="text-[11px] text-brand-600 hover:underline"
                        >
                          Open Draft
                        </Link>
                      )}
                    </td>
                    <td className="py-3 pr-4">
                      <select
                        aria-label={`Status for ${rec.founderName}`}
                        value={rec.status}
                        onChange={(e) =>
                          handleUpdateRecord(rec, { status: e.target.value as OutreachStatus })
                        }
                        className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs font-medium"
                      >
                        {STATUS_OPTIONS.map((st) => (
                          <option key={st} value={st}>
                            {st}
                          </option>
                        ))}
                      </select>
                    </td>
                    <td className="py-3 pr-4">
                      <div className="flex items-center gap-1">
                        <Calendar className="h-3.5 w-3.5 text-slate-400" />
                        <input
                          type="date"
                          value={rec.nextFollowUpDate || ''}
                          onChange={(e) =>
                            handleUpdateRecord(rec, {
                              nextFollowUpDate: e.target.value || null,
                            })
                          }
                          className="rounded-lg border border-slate-200 px-2 py-1 text-xs"
                        />
                      </div>
                    </td>
                    <td className="py-3 pr-4">
                      <input
                        defaultValue={rec.notes || ''}
                        onBlur={(e) => {
                          if (e.target.value !== (rec.notes || '')) {
                            handleUpdateRecord(rec, { notes: e.target.value });
                          }
                        }}
                        placeholder="Add note..."
                        className="w-44 rounded-lg border border-slate-200 px-2 py-1 text-xs"
                      />
                    </td>
                    <td className="py-3">
                      <span className="inline-flex items-center gap-1 rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600">
                        <CheckCircle2 className="h-3 w-3 text-sky-600" />
                        {rec.isSimulated ? 'Simulated / Manual' : 'SMTP Test'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Add Manual Outreach Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4">
          <form
            onSubmit={handleCreateRecord}
            className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-xl space-y-4"
          >
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h2 className="text-base font-semibold text-navy-900">Log Outreach Record</h2>
              <button type="button" onClick={() => setModalOpen(false)} className="text-slate-400">
                <X className="h-4 w-4" />
              </button>
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">Startup</label>
              <select
                value={newStartupId}
                onChange={(e) => {
                  const id = Number(e.target.value);
                  setNewStartupId(id);
                  const st = startups.find((s) => s.id === id);
                  setNewFounderId(st?.founders[0]?.id || 0);
                }}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              >
                {startups.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">Founder</label>
              <select
                value={newFounderId}
                onChange={(e) => setNewFounderId(Number(e.target.value))}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              >
                {(selectedModalStartup?.founders || []).map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">Subject *</label>
              <input
                required
                value={newSubject}
                onChange={(e) => setNewSubject(e.target.value)}
                placeholder="Email subject line"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              <div>
                <label className="text-xs font-semibold text-slate-600">Status</label>
                <select
                  value={newStatus}
                  onChange={(e) => setNewStatus(e.target.value as OutreachStatus)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
                >
                  {STATUS_OPTIONS.map((st) => (
                    <option key={st} value={st}>
                      {st}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-600">Next Follow-Up</label>
                <input
                  type="date"
                  value={newFollowUpDate}
                  onChange={(e) => setNewFollowUpDate(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
                />
              </div>
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">Notes</label>
              <textarea
                rows={2}
                value={newNotes}
                onChange={(e) => setNewNotes(e.target.value)}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              />
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-medium"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white"
              >
                Save Record
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
