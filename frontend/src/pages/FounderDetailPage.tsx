import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  ExternalLink,
  Mail,
  ShieldCheck,
  SearchCheck,
  Plus,
  AlertTriangle,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { founderApi } from '../api/services';
import { VerificationBadge } from '../components/VerificationBadge';
import type {
  DiscoveryMethod,
  DomainVerificationResponse,
  EmailContactType,
  FounderDetail,
  VerificationStatus,
} from '../types';

export const FounderDetailPage: React.FC = () => {
  const { id } = useParams();
  const [founder, setFounder] = useState<FounderDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [checkingDns, setCheckingDns] = useState(false);
  const [dnsResult, setDnsResult] = useState<DomainVerificationResponse | null>(null);

  const [emailInput, setEmailInput] = useState('');
  const [contactType, setContactType] = useState<EmailContactType>('FOUNDER_DIRECT');
  const [discoveryMethod, setDiscoveryMethod] = useState<DiscoveryMethod>('MANUAL_ENTRY');
  const [verificationStatus, setVerificationStatus] =
    useState<VerificationStatus>('INFERRED_UNVERIFIED');
  const [sourceUrl, setSourceUrl] = useState('');
  const [notes, setNotes] = useState('');
  const [runMxCheck, setRunMxCheck] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const loadFounder = async () => {
    if (!id) return;
    try {
      const data = await founderApi.getFounder(Number(id));
      setFounder(data);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to load founder details.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadFounder();
  }, [id]);

  const handleDomainCheck = async () => {
    if (!founder) return;
    setCheckingDns(true);
    try {
      const res = await founderApi.verifyDomain(founder.id);
      setDnsResult(res);
      toast.success(`DNS check complete for ${res.domain}`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Domain verification failed.');
    } finally {
      setCheckingDns(false);
    }
  };

  const handleAddEmail = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!founder) return;
    setSubmitting(true);
    try {
      await founderApi.addEmail(founder.id, {
        email: emailInput,
        contactType,
        sourceUrl: sourceUrl || undefined,
        discoveryMethod,
        verificationStatus,
        notes: notes || undefined,
        runMxCheck,
      });
      toast.success('Contact email record saved with verification provenance.');
      setEmailInput('');
      setSourceUrl('');
      setNotes('');
      await loadFounder();
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not save email record.');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading founder profile...</div>;
  }

  if (!founder) {
    return <div className="p-8 text-sm text-slate-500">Founder not found.</div>;
  }

  return (
    <div className="space-y-6">
      <Link
        to={`/startups/${founder.startupId}`}
        className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-600 hover:text-navy-900"
      >
        <ArrowLeft className="h-3.5 w-3.5" /> Back to {founder.startupName}
      </Link>

      {/* Header Card */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-navy-900">{founder.name}</h1>
            <p className="mt-1 text-sm font-medium text-brand-700">
              {founder.role} at {founder.startupName}
            </p>
            <p className="mt-3 max-w-2xl text-sm text-slate-600">{founder.background}</p>
          </div>
          <Link
            to={`/compose?startupId=${founder.startupId}&founderId=${founder.id}`}
            className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-brand-700"
          >
            <Mail className="h-4 w-4" /> Compose Cold Email
          </Link>
        </div>

        <div className="mt-5 flex flex-wrap gap-4 border-t border-slate-100 pt-4 text-xs text-slate-600">
          <span>
            Company:{' '}
            <a href={founder.startupWebsite} target="_blank" rel="noreferrer" className="font-semibold text-brand-600 hover:underline">
              {founder.startupName}
            </a>
          </span>
          <span>Industry: <strong>{founder.startupIndustry}</strong></span>
          <span>Location: <strong>{founder.startupLocation}</strong></span>
          {founder.publicProfileUrl ? (
            <a
              href={founder.publicProfileUrl}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1 font-semibold text-brand-600 hover:underline"
            >
              Public Profile <ExternalLink className="h-3 w-3" />
            </a>
          ) : (
            <span>Public Profile: Not publicly available</span>
          )}
        </div>
      </div>

      {/* Email Verification Records + DNS/MX Check */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="space-y-4 lg:col-span-7">
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-base font-semibold text-navy-900">Contact Discovery & Verification</h2>
                <p className="text-xs text-slate-500">
                  We never present guessed patterns or MX records as proof a personal mailbox exists.
                </p>
              </div>
              <button
                type="button"
                onClick={handleDomainCheck}
                disabled={checkingDns}
                className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2 text-xs font-semibold text-slate-800 hover:bg-slate-100"
              >
                <SearchCheck className="h-4 w-4 text-brand-600" />
                {checkingDns ? 'Checking DNS/MX...' : 'Run DNS / MX Domain Check'}
              </button>
            </div>

            {founder.emails.length === 0 ? (
              <div className="mt-4 rounded-xl border border-dashed border-slate-200 bg-slate-50 p-4 text-xs text-slate-600">
                Direct founder email: <strong>Not publicly available</strong>. Use the DNS/MX check or add a
                verified contact URL on the right.
              </div>
            ) : (
              <div className="mt-4 space-y-3">
                {founder.emails.map((em) => (
                  <div key={em.id} className="rounded-xl border border-slate-200 p-4 text-xs">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-mono text-sm font-semibold text-slate-900">{em.email}</span>
                      <VerificationBadge status={em.verificationStatus} />
                    </div>
                    <div className="mt-2 flex flex-wrap gap-3 text-slate-500">
                      <span>Type: {em.contactType}</span>
                      <span>Method: {em.discoveryMethod}</span>
                      <span>Confidence: {em.confidenceLevel}</span>
                    </div>
                    {em.mxRecords && (
                      <p className="mt-1.5 font-mono text-[11px] text-slate-500">MX: {em.mxRecords}</p>
                    )}
                    {em.notes && <p className="mt-1.5 text-slate-600">{em.notes}</p>}
                    {em.sourceUrl && (
                      <a
                        href={em.sourceUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="mt-2 inline-flex items-center gap-1 text-brand-600 hover:underline"
                      >
                        Source URL <ExternalLink className="h-3 w-3" />
                      </a>
                    )}
                  </div>
                ))}
              </div>
            )}

            {dnsResult && (
              <div className="mt-5 rounded-xl border border-sky-200 bg-sky-50/70 p-4 text-xs space-y-2">
                <div className="flex items-center justify-between">
                  <span className="font-semibold text-navy-900">
                    DNS Verification Result for {dnsResult.domain}
                  </span>
                  <VerificationBadge status={dnsResult.resultingStatus} compact />
                </div>
                <p className="text-slate-700">{dnsResult.disclaimer}</p>
                {dnsResult.mxRecords.length > 0 && (
                  <div className="rounded-lg bg-white p-2 font-mono text-[11px] text-slate-600">
                    MX Records: {dnsResult.mxRecords.join(' | ')}
                  </div>
                )}
                {dnsResult.unverifiedPatternCandidates.length > 0 && (
                  <div className="pt-1">
                    <p className="flex items-center gap-1 font-semibold text-amber-800">
                      <AlertTriangle className="h-3.5 w-3.5" />
                      Unverified Pattern Candidates (NOT confirmed mailboxes):
                    </p>
                    <div className="mt-1 flex flex-wrap gap-1.5">
                      {dnsResult.unverifiedPatternCandidates.map((p) => (
                        <span
                          key={p}
                          className="rounded-md border border-orange-200 bg-orange-50 px-2 py-0.5 font-mono text-[11px] text-orange-800"
                        >
                          {p}
                        </span>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>

        {/* Manual Correction / Addition Workflow */}
        <div className="lg:col-span-5">
          <form
            onSubmit={handleAddEmail}
            className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-4"
          >
            <div className="flex items-center gap-2">
              <ShieldCheck className="h-5 w-5 text-brand-600" />
              <h2 className="text-base font-semibold text-navy-900">Add or Correct Contact Email</h2>
            </div>
            <p className="text-xs text-slate-500">
              To mark an email as <span className="font-mono">PUBLICLY_PUBLISHED</span>, you must provide a
              public source URL; otherwise it is automatically stored as{' '}
              <span className="font-mono">INFERRED_UNVERIFIED</span>.
            </p>

            <div>
              <label className="text-xs font-semibold text-slate-600">Email Address *</label>
              <input
                type="email"
                required
                value={emailInput}
                onChange={(e) => setEmailInput(e.target.value)}
                placeholder="contact@company.com"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              <div>
                <label className="text-xs font-semibold text-slate-600">Contact Type</label>
                <select
                  value={contactType}
                  onChange={(e) => setContactType(e.target.value as EmailContactType)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
                >
                  <option value="FOUNDER_DIRECT">FOUNDER_DIRECT</option>
                  <option value="COMPANY_PUBLIC">COMPANY_PUBLIC</option>
                  <option value="PATTERN_SUGGESTION">PATTERN_SUGGESTION</option>
                </select>
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-600">Discovery Method</label>
                <select
                  value={discoveryMethod}
                  onChange={(e) => setDiscoveryMethod(e.target.value as DiscoveryMethod)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
                >
                  <option value="MANUAL_ENTRY">MANUAL_ENTRY</option>
                  <option value="OFFICIAL_CONTACT_PAGE">OFFICIAL_CONTACT_PAGE</option>
                  <option value="FOUNDER_PUBLIC_PROFILE">FOUNDER_PUBLIC_PROFILE</option>
                  <option value="PRESS_RELEASE">PRESS_RELEASE</option>
                  <option value="ACCELERATOR_PROFILE">ACCELERATOR_PROFILE</option>
                  <option value="DOMAIN_MX_CHECK">DOMAIN_MX_CHECK</option>
                </select>
              </div>
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">Verification Status</label>
              <select
                value={verificationStatus}
                onChange={(e) => setVerificationStatus(e.target.value as VerificationStatus)}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              >
                <option value="PUBLICLY_PUBLISHED">PUBLICLY_PUBLISHED (requires source URL)</option>
                <option value="MX_VALID">MX_VALID</option>
                <option value="DOMAIN_VALID">DOMAIN_VALID</option>
                <option value="INFERRED_UNVERIFIED">INFERRED_UNVERIFIED</option>
                <option value="UNKNOWN">UNKNOWN</option>
              </select>
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">Source URL</label>
              <input
                type="url"
                value={sourceUrl}
                onChange={(e) => setSourceUrl(e.target.value)}
                placeholder="https://company.com/contact"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">Notes</label>
              <textarea
                rows={2}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Where was this contact observed?"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              />
            </div>

            <label className="flex items-center gap-2 text-xs text-slate-700">
              <input
                type="checkbox"
                checked={runMxCheck}
                onChange={(e) => setRunMxCheck(e.target.checked)}
                className="rounded border-slate-300 text-brand-600"
              />
              Verify domain DNS/MX records automatically on save
            </label>

            <button
              type="submit"
              disabled={submitting}
              className="flex w-full items-center justify-center gap-2 rounded-xl bg-navy-900 px-4 py-2.5 text-sm font-semibold text-white hover:bg-navy-800 disabled:opacity-50"
            >
              <Plus className="h-4 w-4" />
              {submitting ? 'Saving...' : 'Save Contact Record'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
};
