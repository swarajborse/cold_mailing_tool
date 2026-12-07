import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  ExternalLink,
  MapPin,
  Briefcase,
  Users,
  Calendar,
  Mail,
  ShieldAlert,
  Link2,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { startupApi } from '../api/services';
import { MatchScoreBadge } from '../components/MatchScoreBadge';
import { VerificationBadge } from '../components/VerificationBadge';
import type { StartupDetail } from '../types';

export const CompanyDetailPage: React.FC = () => {
  const { id } = useParams();
  const [startup, setStartup] = useState<StartupDetail | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!id) return;
    startupApi
      .getStartup(Number(id))
      .then(setStartup)
      .catch((err) => toast.error(err.message))
      .finally(() => setLoading(false));
  }, [id]);

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading startup profile...</div>;
  }

  if (!startup) {
    return (
      <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center">
        <p className="text-sm font-medium text-slate-700">Startup record not found.</p>
        <Link to="/discover" className="mt-3 inline-block text-xs font-semibold text-brand-600">
          Back to Discover
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <Link
        to="/discover"
        className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-600 hover:text-navy-900"
      >
        <ArrowLeft className="h-3.5 w-3.5" /> Back to Discovery
      </Link>

      {/* Company Hero */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-2xl font-bold text-navy-900">{startup.name}</h1>
              <span className="rounded-full bg-brand-50 px-3 py-1 text-xs font-semibold text-brand-700">
                {startup.industry}
              </span>
              {startup.match && <MatchScoreBadge score={startup.match.overallScore} size="md" />}
            </div>
            <p className="mt-3 max-w-3xl text-sm leading-relaxed text-slate-700">{startup.description}</p>
          </div>
        </div>

        {/* Metadata Grid */}
        <div className="mt-6 grid gap-4 border-t border-slate-100 pt-5 sm:grid-cols-2 lg:grid-cols-4 text-xs">
          <div>
            <span className="flex items-center gap-1 font-semibold text-slate-400">
              <MapPin className="h-3.5 w-3.5" /> Location
            </span>
            <p className="mt-1 font-medium text-slate-800">{startup.location}</p>
          </div>
          <div>
            <span className="flex items-center gap-1 font-semibold text-slate-400">
              <Briefcase className="h-3.5 w-3.5" /> Stage
            </span>
            <p className="mt-1 font-medium text-slate-800">{startup.stage}</p>
          </div>
          <div>
            <span className="flex items-center gap-1 font-semibold text-slate-400">
              <Users className="h-3.5 w-3.5" /> Team Size
            </span>
            <p className="mt-1 font-medium text-slate-800">{startup.companySize}</p>
          </div>
          <div>
            <span className="flex items-center gap-1 font-semibold text-slate-400">
              <Calendar className="h-3.5 w-3.5" /> Last Verified
            </span>
            <p className="mt-1 font-medium text-slate-800">
              {startup.lastVerifiedDate || 'Not publicly available'}
            </p>
          </div>
        </div>

        <div className="mt-4 grid gap-4 border-t border-slate-100 pt-4 sm:grid-cols-2 text-xs">
          <div>
            <span className="font-semibold text-slate-400">Funding Information</span>
            <p className="mt-1 font-medium text-slate-800">{startup.fundingInfo}</p>
          </div>
          <div>
            <span className="font-semibold text-slate-400">Public Company Contact Email</span>
            <p className="mt-1 font-medium text-slate-800">
              {startup.publicContactEmail || 'Not publicly available'}
            </p>
          </div>
        </div>

        {/* Clickable Links */}
        <div className="mt-5 flex flex-wrap gap-2.5 border-t border-slate-100 pt-4 text-xs">
          <a
            href={startup.website}
            target="_blank"
            rel="noreferrer"
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-1.5 font-semibold text-slate-700 hover:bg-slate-50"
          >
            Official Website <ExternalLink className="h-3.5 w-3.5" />
          </a>
          {startup.careersPage ? (
            <a
              href={startup.careersPage}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1.5 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-1.5 font-semibold text-emerald-700 hover:bg-emerald-100"
            >
              Careers Page <ExternalLink className="h-3.5 w-3.5" />
            </a>
          ) : (
            <span className="rounded-lg bg-slate-100 px-3 py-1.5 text-slate-500">
              Careers Page: Not publicly available
            </span>
          )}
          {startup.linkedinUrl ? (
            <a
              href={startup.linkedinUrl}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-1.5 font-semibold text-slate-700 hover:bg-slate-50"
            >
              LinkedIn / Directory <ExternalLink className="h-3.5 w-3.5" />
            </a>
          ) : (
            <span className="rounded-lg bg-slate-100 px-3 py-1.5 text-slate-500">
              LinkedIn URL: Not publicly available
            </span>
          )}
        </div>
      </div>

      {/* Explainable Match Breakdown */}
      {startup.match && (
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-semibold text-navy-900">Why {startup.name} Matches Your Profile</h2>
              <p className="mt-1 text-sm text-slate-700">{startup.match.explanation}</p>
            </div>
            <MatchScoreBadge score={startup.match.overallScore} size="md" />
          </div>

          <div className="grid gap-4 sm:grid-cols-5">
            {[
              { label: 'Skills (30%)', score: startup.match.skillScore },
              { label: 'Industry (25%)', score: startup.match.industryScore },
              { label: 'Interest (20%)', score: startup.match.careerInterestScore },
              { label: 'Experience (15%)', score: startup.match.experienceScore },
              { label: 'Location (10%)', score: startup.match.locationScore },
            ].map((dim) => (
              <div key={dim.label} className="rounded-xl border border-slate-100 bg-slate-50 p-3">
                <div className="flex justify-between text-xs font-semibold text-slate-700">
                  <span>{dim.label}</span>
                  <span>{dim.score}</span>
                </div>
                <div className="mt-2 h-1.5 w-full rounded-full bg-slate-200">
                  <div
                    className="h-full rounded-full bg-brand-600"
                    style={{ width: `${dim.score}%` }}
                  />
                </div>
              </div>
            ))}
          </div>

          <div className="flex items-start gap-2 rounded-xl bg-slate-50 p-3 text-xs text-slate-500">
            <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0 text-slate-400" />
            <span>{startup.match.factualBasisNotice}</span>
          </div>
        </div>
      )}

      {/* Founders & Source Provenance */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="space-y-4 lg:col-span-8">
          <h2 className="text-base font-semibold text-navy-900">Founders ({startup.founders.length})</h2>
          {startup.founders.map((founder) => (
            <div key={founder.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <Link
                    to={`/founders/${founder.id}`}
                    className="text-base font-semibold text-navy-900 hover:text-brand-600"
                  >
                    {founder.name}
                  </Link>
                  <p className="text-xs font-medium text-slate-500">{founder.role}</p>
                </div>
                <div className="flex gap-2">
                  <Link
                    to={`/founders/${founder.id}`}
                    className="rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    Founder & Email Verification
                  </Link>
                  <Link
                    to={`/compose?startupId=${startup.id}&founderId=${founder.id}`}
                    className="inline-flex items-center gap-1 rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700"
                  >
                    <Mail className="h-3.5 w-3.5" /> Draft Cold Email
                  </Link>
                </div>
              </div>

              <p className="mt-2.5 text-xs leading-relaxed text-slate-600">{founder.background}</p>

              <div className="mt-3 flex flex-wrap items-center gap-3 text-xs">
                {founder.publicProfileUrl ? (
                  <a
                    href={founder.publicProfileUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 font-medium text-brand-600 hover:underline"
                  >
                    Public Profile <ExternalLink className="h-3 w-3" />
                  </a>
                ) : (
                  <span className="text-slate-400">Public Profile URL: Not publicly available</span>
                )}
              </div>

              {/* Contact Records */}
              <div className="mt-4 border-t border-slate-100 pt-3">
                <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">
                  Contact Discovery Records
                </p>
                {founder.emails.length === 0 ? (
                  <p className="mt-1.5 text-xs text-slate-500">
                    Direct founder email: <strong>Not publicly available</strong>. Open Founder Details to
                    run a DNS/MX domain check or add a verified contact manually.
                  </p>
                ) : (
                  <div className="mt-2 space-y-2">
                    {founder.emails.map((em) => (
                      <div
                        key={em.id}
                        className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-slate-50 px-3 py-2 text-xs"
                      >
                        <div>
                          <span className="font-mono font-medium text-slate-800">{em.email}</span>
                          <span className="ml-2 text-[11px] text-slate-500">({em.contactType})</span>
                        </div>
                        <VerificationBadge status={em.verificationStatus} compact />
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          ))}
        </div>

        {/* Sources */}
        <div className="space-y-4 lg:col-span-4">
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
            <h2 className="flex items-center gap-2 text-base font-semibold text-navy-900">
              <Link2 className="h-4 w-4 text-brand-600" />
              Verified Data Sources
            </h2>
            <p className="mt-1 text-xs text-slate-500">
              Every startup record maintains explicit provenance links.
            </p>
            <ul className="mt-4 space-y-2.5 text-xs">
              {startup.sources.map((src) => (
                <li key={src.id} className="rounded-xl border border-slate-100 bg-slate-50 p-3">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-slate-800">{src.sourceName}</span>
                    <span className="rounded bg-white px-1.5 py-0.5 text-[10px] text-slate-500">
                      {src.sourceType}
                    </span>
                  </div>
                  <a
                    href={src.sourceUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="mt-1 inline-flex items-center gap-1 break-all text-brand-600 hover:underline"
                  >
                    {src.sourceUrl} <ExternalLink className="h-3 w-3 shrink-0" />
                  </a>
                </li>
              ))}
            </ul>
          </div>
        </div>
      </div>
    </div>
  );
};
