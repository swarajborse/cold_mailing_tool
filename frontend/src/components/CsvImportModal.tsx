import React, { useState } from 'react';
import { Upload, X, FileSpreadsheet, CheckCircle2 } from 'lucide-react';
import toast from 'react-hot-toast';
import { startupApi } from '../api/services';
import type { CsvImportResult } from '../types';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
}

export const CsvImportModal: React.FC<Props> = ({ isOpen, onClose, onSuccess }) => {
  const [file, setFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);
  const [result, setResult] = useState<CsvImportResult | null>(null);

  if (!isOpen) return null;

  const handleUpload = async () => {
    if (!file) {
      toast.error('Please select a CSV file first.');
      return;
    }
    setUploading(true);
    try {
      const res = await startupApi.importCsv(file);
      setResult(res);
      toast.success(`Imported ${res.startupsCreated} new and ${res.startupsUpdated} updated startups.`);
      onSuccess();
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'CSV import failed.');
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4 backdrop-blur-xs">
      <div className="w-full max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-xl">
        <div className="flex items-center justify-between border-b border-slate-100 pb-4">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-brand-50 text-brand-600">
              <FileSpreadsheet className="h-5 w-5" />
            </div>
            <div>
              <h2 className="text-base font-semibold text-slate-900">Import Indian Startups CSV</h2>
              <p className="text-xs text-slate-500">Expand your database with verified public records</p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-4 space-y-4">
          <div className="rounded-lg bg-slate-50 p-3 text-xs text-slate-600">
            <p className="font-medium text-slate-800">Supported CSV columns:</p>
            <p className="mt-1 font-mono text-[11px] text-slate-500">
              name, description, website, industry, location, stage, company_size, careers_page,
              linkedin_url, funding_info, public_contact_email, founders, source_urls,
              last_verified_date
            </p>
          </div>

          <label className="flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed border-slate-300 bg-slate-50/50 px-4 py-6 transition hover:border-brand-500 hover:bg-brand-50/20">
            <Upload className="h-7 w-7 text-slate-400" />
            <span className="mt-2 text-sm font-medium text-slate-700">
              {file ? file.name : 'Choose a .csv file to upload'}
            </span>
            <span className="mt-0.5 text-xs text-slate-500">UTF-8 comma-separated values</span>
            <input
              type="file"
              accept=".csv,text/csv"
              className="hidden"
              onChange={(e) => {
                setFile(e.target.files?.[0] || null);
                setResult(null);
              }}
            />
          </label>

          {result && (
            <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-xs text-emerald-800">
              <div className="flex items-center gap-1.5 font-semibold">
                <CheckCircle2 className="h-4 w-4" />
                Import Summary
              </div>
              <p className="mt-1">
                Processed {result.totalRowsProcessed} rows: {result.startupsCreated} startups added,{' '}
                {result.startupsUpdated} updated, {result.foundersCreated} new founders linked.
              </p>
              {result.warnings.length > 0 && (
                <ul className="mt-2 list-disc space-y-0.5 pl-4 text-amber-800">
                  {result.warnings.map((w, i) => (
                    <li key={i}>{w}</li>
                  ))}
                </ul>
              )}
            </div>
          )}
        </div>

        <div className="mt-6 flex justify-end gap-2.5">
          <button
            onClick={onClose}
            className="rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Close
          </button>
          <button
            onClick={handleUpload}
            disabled={uploading || !file}
            className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-brand-700 disabled:opacity-50"
          >
            {uploading ? 'Importing...' : 'Import Startups'}
          </button>
        </div>
      </div>
    </div>
  );
};
