import React, { useEffect, useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import {
  Sparkles,
  RefreshCw,
  Copy,
  Save,
  Send,
  ShieldCheck,
  AlertTriangle,
  ExternalLink,
  CheckCircle2,
  Eye,
  Cpu,
  Mail,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { emailApi, settingsApi, startupApi } from '../api/services';
import { VerificationBadge } from '../components/VerificationBadge';
import type {
  EmailDraft,
  EmailDraftStatus,
  OutreachPurpose,
  RuntimeSettings,
  StartupSummary,
  TestSendResponse,
} from '../types';

export const EmailComposerPage: React.FC = () => {
  const { id } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const [drafts, setDrafts] = useState<EmailDraft[]>([]);
  const [startups, setStartups] = useState<StartupSummary[]>([]);
  const [settings, setSettings] = useState<RuntimeSettings | null>(null);
  const [selectedDraft, setSelectedDraft] = useState<EmailDraft | null>(null);

  const [selectedStartupId, setSelectedStartupId] = useState<number>(
    Number(searchParams.get('startupId')) || 0
  );
  const [selectedFounderId, setSelectedFounderId] = useState<number>(
    Number(searchParams.get('founderId')) || 0
  );
  const [purpose, setPurpose] = useState<OutreachPurpose>('EXPLORING_OPPORTUNITIES');
  const [preferOllama, setPreferOllama] = useState(false);
  const [customFocusNote, setCustomFocusNote] = useState('');

  const [subject, setSubject] = useState('');
  const [body, setBody] = useState('');
  const [draftStatus, setDraftStatus] = useState<EmailDraftStatus>('DRAFT');
  const [testRecipient, setTestRecipient] = useState('');
  const [previewOpen, setPreviewOpen] = useState(false);
  const [lastSendResult, setLastSendResult] = useState<TestSendResponse | null>(null);

  const [loading, setLoading] = useState(true);
  const [generating, setGenerating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [sending, setSending] = useState(false);

  const loadDraftIntoEditor = (draft: EmailDraft) => {
    setSelectedDraft(draft);
    setSelectedStartupId(draft.startupId);
    setSelectedFounderId(draft.founderId);
    setSubject(draft.subject);
    setBody(draft.body);
    setDraftStatus(draft.status);
    setLastSendResult(null);
  };

  useEffect(() => {
    const init = async () => {
      try {
        const [draftList, startupPage, runtime] = await Promise.all([
          emailApi.list(),
          startupApi.listStartups({ page: 0, size: 100, sortBy: 'relevance' }),
          settingsApi.getRuntime(),
        ]);
        setDrafts(draftList);
        setStartups(startupPage.items);
        setSettings(runtime);
        setTestRecipient(runtime.testEmailConfigured || '');

        if (id) {
          const found = await emailApi.get(Number(id));
          loadDraftIntoEditor(found);
        } else if (searchParams.get('startupId') && startupPage.items.length > 0) {
          const stId = Number(searchParams.get('startupId'));
          const st = startupPage.items.find((s) => s.id === stId);
          if (st && !searchParams.get('founderId') && st.founders[0]) {
            setSelectedFounderId(st.founders[0].id);
          }
        } else if (draftList.length > 0 && !searchParams.get('startupId')) {
          loadDraftIntoEditor(draftList[0]);
        } else if (startupPage.items.length > 0) {
          const first = startupPage.items[0];
          setSelectedStartupId(first.id);
          if (first.founders[0]) setSelectedFounderId(first.founders[0].id);
        }
      } catch (err) {
        toast.error(err instanceof Error ? err.message : 'Failed to initialize email studio.');
      } finally {
        setLoading(false);
      }
    };
    init();
  }, [id]);

  const currentStartup = startups.find((s) => s.id === selectedStartupId) || null;
  const availableFounders = currentStartup?.founders || [];

  const handleStartupChange = (newStartupId: number) => {
    setSelectedStartupId(newStartupId);
    const found = startups.find((s) => s.id === newStartupId);
    setSelectedFounderId(found?.founders[0]?.id || 0);
  };

  const handleGenerate = async () => {
    if (!selectedStartupId || !selectedFounderId) {
      toast.error('Select a startup and a founder first.');
      return;
    }
    setGenerating(true);
    try {
      const created = await emailApi.generate({
        startupId: selectedStartupId,
        founderId: selectedFounderId,
        purpose,
        preferOllama,
        customFocusNote: customFocusNote || undefined,
      });
      setDrafts((prev) => [created, ...prev.filter((d) => d.id !== created.id)]);
      loadDraftIntoEditor(created);
      toast.success(`Email generated (${created.generationMode})!`);
      navigate(`/emails/${created.id}`, { replace: true });
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to generate email.');
    } finally {
      setGenerating(false);
    }
  };

  const handleSave = async () => {
    if (!selectedDraft) {
      toast.error('Generate a draft first before saving.');
      return;
    }
    setSaving(true);
    try {
      const updated = await emailApi.update(selectedDraft.id, {
        subject,
        body,
        status: draftStatus === 'TEST_SENT' ? undefined : draftStatus,
      });
      loadDraftIntoEditor(updated);
      setDrafts((prev) => prev.map((d) => (d.id === updated.id ? updated : d)));
      toast.success('Draft saved!');
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to save draft.');
    } finally {
      setSaving(false);
    }
  };

  const handleCopy = async () => {
    if (!subject && !body) return;
    await navigator.clipboard.writeText(`Subject: ${subject}\n\n${body}`);
    toast.success('Email copied to clipboard!');
  };

  const handleTestSend = async () => {
    if (!selectedDraft) {
      toast.error('Generate or select a draft first.');
      return;
    }
    setSending(true);
    try {
      // Save latest edits before test-send
      await emailApi.update(selectedDraft.id, { subject, body });
      const res = await emailApi.testSend(selectedDraft.id, testRecipient);
      setLastSendResult(res);
      const refreshed = await emailApi.get(selectedDraft.id);
      loadDraftIntoEditor(refreshed);
      setDrafts((prev) => prev.map((d) => (d.id === refreshed.id ? refreshed : d)));
      toast.success(res.externalEmailDelivered ? 'Test email delivered!' : 'Simulated test-send recorded.');
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Safety guard blocked send.');
    } finally {
      setSending(false);
    }
  };

  const liveWordCount = body.trim() ? body.trim().split(/\s+/).length : 0;
  const wordCountOptimal = liveWordCount >= 80 && liveWordCount <= 150;

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading Email Studio...</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-navy-900">AI Cold Email Studio</h1>
          <p className="mt-1 text-sm text-slate-500">
            Generate grounded, 80–150 word outreach notes backed strictly by verified user & startup data.
          </p>
        </div>
        <div className="inline-flex items-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 px-3.5 py-2 text-xs font-semibold text-emerald-800">
          <ShieldCheck className="h-4 w-4" />
          Test-Send Locked to: <span className="font-mono">{settings?.testEmailConfigured}</span>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-12">
        {/* Left Control Pane & Draft History */}
        <div className="space-y-5 lg:col-span-4">
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card space-y-4">
            <h2 className="flex items-center gap-2 text-sm font-semibold text-navy-900">
              <Sparkles className="h-4 w-4 text-brand-600" />
              Generator Configuration
            </h2>

            <div>
              <label className="text-xs font-semibold text-slate-600">Target Startup</label>
              <select
                value={selectedStartupId}
                onChange={(e) => handleStartupChange(Number(e.target.value))}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              >
                {startups.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name} ({s.industry})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">Founder</label>
              <select
                value={selectedFounderId}
                onChange={(e) => setSelectedFounderId(Number(e.target.value))}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              >
                {availableFounders.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name} — {f.role}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">Outreach Goal</label>
              <select
                value={purpose}
                onChange={(e) => setPurpose(e.target.value as OutreachPurpose)}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              >
                <option value="EXPLORING_OPPORTUNITIES">Exploring Opportunities</option>
                <option value="INTERNSHIP">Internship Inquiry</option>
                <option value="FULL_TIME_ROLE">Full-Time Engineering / Role</option>
                <option value="PRODUCT_CHAT">Product / Stack Conversation</option>
              </select>
            </div>

            <div>
              <label className="text-xs font-semibold text-slate-600">
                Optional Focus Note (Verified Interest)
              </label>
              <input
                value={customFocusNote}
                onChange={(e) => setCustomFocusNote(e.target.value)}
                placeholder="e.g. your OpenTelemetry ingestion pipeline"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              />
            </div>

            <div className="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs">
              <label className="flex items-center justify-between gap-2 font-medium text-slate-800">
                <span className="flex items-center gap-1.5">
                  <Cpu className="h-3.5 w-3.5 text-brand-600" />
                  Prefer Local Ollama LLM
                </span>
                <input
                  type="checkbox"
                  checked={preferOllama}
                  onChange={(e) => setPreferOllama(e.target.checked)}
                  className="rounded border-slate-300 text-brand-600"
                />
              </label>
              <p className="mt-1 text-[11px] text-slate-500">
                Ollama status:{' '}
                {settings?.ollamaAvailable ? (
                  <span className="font-semibold text-emerald-700">
                    Connected ({settings.ollamaModel})
                  </span>
                ) : (
                  <span>Offline/Disabled — uses verified Rule-Based fallback automatically</span>
                )}
              </p>
            </div>

            <button
              type="button"
              onClick={handleGenerate}
              disabled={generating}
              className="flex w-full items-center justify-center gap-2 rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-brand-700 disabled:opacity-50"
            >
              <RefreshCw className={`h-4 w-4 ${generating ? 'animate-spin' : ''}`} />
              {generating ? 'Generating...' : selectedDraft ? 'Generate / Regenerate Draft' : 'Generate Cold Email'}
            </button>
          </div>

          {/* Saved Drafts List */}
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
            <h2 className="text-sm font-semibold text-navy-900">Saved Drafts ({drafts.length})</h2>
            {drafts.length === 0 ? (
              <p className="mt-3 text-xs text-slate-500">No drafts yet. Generate your first cold email above.</p>
            ) : (
              <ul className="mt-3 max-h-80 space-y-2 overflow-y-auto pr-1">
                {drafts.map((d) => (
                  <li key={d.id}>
                    <button
                      type="button"
                      onClick={() => loadDraftIntoEditor(d)}
                      className={`w-full rounded-xl border p-3 text-left text-xs transition ${
                        selectedDraft?.id === d.id
                          ? 'border-brand-600 bg-brand-50/50'
                          : 'border-slate-200 hover:bg-slate-50'
                      }`}
                    >
                      <div className="flex items-center justify-between font-semibold text-slate-900">
                        <span className="truncate">{d.startupName}</span>
                        <span className="rounded bg-slate-100 px-1.5 py-0.5 text-[10px] text-slate-600">
                          {d.status}
                        </span>
                      </div>
                      <p className="mt-0.5 truncate text-slate-500">{d.founderName}</p>
                      <p className="mt-1 truncate text-[11px] text-slate-700">{d.subject}</p>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>

        {/* Right Composer Editor */}
        <div className="space-y-5 lg:col-span-8">
          {!selectedDraft ? (
            <div className="flex h-full min-h-[400px] flex-col items-center justify-center rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center">
              <Mail className="h-10 w-10 text-slate-300" />
              <h3 className="mt-3 text-base font-semibold text-slate-900">Ready to Draft</h3>
              <p className="mt-1 max-w-md text-xs text-slate-500">
                Choose a startup and founder on the left, then click Generate Cold Email to produce a
                concise, fact-checked outreach note.
              </p>
            </div>
          ) : (
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-5">
              {/* Recipient Header */}
              <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
                <div>
                  <h2 className="text-lg font-bold text-navy-900">
                    To: {selectedDraft.founderName} ({selectedDraft.founderRole})
                  </h2>
                  <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-600">
                    <span>{selectedDraft.startupName}</span>
                    <span>•</span>
                    <span className="font-mono">{selectedDraft.founderContactEmail}</span>
                    <VerificationBadge status={selectedDraft.founderContactStatus} compact />
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <span
                    className={`rounded-full px-2.5 py-1 text-xs font-semibold ${
                      wordCountOptimal
                        ? 'bg-emerald-50 text-emerald-700'
                        : 'bg-amber-50 text-amber-700'
                    }`}
                  >
                    {liveWordCount} words (target 80–150)
                  </span>
                </div>
              </div>

              {/* Grounding Banner & Personalization Signals */}
              <div
                className={`rounded-xl border p-3.5 text-xs ${
                  selectedDraft.groundingVerified
                    ? 'border-emerald-200 bg-emerald-50/70 text-emerald-900'
                    : 'border-amber-200 bg-amber-50 text-amber-900'
                }`}
              >
                <div className="flex items-center justify-between gap-2 font-semibold">
                  <span className="flex items-center gap-1.5">
                    {selectedDraft.groundingVerified ? (
                      <CheckCircle2 className="h-4 w-4 text-emerald-700" />
                    ) : (
                      <AlertTriangle className="h-4 w-4 text-amber-600" />
                    )}
                    Grounding Check ({selectedDraft.generationMode})
                  </span>
                  <span className="font-mono text-[11px]">{selectedDraft.modelName}</span>
                </div>
                <p className="mt-1">{selectedDraft.groundingNotes}</p>
                {selectedDraft.personalizationSignals.length > 0 && (
                  <div className="mt-2 flex flex-wrap gap-1.5">
                    {selectedDraft.personalizationSignals.map((sig, i) => (
                      <span
                        key={i}
                        className="rounded-md bg-white/80 px-2 py-0.5 text-[11px] font-medium text-slate-700 shadow-2xs"
                      >
                        {sig}
                      </span>
                    ))}
                  </div>
                )}
              </div>

              {/* Subject & Body */}
              <div className="space-y-3">
                <div>
                  <label className="text-xs font-semibold text-slate-600">Subject</label>
                  <input
                    value={subject}
                    onChange={(e) => setSubject(e.target.value)}
                    className="mt-1 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm font-medium outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-600">Email Body</label>
                  <textarea
                    rows={10}
                    value={body}
                    onChange={(e) => setBody(e.target.value)}
                    className="mt-1 w-full rounded-xl border border-slate-200 px-3.5 py-3 text-sm leading-relaxed outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20"
                  />
                </div>
              </div>

              {/* Action Buttons */}
              <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-4">
                <div className="flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    onClick={handleSave}
                    disabled={saving}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-navy-900 px-4 py-2 text-xs font-semibold text-white hover:bg-navy-800"
                  >
                    <Save className="h-3.5 w-3.5" />
                    {saving ? 'Saving...' : 'Save Draft'}
                  </button>
                  <button
                    type="button"
                    onClick={handleCopy}
                    className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    <Copy className="h-3.5 w-3.5" /> Copy
                  </button>
                  <button
                    type="button"
                    onClick={() => setPreviewOpen(!previewOpen)}
                    className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    <Eye className="h-3.5 w-3.5" /> {previewOpen ? 'Hide Preview' : 'Preview'}
                  </button>
                </div>

                {selectedDraft.sources.length > 0 && (
                  <a
                    href={selectedDraft.sources[0].sourceUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 text-xs font-medium text-brand-600 hover:underline"
                  >
                    Verify Source ({selectedDraft.sources[0].sourceName}) <ExternalLink className="h-3 w-3" />
                  </a>
                )}
              </div>

              {previewOpen && (
                <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-sm">
                  <p className="text-xs font-semibold uppercase tracking-wide text-slate-400">Email Preview</p>
                  <p className="mt-2 font-semibold text-slate-900">Subject: {subject}</p>
                  <pre className="mt-3 whitespace-pre-wrap font-sans text-sm leading-relaxed text-slate-700">
                    {body}
                  </pre>
                </div>
              )}

              {/* Safe Test-Send Panel */}
              <div className="rounded-xl border border-slate-200 bg-slate-50/80 p-4 space-y-3">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2 text-xs font-semibold text-navy-900">
                    <ShieldCheck className="h-4 w-4 text-emerald-600" />
                    Safe Test-Only Sending (No Real Founder Delivery)
                  </div>
                  <span className="rounded bg-white px-2 py-0.5 text-[11px] font-medium text-slate-600">
                    {settings?.smtpEnabled ? 'SMTP Active' : 'Simulated Fallback Active'}
                  </span>
                </div>
                <div className="flex flex-wrap gap-2">
                  <input
                    type="email"
                    value={testRecipient}
                    onChange={(e) => setTestRecipient(e.target.value)}
                    placeholder="Must match configured TEST_EMAIL"
                    className="flex-1 min-w-[220px] rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-mono"
                  />
                  <button
                    type="button"
                    onClick={handleTestSend}
                    disabled={sending}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white hover:bg-brand-700 disabled:opacity-50"
                  >
                    <Send className="h-3.5 w-3.5" />
                    {sending ? 'Sending Test...' : 'Send Test to My Email'}
                  </button>
                </div>
                {lastSendResult && (
                  <div
                    className={`rounded-lg border px-3 py-2 text-xs ${
                      lastSendResult.externalEmailDelivered
                        ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                        : 'border-sky-200 bg-sky-50 text-sky-900'
                    }`}
                  >
                    <strong>{lastSendResult.deliveryMode}:</strong> {lastSendResult.message}
                  </div>
                )}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
