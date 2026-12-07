import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Sparkles,
  ShieldCheck,
  Database,
  CheckCircle2,
  ArrowRight,
  Compass,
  Mail,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { authApi } from '../api/services';
import { useAuth } from '../context/AuthContext';

export const LandingLoginPage: React.FC = () => {
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const { setAuthSession, isAuthenticated, onboardingCompleted } = useAuth();
  const navigate = useNavigate();

  if (isAuthenticated) {
    navigate(onboardingCompleted ? '/dashboard' : '/onboarding', { replace: true });
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setLoading(true);
    try {
      const auth =
        mode === 'register'
          ? await authApi.register(fullName, email, password)
          : await authApi.login(email, password);
      setAuthSession(auth);
      toast.success(mode === 'register' ? 'Account created! Let us build your profile.' : 'Welcome back!');
      navigate(auth.onboardingCompleted ? '/dashboard' : '/onboarding');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Authentication failed.';
      setErrorMsg(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  };

  const handleDemoLogin = async () => {
    setErrorMsg(null);
    setLoading(true);
    try {
      const auth = await authApi.login('demo@founderreach.in', 'DemoPass@123');
      setAuthSession(auth);
      toast.success('Signed in to demo profile (Arjun Mehta)');
      navigate('/dashboard');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Demo sign-in failed.';
      setErrorMsg(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F8FAFC] text-slate-900">
      {/* Top Navbar */}
      <header className="border-b border-slate-200/80 bg-white/80 backdrop-blur-sm">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-4 sm:px-6">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-navy-900 text-white shadow-sm">
              <Sparkles className="h-4 w-4 text-brand-500" />
            </div>
            <div>
              <span className="text-lg font-bold tracking-tight text-navy-900">FounderReach</span>
              <span className="ml-2 hidden rounded-full bg-brand-50 px-2 py-0.5 text-[11px] font-medium text-brand-700 sm:inline">
                India Startup Outreach
              </span>
            </div>
          </div>
          <div className="flex items-center gap-3">
            <button
              onClick={handleDemoLogin}
              disabled={loading}
              className="rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 shadow-xs transition hover:bg-slate-50"
            >
              Try Demo Account
            </button>
          </div>
        </div>
      </header>

      <div className="mx-auto grid max-w-6xl gap-10 px-4 py-12 sm:px-6 lg:grid-cols-12 lg:items-center lg:py-16">
        {/* Left Hero */}
        <div className="space-y-6 lg:col-span-7">
          <div className="inline-flex items-center gap-2 rounded-full border border-brand-100 bg-brand-50 px-3 py-1 text-xs font-medium text-brand-700">
            <ShieldCheck className="h-3.5 w-3.5" />
            Zero-fabrication data provenance • Safe TEST_EMAIL sandbox
          </div>

          <h1 className="text-3xl font-bold tracking-tight text-navy-900 sm:text-4xl lg:text-5xl">
            Discover relevant Indian startups & reach founders with grounded cold emails.
          </h1>

          <p className="max-w-xl text-base leading-relaxed text-slate-600">
            Upload your resume, inspect explainable match scores across verified Indian startups, verify
            domain email routing transparently, and craft 80–150 word outreach notes tailored strictly
            to real facts.
          </p>

          <div className="grid gap-4 pt-2 sm:grid-cols-3">
            <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-card">
              <Database className="h-5 w-5 text-brand-600" />
              <h3 className="mt-2 text-sm font-semibold text-slate-900">Verified Dataset</h3>
              <p className="mt-1 text-xs text-slate-500">
                34+ real Indian startups with clickable sources and explicit availability labels.
              </p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-card">
              <Compass className="h-5 w-5 text-brand-600" />
              <h3 className="mt-2 text-sm font-semibold text-slate-900">Explainable Ranking</h3>
              <p className="mt-1 text-xs text-slate-500">
                Weighted scoring across skills, industry, projects, goals, and location.
              </p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-card">
              <Mail className="h-5 w-5 text-brand-600" />
              <h3 className="mt-2 text-sm font-semibold text-slate-900">Anti-Hallucination AI</h3>
              <p className="mt-1 text-xs text-slate-500">
                Deterministic generator + optional local Ollama behind strict grounding checks.
              </p>
            </div>
          </div>
        </div>

        {/* Right Auth Card */}
        <div className="lg:col-span-5">
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-lg sm:p-8">
            <div className="mb-6 flex rounded-xl bg-slate-100 p-1">
              <button
                type="button"
                onClick={() => {
                  setMode('login');
                  setErrorMsg(null);
                }}
                className={`flex-1 rounded-lg py-2 text-sm font-semibold transition ${
                  mode === 'login' ? 'bg-white text-navy-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                Sign In
              </button>
              <button
                type="button"
                onClick={() => {
                  setMode('register');
                  setErrorMsg(null);
                }}
                className={`flex-1 rounded-lg py-2 text-sm font-semibold transition ${
                  mode === 'register' ? 'bg-white text-navy-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                Create Account
              </button>
            </div>

            {errorMsg && (
              <div
                role="alert"
                className="mb-4 rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs font-medium text-rose-700"
              >
                {errorMsg}
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
              {mode === 'register' && (
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
                    Full Name
                  </label>
                  <input
                    type="text"
                    required
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    placeholder="e.g. Riya Sharma"
                    className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm outline-none transition focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20"
                  />
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
                  Email Address
                </label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@example.com"
                  className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm outline-none transition focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
                  Password
                </label>
                <input
                  type="password"
                  required
                  minLength={8}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Minimum 8 characters"
                  className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm outline-none transition focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20"
                />
              </div>

              <button
                type="submit"
                disabled={loading}
                className="flex w-full items-center justify-center gap-2 rounded-xl bg-navy-900 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-navy-800 disabled:opacity-50"
              >
                {loading ? 'Please wait...' : mode === 'register' ? 'Create Account & Start' : 'Sign In'}
                <ArrowRight className="h-4 w-4" />
              </button>
            </form>

            <div className="mt-6 border-t border-slate-100 pt-5">
              <div className="rounded-xl bg-slate-50 p-3.5">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-xs font-semibold text-slate-800">Sample Demo Profile</p>
                    <p className="mt-0.5 font-mono text-[11px] text-slate-500">
                      demo@founderreach.in / DemoPass@123
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={handleDemoLogin}
                    disabled={loading}
                    className="rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700"
                  >
                    Quick Sign In
                  </button>
                </div>
                <div className="mt-2 flex items-center gap-1.5 text-[11px] text-slate-500">
                  <CheckCircle2 className="h-3.5 w-3.5 text-emerald-600" />
                  Pre-populated Java/React profile ready for immediate matching & drafting
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
