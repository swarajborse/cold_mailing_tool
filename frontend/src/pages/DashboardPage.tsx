import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Compass,
  Mail,
  CheckCircle2,
  ArrowRight,
  Building2,
  Send,
  Sparkles,
  UserCheck,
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
import { outreachApi, profileApi, startupApi } from '../api/services';
import { MatchScoreBadge } from '../components/MatchScoreBadge';
import { EmptyState } from '../components/EmptyState';
import type { OutreachAnalytics, OutreachRecord, StartupSummary, UserProfile } from '../types';

export const DashboardPage: React.FC = () => {
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [recommended, setRecommended] = useState<StartupSummary[]>([]);
  const [analytics, setAnalytics] = useState<OutreachAnalytics | null>(null);
  const [recentOutreach, setRecentOutreach] = useState<OutreachRecord[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadAll = async () => {
      try {
        const [prof, recs, stats, records] = await Promise.all([
          profileApi.getProfile(),
          startupApi.getRecommended(4),
          outreachApi.analytics(),
          outreachApi.list(),
        ]);
        setProfile(prof);
        setRecommended(recs);
        setAnalytics(stats);
        setRecentOutreach(records.slice(0, 5));
      } catch (err) {
        toast.error(err instanceof Error ? err.message : 'Could not load dashboard metrics.');
      } finally {
        setLoading(false);
      }
    };
    loadAll();
  }, []);

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="h-28 animate-pulse rounded-2xl bg-slate-200/70" />
        <div className="grid gap-4 sm:grid-cols-4">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-24 animate-pulse rounded-2xl bg-slate-200/70" />
          ))}
        </div>
      </div>
    );
  }

  const chartData = analytics
    ? Object.entries(analytics.statusBreakdown).map(([status, count]) => ({
        status: status.replace('_', ' '),
        count,
      }))
    : [];

  return (
    <div className="space-y-6">
      {/* Welcome Banner */}
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-navy-900 px-6 py-6 text-white shadow-card">
        <div>
          <p className="text-xs font-medium uppercase tracking-wider text-brand-100">Overview</p>
          <h1 className="mt-1 text-2xl font-bold tracking-tight">
            Welcome back, {profile?.fullName || 'Builder'}
          </h1>
          <p className="mt-1 text-sm text-slate-300">
            {profile?.headline || 'Complete your profile to unlock high-precision startup matching.'}
          </p>
        </div>
        <div className="flex flex-wrap gap-3">
          <Link
            to="/profile"
            className="rounded-xl border border-slate-700 bg-slate-800 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700"
          >
            Profile: {profile?.completenessScore ?? 0}% Complete
          </Link>
          <Link
            to="/discover"
            className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700"
          >
            Explore Startups <ArrowRight className="h-4 w-4" />
          </Link>
        </div>
      </div>

      {/* KPI Row */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
          <div className="flex items-center justify-between text-xs font-medium text-slate-500">
            <span>Indian Startups Indexed</span>
            <Building2 className="h-4 w-4 text-brand-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-slate-900">
            {analytics?.totalCompaniesDiscovered ?? 0}
          </p>
          <p className="mt-1 text-xs text-slate-500">
            {analytics?.totalRelevantMatches ?? 0} strong/good matches (&ge;60%)
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
          <div className="flex items-center justify-between text-xs font-medium text-slate-500">
            <span>Profile Completion</span>
            <UserCheck className="h-4 w-4 text-emerald-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-slate-900">
            {profile?.completenessScore ?? 0}%
          </p>
          <div className="mt-2 h-1.5 w-full rounded-full bg-slate-100">
            <div
              className="h-full rounded-full bg-emerald-500"
              style={{ width: `${profile?.completenessScore ?? 0}%` }}
            />
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
          <div className="flex items-center justify-between text-xs font-medium text-slate-500">
            <span>Emails Generated</span>
            <Mail className="h-4 w-4 text-brand-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-slate-900">{analytics?.emailsGenerated ?? 0}</p>
          <p className="mt-1 text-xs text-slate-500">{analytics?.draftsSaved ?? 0} saved drafts</p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
          <div className="flex items-center justify-between text-xs font-medium text-slate-500">
            <span>Safe Test Sends</span>
            <Send className="h-4 w-4 text-indigo-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-slate-900">{analytics?.testEmailsSent ?? 0}</p>
          <p className="mt-1 text-xs text-slate-500">
            {analytics?.responsesRecorded ?? 0} manual replies logged
          </p>
        </div>
      </div>

      {/* Main Grid: Recommended Startups + Analytics Chart */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="space-y-4 lg:col-span-7">
          <div className="flex items-center justify-between">
            <h2 className="flex items-center gap-2 text-base font-semibold text-slate-900">
              <Sparkles className="h-4 w-4 text-brand-600" />
              Top Recommended Startups
            </h2>
            <Link to="/discover" className="text-xs font-semibold text-brand-600 hover:underline">
              View all startups
            </Link>
          </div>

          {recommended.length === 0 ? (
            <EmptyState
              icon={Compass}
              title="No recommendations yet"
              description="Complete your profile skills and preferred industries to rank Indian startups."
              action={
                <Link
                  to="/profile"
                  className="rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white"
                >
                  Complete Profile
                </Link>
              }
            />
          ) : (
            <div className="space-y-3">
              {recommended.map((s) => (
                <div
                  key={s.id}
                  className="rounded-2xl border border-slate-200 bg-white p-4 shadow-card transition hover:border-slate-300"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <Link
                          to={`/startups/${s.id}`}
                          className="text-base font-semibold text-navy-900 hover:text-brand-600"
                        >
                          {s.name}
                        </Link>
                        <span className="rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600">
                          {s.industry}
                        </span>
                        <span className="text-xs text-slate-500">{s.location}</span>
                      </div>
                      <p className="mt-1 line-clamp-2 text-xs text-slate-600">{s.description}</p>
                    </div>
                    {s.match && <MatchScoreBadge score={s.match.overallScore} />}
                  </div>
                  {s.match && (
                    <p className="mt-2.5 rounded-lg bg-slate-50 px-3 py-2 text-xs text-slate-700">
                      {s.match.explanation}
                    </p>
                  )}
                  <div className="mt-3 flex items-center justify-between text-xs">
                    <span className="text-slate-500">
                      Founders:{' '}
                      <strong className="font-medium text-slate-700">
                        {s.founders.map((f) => f.name).join(', ') || 'Not publicly available'}
                      </strong>
                    </span>
                    <div className="flex gap-3">
                      <Link to={`/startups/${s.id}`} className="font-semibold text-slate-700 hover:text-brand-600">
                        Details
                      </Link>
                      {s.founders[0] && (
                        <Link
                          to={`/compose?startupId=${s.id}&founderId=${s.founders[0].id}`}
                          className="font-semibold text-brand-600 hover:underline"
                        >
                          Draft Email
                        </Link>
                      )}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Right Column: Funnel Chart + Recent Activity */}
        <div className="space-y-6 lg:col-span-5">
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
            <h2 className="text-base font-semibold text-slate-900">Outreach Pipeline Status</h2>
            <p className="mt-0.5 text-xs text-slate-500">
              {analytics?.honestyNotice}
            </p>
            <div className="mt-4 h-52 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData} margin={{ top: 5, right: 10, left: -20, bottom: 5 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="status" tick={{ fontSize: 10, fill: '#475569' }} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#475569' }} />
                  <Tooltip />
                  <Bar dataKey="count" fill="#2563EB" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-semibold text-slate-900">Recent Outreach Activity</h2>
              <Link to="/outreach" className="text-xs font-semibold text-brand-600 hover:underline">
                Open tracker
              </Link>
            </div>
            {recentOutreach.length === 0 ? (
              <p className="mt-4 text-xs text-slate-500">
                No outreach activity recorded yet. Generate an email from Discovery to start tracking.
              </p>
            ) : (
              <ul className="mt-3 divide-y divide-slate-100">
                {recentOutreach.map((item) => (
                  <li key={item.id} className="flex items-center justify-between py-2.5 text-xs">
                    <div className="min-w-0 pr-3">
                      <p className="truncate font-semibold text-slate-800">
                        {item.startupName} • {item.founderName}
                      </p>
                      <p className="truncate text-slate-500">{item.emailSubject}</p>
                    </div>
                    <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-medium text-slate-700">
                      <CheckCircle2 className="h-3 w-3 text-brand-600" />
                      {item.status}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
