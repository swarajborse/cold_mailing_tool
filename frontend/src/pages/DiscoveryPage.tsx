import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Search,
  Filter,
  ExternalLink,
  Upload,
  Compass,
  MapPin,
  Briefcase,
  ChevronLeft,
  ChevronRight,
  Mail,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { startupApi } from '../api/services';
import { MatchScoreBadge } from '../components/MatchScoreBadge';
import { VerificationBadge } from '../components/VerificationBadge';
import { EmptyState } from '../components/EmptyState';
import { CsvImportModal } from '../components/CsvImportModal';
import type { StartupFilterMetadata, StartupSummary } from '../types';

export const DiscoveryPage: React.FC = () => {
  const [startups, setStartups] = useState<StartupSummary[]>([]);
  const [filters, setFilters] = useState<StartupFilterMetadata>({
    industries: [],
    locations: [],
    stages: [],
    companySizes: [],
  });
  const [query, setQuery] = useState('');
  const [industry, setIndustry] = useState('');
  const [location, setLocation] = useState('');
  const [stage, setStage] = useState('');
  const [companySize, setCompanySize] = useState('');
  const [hasCareersPage, setHasCareersPage] = useState(false);
  const [sortBy, setSortBy] = useState<'relevance' | 'name'>('relevance');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalItems, setTotalItems] = useState(0);
  const [loading, setLoading] = useState(true);
  const [importOpen, setImportOpen] = useState(false);

  const loadFilters = async () => {
    try {
      const meta = await startupApi.getFilters();
      setFilters(meta);
    } catch {
      // Non-blocking
    }
  };

  const fetchStartups = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await startupApi.listStartups({
        query: query || undefined,
        industry: industry || undefined,
        location: location || undefined,
        stage: stage || undefined,
        companySize: companySize || undefined,
        hasCareersPage: hasCareersPage || undefined,
        sortBy,
        page: targetPage,
        size: 9,
      });
      setStartups(res.items);
      setTotalPages(res.totalPages);
      setTotalItems(res.totalItems);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to load startups.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadFilters();
  }, []);

  useEffect(() => {
    fetchStartups(page);
  }, [industry, location, stage, companySize, hasCareersPage, sortBy, page]);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setPage(0);
    fetchStartups(0);
  };

  const resetFilters = () => {
    setQuery('');
    setIndustry('');
    setLocation('');
    setStage('');
    setCompanySize('');
    setHasCareersPage(false);
    setSortBy('relevance');
    setPage(0);
  };

  const getInitials = (name: string) =>
    name
      .split(/\s+/)
      .slice(0, 2)
      .map((w) => w[0])
      .join('')
      .toUpperCase();

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-navy-900">Discover Indian Startups</h1>
          <p className="mt-1 text-sm text-slate-500">
            {totalItems} verified startups with transparent source provenance and explainable matching.
          </p>
        </div>
        <button
          onClick={() => setImportOpen(true)}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 shadow-xs hover:bg-slate-50"
        >
          <Upload className="h-4 w-4 text-brand-600" />
          Import CSV
        </button>
      </div>

      {/* Filter Bar */}
      <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-card space-y-3">
        <form onSubmit={handleSearchSubmit} className="flex flex-wrap gap-2.5">
          <div className="relative flex-1 min-w-[220px]">
            <Search className="absolute left-3.5 top-2.5 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search startups, tech areas, cities, or descriptions..."
              className="w-full rounded-xl border border-slate-200 py-2 pl-10 pr-3 text-sm outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20"
            />
          </div>
          <button
            type="submit"
            className="rounded-xl bg-navy-900 px-4 py-2 text-sm font-semibold text-white hover:bg-navy-800"
          >
            Search
          </button>
          <button
            type="button"
            onClick={resetFilters}
            className="rounded-xl border border-slate-200 px-3.5 py-2 text-sm font-medium text-slate-600 hover:bg-slate-50"
          >
            Reset
          </button>
        </form>

        <div className="flex flex-wrap items-center gap-2.5 pt-1 text-xs">
          <span className="inline-flex items-center gap-1 font-medium text-slate-500">
            <Filter className="h-3.5 w-3.5" /> Filters:
          </span>

          <select
            aria-label="Filter by industry"
            value={industry}
            onChange={(e) => {
              setIndustry(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs text-slate-700"
          >
            <option value="">All Industries</option>
            {filters.industries.map((ind) => (
              <option key={ind} value={ind}>
                {ind}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by location"
            value={location}
            onChange={(e) => {
              setLocation(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs text-slate-700"
          >
            <option value="">All Locations</option>
            {filters.locations.map((loc) => (
              <option key={loc} value={loc}>
                {loc}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by stage"
            value={stage}
            onChange={(e) => {
              setStage(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs text-slate-700"
          >
            <option value="">All Stages</option>
            {filters.stages.map((st) => (
              <option key={st} value={st}>
                {st}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by company size"
            value={companySize}
            onChange={(e) => {
              setCompanySize(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs text-slate-700"
          >
            <option value="">All Team Sizes</option>
            {filters.companySizes.map((sz) => (
              <option key={sz} value={sz}>
                {sz}
              </option>
            ))}
          </select>

          <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs text-slate-700">
            <input
              type="checkbox"
              checked={hasCareersPage}
              onChange={(e) => {
                setHasCareersPage(e.target.checked);
                setPage(0);
              }}
              className="rounded border-slate-300 text-brand-600"
            />
            Has Careers Page
          </label>

          <div className="ml-auto flex items-center gap-1.5">
            <span className="text-slate-500">Sort:</span>
            <select
              aria-label="Sort startups"
              value={sortBy}
              onChange={(e) => {
                setSortBy(e.target.value as 'relevance' | 'name');
                setPage(0);
              }}
              className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-700"
            >
              <option value="relevance">Relevance Score</option>
              <option value="name">Name (A-Z)</option>
            </select>
          </div>
        </div>
      </div>

      {/* Results Grid */}
      {loading ? (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3, 4, 5, 6].map((i) => (
            <div key={i} className="h-64 animate-pulse rounded-2xl bg-slate-200/70" />
          ))}
        </div>
      ) : startups.length === 0 ? (
        <EmptyState
          icon={Compass}
          title="No startups match your current filters"
          description="Try clearing some location or stage filters, or import new Indian startups via CSV."
          action={
            <button
              onClick={resetFilters}
              className="rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white"
            >
              Clear All Filters
            </button>
          }
        />
      ) : (
        <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
          {startups.map((s) => (
            <div
              key={s.id}
              className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-card transition hover:border-slate-300"
            >
              <div>
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-3">
                    <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-navy-900 text-xs font-bold text-white">
                      {getInitials(s.name)}
                    </div>
                    <div>
                      <Link
                        to={`/startups/${s.id}`}
                        className="text-base font-semibold text-navy-900 hover:text-brand-600"
                      >
                        {s.name}
                      </Link>
                      <p className="text-xs font-medium text-brand-700">{s.industry}</p>
                    </div>
                  </div>
                  {s.match && <MatchScoreBadge score={s.match.overallScore} />}
                </div>

                <div className="mt-3 flex flex-wrap gap-2 text-[11px] text-slate-600">
                  <span className="inline-flex items-center gap-1 rounded-md bg-slate-100 px-2 py-0.5">
                    <MapPin className="h-3 w-3" /> {s.location}
                  </span>
                  <span className="inline-flex items-center gap-1 rounded-md bg-slate-100 px-2 py-0.5">
                    <Briefcase className="h-3 w-3" /> {s.stage}
                  </span>
                  {s.careersPage && (
                    <a
                      href={s.careersPage}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-1 rounded-md bg-emerald-50 px-2 py-0.5 font-medium text-emerald-700 hover:underline"
                    >
                      Careers <ExternalLink className="h-2.5 w-2.5" />
                    </a>
                  )}
                </div>

                <p className="mt-3 line-clamp-3 text-xs leading-relaxed text-slate-600">{s.description}</p>

                {s.match && (
                  <div className="mt-3 rounded-xl border border-slate-100 bg-slate-50 p-2.5 text-[11px] leading-relaxed text-slate-700">
                    <span className="font-semibold text-slate-900">Why it matches: </span>
                    {s.match.explanation}
                  </div>
                )}

                <div className="mt-3 space-y-1.5 border-t border-slate-100 pt-3">
                  <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">
                    Founders
                  </p>
                  {s.founders.slice(0, 2).map((f) => (
                    <div key={f.id} className="flex items-center justify-between gap-2 text-xs">
                      <Link to={`/founders/${f.id}`} className="truncate font-medium text-slate-800 hover:text-brand-600">
                        {f.name}
                      </Link>
                      <VerificationBadge status={f.primaryEmailStatus} compact />
                    </div>
                  ))}
                </div>
              </div>

              <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3">
                <a
                  href={s.website}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1 text-xs font-medium text-slate-500 hover:text-slate-800"
                >
                  Website <ExternalLink className="h-3 w-3" />
                </a>
                <div className="flex items-center gap-2">
                  <Link
                    to={`/startups/${s.id}`}
                    className="rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    Profile
                  </Link>
                  {s.founders[0] && (
                    <Link
                      to={`/compose?startupId=${s.id}&founderId=${s.founders[0].id}`}
                      className="inline-flex items-center gap-1 rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700"
                    >
                      <Mail className="h-3 w-3" />
                      Draft
                    </Link>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white px-4 py-3 text-xs text-slate-600">
          <span>
            Page {page + 1} of {totalPages} ({totalItems} startups)
          </span>
          <div className="flex gap-2">
            <button
              disabled={page === 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-1.5 font-medium disabled:opacity-40"
            >
              <ChevronLeft className="h-3.5 w-3.5" /> Prev
            </button>
            <button
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-1.5 font-medium disabled:opacity-40"
            >
              Next <ChevronRight className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      )}

      <CsvImportModal
        isOpen={importOpen}
        onClose={() => setImportOpen(false)}
        onSuccess={() => {
          loadFilters();
          fetchStartups(0);
        }}
      />
    </div>
  );
};
