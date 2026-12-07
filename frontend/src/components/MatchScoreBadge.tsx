import React from 'react';
import { Sparkles } from 'lucide-react';

interface Props {
  score: number;
  size?: 'sm' | 'md';
}

export const MatchScoreBadge: React.FC<Props> = ({ score, size = 'sm' }) => {
  const palette =
    score >= 75
      ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
      : score >= 55
      ? 'bg-brand-50 text-brand-700 border-brand-100'
      : 'bg-slate-100 text-slate-700 border-slate-200';

  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full border font-semibold tabular-nums ${
        size === 'md' ? 'px-3 py-1 text-sm' : 'px-2.5 py-0.5 text-xs'
      } ${palette}`}
    >
      <Sparkles className="h-3 w-3" />
      {score}% Match
    </span>
  );
};
