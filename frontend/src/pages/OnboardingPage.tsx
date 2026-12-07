import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Upload,
  FileText,
  CheckCircle2,
  Plus,
  Trash2,
  ArrowRight,
  ArrowLeft,
  AlertCircle,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { profileApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import type {
  EducationDto,
  ExperienceDto,
  ProjectDto,
  ResumeExtractionResponse,
  SkillDto,
} from '../types';

const INDUSTRY_OPTIONS = [
  'AI & Machine Learning',
  'Developer Tools & Observability',
  'Fintech',
  'B2B SaaS',
  'SpaceTech & DeepTech',
  'ClimateTech & EV Mobility',
  'HealthTech',
  'EdTech & AI',
  'Cybersecurity & Compliance SaaS',
  'Logistics & Supply Chain',
];

const LOCATION_OPTIONS = ['Bengaluru', 'Mumbai', 'Hyderabad', 'Chennai', 'Pune', 'Delhi NCR', 'Remote'];

export const OnboardingPage: React.FC = () => {
  const navigate = useNavigate();
  const { markOnboardingCompleted } = useAuth();

  const [step, setStep] = useState<1 | 2 | 3>(1);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [saving, setSaving] = useState(false);

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [headline, setHeadline] = useState('');
  const [location, setLocation] = useState('');
  const [careerGoals, setCareerGoals] = useState('');
  const [skills, setSkills] = useState<SkillDto[]>([]);
  const [skillInput, setSkillInput] = useState('');
  const [educations, setEducations] = useState<EducationDto[]>([]);
  const [experiences, setExperiences] = useState<ExperienceDto[]>([]);
  const [projects, setProjects] = useState<ProjectDto[]>([]);
  const [preferredIndustries, setPreferredIndustries] = useState<string[]>([]);
  const [preferredLocations, setPreferredLocations] = useState<string[]>([]);
  const [targetCompanies, setTargetCompanies] = useState<string[]>([]);
  const [targetCompanyInput, setTargetCompanyInput] = useState('');
  const [extraction, setExtraction] = useState<ResumeExtractionResponse | null>(null);

  useEffect(() => {
    const load = async () => {
      try {
        const profile = await profileApi.getProfile();
        setFullName(profile.fullName || '');
        setEmail(profile.email || '');
        setHeadline(profile.headline || '');
        setLocation(profile.location || '');
        setCareerGoals(profile.careerGoals || '');
        setSkills(profile.skills || []);
        setEducations(profile.educations || []);
        setExperiences(profile.experiences || []);
        setProjects(profile.projects || []);
        setPreferredIndustries(profile.preferredIndustries || []);
        setPreferredLocations(profile.preferredLocations || []);
        setTargetCompanies(profile.targetCompanies || []);
      } catch (err) {
        toast.error(err instanceof Error ? err.message : 'Failed to load profile.');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  const handleResumeUpload = async (file: File) => {
    setUploading(true);
    try {
      const res = await profileApi.uploadResume(file);
      setExtraction(res);
      if (res.fullName && !fullName) setFullName(res.fullName);
      if (res.email && !email) setEmail(res.email);
      if (res.location && !location) setLocation(res.location);

      if (res.skills.length > 0) {
        setSkills((prev) => {
          const existingLower = new Set(prev.map((s) => s.name.toLowerCase()));
          const merged = [...prev];
          res.skills.forEach((s) => {
            if (!existingLower.has(s.name.toLowerCase())) {
              merged.push(s);
            }
          });
          return merged;
        });
      }
      if (res.educations.length > 0 && educations.length === 0) {
        setEducations(res.educations);
      }
      if (res.experiences.length > 0 && experiences.length === 0) {
        setExperiences(res.experiences);
      }
      if (res.projects.length > 0 && projects.length === 0) {
        setProjects(res.projects);
      }
      if (res.detectedInterests.length > 0) {
        setPreferredIndustries((prev) => Array.from(new Set([...prev, ...res.detectedInterests])));
      }

      toast.success('Resume parsed! Review and edit the extracted fields below.');
      setStep(2);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not parse resume.');
    } finally {
      setUploading(false);
    }
  };

  const addSkill = () => {
    const clean = skillInput.trim();
    if (!clean) return;
    if (skills.some((s) => s.name.toLowerCase() === clean.toLowerCase())) {
      setSkillInput('');
      return;
    }
    setSkills([...skills, { name: clean, category: 'Technical', proficiency: 'Intermediate', source: 'MANUAL' }]);
    setSkillInput('');
  };

  const toggleItem = (list: string[], setList: (v: string[]) => void, item: string) => {
    setList(list.includes(item) ? list.filter((x) => x !== item) : [...list, item]);
  };

  const handleSave = async () => {
    if (!fullName.trim() || !email.trim()) {
      toast.error('Full name and email are required.');
      return;
    }
    setSaving(true);
    try {
      await profileApi.updateProfile({
        fullName,
        email,
        headline,
        location,
        careerGoals,
        onboardingCompleted: true,
        skills,
        educations,
        experiences,
        projects,
        preferredIndustries,
        preferredLocations,
        targetCompanies,
      });
      markOnboardingCompleted();
      toast.success('Profile saved! Calculating personalized startup matches...');
      navigate('/discover');
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to save onboarding profile.');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading your onboarding workspace...</div>;
  }

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      {/* Header & Progress Stepper */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-xl font-bold text-navy-900">Candidate Onboarding</h1>
            <p className="mt-1 text-sm text-slate-500">
              Upload your resume or enter details manually. Nothing is invented or saved until you review.
            </p>
          </div>
          <div className="flex items-center gap-2 text-xs font-semibold">
            {[
              { n: 1, label: '1. Resume Upload' },
              { n: 2, label: '2. Review & Edit Background' },
              { n: 3, label: '3. Career Preferences' },
            ].map((item) => (
              <button
                key={item.n}
                onClick={() => setStep(item.n as 1 | 2 | 3)}
                className={`rounded-full px-3 py-1.5 transition ${
                  step === item.n
                    ? 'bg-navy-900 text-white'
                    : step > item.n
                    ? 'bg-emerald-50 text-emerald-700'
                    : 'bg-slate-100 text-slate-500'
                }`}
              >
                {item.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Step 1: Resume Upload */}
      {step === 1 && (
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-5">
          <div className="flex items-start gap-3 rounded-xl border border-brand-100 bg-brand-50/70 p-4 text-xs text-slate-700">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-brand-600" />
            <div>
              <p className="font-semibold text-navy-900">Transparent Extraction Guarantee</p>
              <p className="mt-0.5">
                FounderReach parses PDF/DOCX text locally using Apache PDFBox & Apache POI. Missing fields
                are left blank for your manual review—we never hallucinate resume credentials.
              </p>
            </div>
          </div>

          <label className="flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed border-slate-300 bg-slate-50/70 px-6 py-12 text-center transition hover:border-brand-500 hover:bg-brand-50/20">
            <Upload className="h-10 w-10 text-brand-600" />
            <p className="mt-3 text-sm font-semibold text-slate-900">
              {uploading ? 'Extracting text from resume...' : 'Click to upload PDF or DOCX resume (max 5MB)'}
            </p>
            <p className="mt-1 text-xs text-slate-500">Supported formats: .pdf, .docx</p>
            <input
              type="file"
              accept=".pdf,.docx"
              disabled={uploading}
              className="hidden"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (file) handleResumeUpload(file);
              }}
            />
          </label>

          <div className="flex justify-between pt-2">
            <button
              type="button"
              onClick={() => navigate('/dashboard')}
              className="text-sm font-medium text-slate-500 hover:text-slate-800"
            >
              Skip for now
            </button>
            <button
              type="button"
              onClick={() => setStep(2)}
              className="inline-flex items-center gap-2 rounded-xl bg-navy-900 px-4 py-2.5 text-sm font-semibold text-white hover:bg-navy-800"
            >
              Enter Details Manually
              <ArrowRight className="h-4 w-4" />
            </button>
          </div>
        </div>
      )}

      {/* Step 2: Review Extracted / Manual Background */}
      {step === 2 && (
        <div className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-card">
          {extraction && (
            <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-xs text-emerald-900">
              <div className="flex items-center gap-2 font-semibold">
                <CheckCircle2 className="h-4 w-4 text-emerald-700" />
                Parsed {extraction.fileName} — Status: {extraction.status}
              </div>
              <p className="mt-1">{extraction.notice}</p>
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="text-xs font-semibold text-slate-600">Full Name *</label>
              <input
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-600">Email *</label>
              <input
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-600">Current Headline</label>
              <input
                value={headline}
                onChange={(e) => setHeadline(e.target.value)}
                placeholder="e.g. Final-year CS Student • Backend & AI"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-600">Current Location</label>
              <input
                value={location}
                onChange={(e) => setLocation(e.target.value)}
                placeholder="e.g. Bengaluru"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>

          {/* Skills */}
          <div>
            <label className="text-xs font-semibold text-slate-600">Skills</label>
            <div className="mt-1.5 flex gap-2">
              <input
                value={skillInput}
                onChange={(e) => setSkillInput(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && (e.preventDefault(), addSkill())}
                placeholder="Add skill (e.g. Java, Spring Boot, React, PyTorch)"
                className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
              <button
                type="button"
                onClick={addSkill}
                className="inline-flex items-center gap-1 rounded-xl bg-slate-900 px-3.5 py-2 text-xs font-semibold text-white"
              >
                <Plus className="h-3.5 w-3.5" /> Add
              </button>
            </div>
            <div className="mt-2.5 flex flex-wrap gap-2">
              {skills.map((s, idx) => (
                <span
                  key={`${s.name}-${idx}`}
                  className="inline-flex items-center gap-1.5 rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-xs font-medium text-slate-800"
                >
                  {s.name}
                  {s.source === 'RESUME' && (
                    <span className="rounded bg-brand-50 px-1 text-[10px] text-brand-700">Resume</span>
                  )}
                  <button
                    type="button"
                    onClick={() => setSkills(skills.filter((_, i) => i !== idx))}
                    className="text-slate-400 hover:text-rose-600"
                  >
                    ×
                  </button>
                </span>
              ))}
            </div>
          </div>

          {/* Education */}
          <div className="space-y-2 border-t border-slate-100 pt-4">
            <div className="flex items-center justify-between">
              <label className="text-xs font-semibold text-slate-600">Education</label>
              <button
                type="button"
                onClick={() =>
                  setEducations([...educations, { institution: '', degree: '', fieldOfStudy: '', graduationYear: '' }])
                }
                className="inline-flex items-center gap-1 text-xs font-semibold text-brand-600"
              >
                <Plus className="h-3.5 w-3.5" /> Add Education
              </button>
            </div>
            {educations.map((edu, idx) => (
              <div key={idx} className="grid gap-2 rounded-xl border border-slate-200 p-3 sm:grid-cols-4">
                <input
                  value={edu.institution}
                  onChange={(e) => {
                    const copy = [...educations];
                    copy[idx] = { ...edu, institution: e.target.value };
                    setEducations(copy);
                  }}
                  placeholder="Institution"
                  className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs sm:col-span-2"
                />
                <input
                  value={edu.degree || ''}
                  onChange={(e) => {
                    const copy = [...educations];
                    copy[idx] = { ...edu, degree: e.target.value };
                    setEducations(copy);
                  }}
                  placeholder="Degree (e.g. B.Tech)"
                  className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                />
                <div className="flex gap-1.5">
                  <input
                    value={edu.graduationYear || ''}
                    onChange={(e) => {
                      const copy = [...educations];
                      copy[idx] = { ...edu, graduationYear: e.target.value };
                      setEducations(copy);
                    }}
                    placeholder="Year"
                    className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                  />
                  <button
                    type="button"
                    onClick={() => setEducations(educations.filter((_, i) => i !== idx))}
                    className="rounded-lg p-1.5 text-slate-400 hover:text-rose-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>

          {/* Experiences */}
          <div className="space-y-2 border-t border-slate-100 pt-4">
            <div className="flex items-center justify-between">
              <label className="text-xs font-semibold text-slate-600">Internships & Work Experience</label>
              <button
                type="button"
                onClick={() =>
                  setExperiences([
                    ...experiences,
                    { organization: '', roleTitle: '', duration: '', description: '', isInternship: true },
                  ])
                }
                className="inline-flex items-center gap-1 text-xs font-semibold text-brand-600"
              >
                <Plus className="h-3.5 w-3.5" /> Add Experience
              </button>
            </div>
            {experiences.map((exp, idx) => (
              <div key={idx} className="space-y-2 rounded-xl border border-slate-200 p-3">
                <div className="grid gap-2 sm:grid-cols-3">
                  <input
                    value={exp.organization}
                    onChange={(e) => {
                      const copy = [...experiences];
                      copy[idx] = { ...exp, organization: e.target.value };
                      setExperiences(copy);
                    }}
                    placeholder="Organization"
                    className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                  />
                  <input
                    value={exp.roleTitle}
                    onChange={(e) => {
                      const copy = [...experiences];
                      copy[idx] = { ...exp, roleTitle: e.target.value };
                      setExperiences(copy);
                    }}
                    placeholder="Role Title"
                    className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                  />
                  <div className="flex gap-1.5">
                    <input
                      value={exp.duration || ''}
                      onChange={(e) => {
                        const copy = [...experiences];
                        copy[idx] = { ...exp, duration: e.target.value };
                        setExperiences(copy);
                      }}
                      placeholder="Duration"
                      className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                    />
                    <button
                      type="button"
                      onClick={() => setExperiences(experiences.filter((_, i) => i !== idx))}
                      className="rounded-lg p-1.5 text-slate-400 hover:text-rose-600"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
                <textarea
                  rows={2}
                  value={exp.description || ''}
                  onChange={(e) => {
                    const copy = [...experiences];
                    copy[idx] = { ...exp, description: e.target.value };
                    setExperiences(copy);
                  }}
                  placeholder="Key engineering or product work"
                  className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                />
              </div>
            ))}
          </div>

          {/* Projects */}
          <div className="space-y-2 border-t border-slate-100 pt-4">
            <div className="flex items-center justify-between">
              <label className="text-xs font-semibold text-slate-600">Projects</label>
              <button
                type="button"
                onClick={() =>
                  setProjects([...projects, { title: '', description: '', techStack: '', projectUrl: '' }])
                }
                className="inline-flex items-center gap-1 text-xs font-semibold text-brand-600"
              >
                <Plus className="h-3.5 w-3.5" /> Add Project
              </button>
            </div>
            {projects.map((proj, idx) => (
              <div key={idx} className="space-y-2 rounded-xl border border-slate-200 p-3">
                <div className="grid gap-2 sm:grid-cols-2">
                  <input
                    value={proj.title}
                    onChange={(e) => {
                      const copy = [...projects];
                      copy[idx] = { ...proj, title: e.target.value };
                      setProjects(copy);
                    }}
                    placeholder="Project Title"
                    className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                  />
                  <div className="flex gap-1.5">
                    <input
                      value={proj.techStack || ''}
                      onChange={(e) => {
                        const copy = [...projects];
                        copy[idx] = { ...proj, techStack: e.target.value };
                        setProjects(copy);
                      }}
                      placeholder="Tech Stack (e.g. Java, Spring Boot, React)"
                      className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                    />
                    <button
                      type="button"
                      onClick={() => setProjects(projects.filter((_, i) => i !== idx))}
                      className="rounded-lg p-1.5 text-slate-400 hover:text-rose-600"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
                <textarea
                  rows={2}
                  value={proj.description || ''}
                  onChange={(e) => {
                    const copy = [...projects];
                    copy[idx] = { ...proj, description: e.target.value };
                    setProjects(copy);
                  }}
                  placeholder="What did you build?"
                  className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                />
              </div>
            ))}
          </div>

          <div className="flex justify-between pt-2">
            <button
              type="button"
              onClick={() => setStep(1)}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700"
            >
              <ArrowLeft className="h-4 w-4" /> Back
            </button>
            <button
              type="button"
              onClick={() => setStep(3)}
              className="inline-flex items-center gap-2 rounded-xl bg-navy-900 px-4 py-2 text-sm font-semibold text-white"
            >
              Next: Career Preferences <ArrowRight className="h-4 w-4" />
            </button>
          </div>
        </div>
      )}

      {/* Step 3: Preferences & Save */}
      {step === 3 && (
        <div className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-card">
          <div>
            <label className="text-xs font-semibold text-slate-600">Preferred Industries</label>
            <div className="mt-2 flex flex-wrap gap-2">
              {INDUSTRY_OPTIONS.map((ind) => {
                const active = preferredIndustries.includes(ind);
                return (
                  <button
                    key={ind}
                    type="button"
                    onClick={() => toggleItem(preferredIndustries, setPreferredIndustries, ind)}
                    className={`rounded-full border px-3 py-1.5 text-xs font-medium transition ${
                      active
                        ? 'border-brand-600 bg-brand-50 text-brand-700'
                        : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    {ind}
                  </button>
                );
              })}
            </div>
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-600">Preferred Locations</label>
            <div className="mt-2 flex flex-wrap gap-2">
              {LOCATION_OPTIONS.map((loc) => {
                const active = preferredLocations.includes(loc);
                return (
                  <button
                    key={loc}
                    type="button"
                    onClick={() => toggleItem(preferredLocations, setPreferredLocations, loc)}
                    className={`rounded-full border px-3 py-1.5 text-xs font-medium transition ${
                      active
                        ? 'border-brand-600 bg-brand-50 text-brand-700'
                        : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    {loc}
                  </button>
                );
              })}
            </div>
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-600">Target Startups of Interest</label>
            <div className="mt-1.5 flex gap-2">
              <input
                value={targetCompanyInput}
                onChange={(e) => setTargetCompanyInput(e.target.value)}
                placeholder="e.g. SigNoz, Sarvam AI, Razorpay"
                className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
              <button
                type="button"
                onClick={() => {
                  const v = targetCompanyInput.trim();
                  if (v && !targetCompanies.includes(v)) {
                    setTargetCompanies([...targetCompanies, v]);
                  }
                  setTargetCompanyInput('');
                }}
                className="rounded-xl bg-slate-900 px-3.5 py-2 text-xs font-semibold text-white"
              >
                Add
              </button>
            </div>
            <div className="mt-2 flex flex-wrap gap-2">
              {targetCompanies.map((c) => (
                <span
                  key={c}
                  className="inline-flex items-center gap-1 rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-800"
                >
                  {c}
                  <button
                    type="button"
                    onClick={() => setTargetCompanies(targetCompanies.filter((x) => x !== c))}
                    className="text-slate-400 hover:text-rose-600"
                  >
                    ×
                  </button>
                </span>
              ))}
            </div>
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-600">Career Goals</label>
            <textarea
              rows={3}
              value={careerGoals}
              onChange={(e) => setCareerGoals(e.target.value)}
              placeholder="Describe the roles, domains, or engineering problems you want to work on..."
              className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm"
            />
          </div>

          <div className="flex justify-between pt-2">
            <button
              type="button"
              onClick={() => setStep(2)}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700"
            >
              <ArrowLeft className="h-4 w-4" /> Back
            </button>
            <button
              type="button"
              disabled={saving}
              onClick={handleSave}
              className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-5 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-brand-700 disabled:opacity-50"
            >
              <FileText className="h-4 w-4" />
              {saving ? 'Saving Profile...' : 'Save Profile & Discover Startups'}
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
