import React, { useEffect, useState } from 'react';
import { ShieldCheck, Cpu, SlidersHorizontal, MailCheck } from 'lucide-react';
import toast from 'react-hot-toast';
import { settingsApi } from '../api/services';
import type { RuntimeSettings } from '../types';

export const SettingsPage: React.FC = () => {
  const [settings, setSettings] = useState<RuntimeSettings | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    settingsApi
      .getRuntime()
      .then(setSettings)
      .catch((err) => toast.error(err.message))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading runtime settings...</div>;
  }

  return (
    <div className="max-w-4xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-navy-900">Settings & Guardrails</h1>
        <p className="mt-1 text-sm text-slate-500">
          Inspect active safety guards, AI provider fallback mode, and matching weights.
        </p>
      </div>

      {/* Safety Guard */}
      <div className="rounded-2xl border border-emerald-200 bg-white p-6 shadow-card space-y-3">
        <div className="flex items-center gap-2.5 text-emerald-700">
          <ShieldCheck className="h-5 w-5" />
          <h2 className="text-base font-semibold">Email Safety Guardrail</h2>
        </div>
        <p className="text-sm text-slate-700">{settings?.safetyNotice}</p>
        <div className="grid gap-4 pt-2 sm:grid-cols-2 text-xs">
          <div className="rounded-xl bg-slate-50 p-3.5">
            <span className="font-semibold text-slate-500">Allowed TEST_EMAIL Recipient</span>
            <p className="mt-1 font-mono text-sm font-semibold text-navy-900">
              {settings?.testEmailConfigured || 'Not configured'}
            </p>
          </div>
          <div className="rounded-xl bg-slate-50 p-3.5">
            <span className="font-semibold text-slate-500">SMTP Delivery Mode</span>
            <p className="mt-1 flex items-center gap-1.5 text-sm font-semibold text-navy-900">
              <MailCheck className="h-4 w-4 text-brand-600" />
              {settings?.smtpEnabled ? 'SMTP Enabled (TEST_EMAIL only)' : 'Simulated Test-Send Mode'}
            </p>
          </div>
        </div>
      </div>

      {/* AI Configuration */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-3">
        <div className="flex items-center gap-2.5 text-navy-900">
          <Cpu className="h-5 w-5 text-brand-600" />
          <h2 className="text-base font-semibold">AI Generation Architecture</h2>
        </div>
        <p className="text-xs text-slate-500">
          FounderReach requires zero paid API keys. Local Ollama runs optionally behind{' '}
          <span className="font-mono">EmailGenerationService</span> with deterministic fallback to{' '}
          <span className="font-mono">RuleBasedEmailGenerationService</span>.
        </p>
        <div className="grid gap-4 pt-2 sm:grid-cols-3 text-xs">
          <div className="rounded-xl bg-slate-50 p-3.5">
            <span className="font-semibold text-slate-500">Ollama Enabled</span>
            <p className="mt-1 font-semibold text-slate-900">
              {settings?.ollamaEnabled ? 'Yes' : 'No (Rule-Based Default)'}
            </p>
          </div>
          <div className="rounded-xl bg-slate-50 p-3.5">
            <span className="font-semibold text-slate-500">Ollama Live Ping</span>
            <p className="mt-1 font-semibold text-slate-900">
              {settings?.ollamaAvailable ? 'Reachable' : 'Offline / Not Running'}
            </p>
          </div>
          <div className="rounded-xl bg-slate-50 p-3.5">
            <span className="font-semibold text-slate-500">Configured Model</span>
            <p className="mt-1 font-mono font-semibold text-slate-900">{settings?.ollamaModel}</p>
          </div>
        </div>
      </div>

      {/* Matching Weights */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-3">
        <div className="flex items-center gap-2.5 text-navy-900">
          <SlidersHorizontal className="h-5 w-5 text-brand-600" />
          <h2 className="text-base font-semibold">Configurable Matching Engine Weights</h2>
        </div>
        <p className="text-xs text-slate-500">
          Initial transparent scoring weights configured in <span className="font-mono">application.yml</span>.
        </p>
        <div className="grid gap-3 pt-2 sm:grid-cols-5">
          {settings &&
            Object.entries(settings.matchingWeights).map(([dim, weight]) => (
              <div key={dim} className="rounded-xl border border-slate-100 bg-slate-50 p-3 text-center">
                <p className="text-[11px] font-semibold uppercase text-slate-500">{dim}</p>
                <p className="mt-1 text-lg font-bold text-brand-700">{Math.round(weight * 100)}%</p>
              </div>
            ))}
        </div>
      </div>
    </div>
  );
};
