import React from 'react';
import type { VerificationStatus } from '../types';

interface Props {
  status: VerificationStatus | string;
  compact?: boolean;
}

const STYLES: Record<string, { label: string; classes: string; hint: string }> = {
  PUBLICLY_PUBLISHED: {
    label: 'Publicly Published',
    classes: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    hint: 'Published on an official company or public source URL',
  },
  MX_VALID: {
    label: 'MX Valid (Unverified Mailbox)',
    classes: 'bg-sky-50 text-sky-700 border-sky-200',
    hint: 'Domain has valid DNS MX records, which does NOT prove a specific mailbox exists',
  },
  DOMAIN_VALID: {
    label: 'Domain Valid Only',
    classes: 'bg-amber-50 text-amber-700 border-amber-200',
    hint: 'Domain resolves DNS A records, but no MX or direct inbox verification',
  },
  INFERRED_UNVERIFIED: {
    label: 'Inferred (Unverified)',
    classes: 'bg-orange-50 text-orange-700 border-orange-200',
    hint: 'Pattern or manual guess without verified public source',
  },
  UNKNOWN: {
    label: 'Not Publicly Available',
    classes: 'bg-slate-100 text-slate-600 border-slate-200',
    hint: 'No public founder email verified',
  },
};

export const VerificationBadge: React.FC<Props> = ({ status, compact }) => {
  const cfg = STYLES[status] || STYLES.UNKNOWN;
  return (
    <span
      title={cfg.hint}
      className={`inline-flex items-center gap-1.5 rounded-full border font-medium ${
        compact ? 'px-2 py-0.5 text-[11px]' : 'px-2.5 py-1 text-xs'
      } ${cfg.classes}`}
    >
      <span className="h-1.5 w-1.5 rounded-full bg-current opacity-80" />
      {cfg.label}
    </span>
  );
};
