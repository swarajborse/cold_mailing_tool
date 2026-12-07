import React, { useEffect, useState } from 'react';
import { Upload, Plus, Trash2, Save, CheckCircle2, AlertTriangle } from 'lucide-react';
import toast from 'react-hot-toast';
import { profileApi } from '../api/services';
import type { EducationDto, ExperienceDto, ProjectDto, SkillDto, UserProfile } from '../types';

export const ProfileEditorPage: React.FC = () => {
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [headline, setHeadline] = useState('');
  const [location, setLocation] = useState('');
  const [careerGoals, setCareerGoals] = useState('');
  const [skills, setSkills] = useState<SkillDto[]>([]);
  const [educations, setEducations] = useState<EducationDto[]>([]);
  const [experiences, setExperiences] = useState<ExperienceDto[]>([]);
  const [projects, setProjects] = useState<ProjectDto[]>([]);
  const [preferredIndustries, setPreferredIndustries] = useState<string[]>([]);
  const [preferredLocations, setPreferredLocations] = useState<string[]>([]);
  const [targetCompanies, setTargetCompanies] = useState<string[]>([]);

  const [newSkill, setNewSkill] = useState('');
  const [newIndustry, setNewIndustry] = useState('');
  const [newLocation, setNewLocation] = useState('');
  const [newCompany, setNewCompany] = useState('');

  const hydrate = (p: UserProfile) => {
    setProfile(p);
    setFullName(p.fullName);
    setEmail(p.email);
    setHeadline(p.headline || '');
    setLocation(p.location || '');
    setCareerGoals(p.careerGoals || '');
    setSkills(p.skills || []);
    setEducations(p.educations || []);
    setExperiences(p.experiences || []);
    setProjects(p.projects || []);
    setPreferredIndustries(p.preferredIndustries || []);
    setPreferredLocations(p.preferredLocations || []);
    setTargetCompanies(p.targetCompanies || []);
  };

  useEffect(() => {
    profileApi
      .getProfile()
      .then(hydrate)
      .catch((err) => toast.error(err.message))
      .finally(() => setLoading(false));
  }, []);

  const handleUpload = async (file: File) => {
    setUploading(true);
    try {
      const ext = await profileApi.uploadResume(file);
      if (ext.fullName && !fullName) setFullName(ext.fullName);
      if (ext.location && !location) setLocation(ext.location);
      if (ext.skills.length > 0) {
        setSkills((prev) => {
          const seen = new Set(prev.map((s) => s.name.toLowerCase()));
          const merged = [...prev];
          ext.skills.forEach((s) => {
            if (!seen.has(s.name.toLowerCase())) merged.push(s);
          });
          return merged;
        });
      }
      if (ext.educations.length > 0 && educations.length === 0) setEducations(ext.educations);
      if (ext.experiences.length > 0 && experiences.length === 0) setExperiences(ext.experiences);
      if (ext.projects.length > 0 && projects.length === 0) setProjects(ext.projects);
      if (ext.detectedInterests.length > 0) {
        setPreferredIndustries((prev) => Array.from(new Set([...prev, ...ext.detectedInterests])));
      }
      toast.success('Resume parsed! Review changes and click Save Profile.');
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Resume upload failed.');
    } finally {
      setUploading(false);
    }
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!fullName.trim() || !email.trim()) {
      toast.error('Name and email are required.');
      return;
    }
    setSaving(true);
    try {
      const updated = await profileApi.updateProfile({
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
      hydrate(updated);
      toast.success('Profile updated & match readiness refreshed!');
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Save failed.');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading your profile editor...</div>;
  }

  const score = profile?.completenessScore ?? 0;

  return (
    <form onSubmit={handleSave} className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-navy-900">My Profile & Resume</h1>
          <p className="mt-1 text-sm text-slate-500">
            Keep your verified skills, projects, and goals up to date to power accurate startup matches.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 shadow-xs hover:bg-slate-50">
            <Upload className="h-4 w-4 text-brand-600" />
            {uploading ? 'Parsing...' : 'Upload PDF / DOCX'}
            <input
              type="file"
              accept=".pdf,.docx"
              className="hidden"
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (f) handleUpload(f);
              }}
            />
          </label>
          <button
            type="submit"
            disabled={saving}
            className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-5 py-2 text-sm font-semibold text-white shadow-sm hover:bg-brand-700 disabled:opacity-50"
          >
            <Save className="h-4 w-4" />
            {saving ? 'Saving...' : 'Save Profile'}
          </button>
        </div>
      </div>

      {/* Completeness Bar */}
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-card">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            {score >= 80 ? (
              <CheckCircle2 className="h-5 w-5 text-emerald-600" />
            ) : (
              <AlertTriangle className="h-5 w-5 text-amber-500" />
            )}
            <span className="text-sm font-semibold text-slate-900">
              Profile Completeness: {score}%
            </span>
          </div>
          {profile?.resumeFileName && (
            <span className="text-xs text-slate-500">
              Last uploaded resume: <strong className="text-slate-700">{profile.resumeFileName}</strong> (
              {profile.resumeParseStatus})
            </span>
          )}
        </div>
        <div className="mt-3 h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
          <div
            className="h-full rounded-full bg-brand-600 transition-all duration-300"
            style={{ width: `${score}%` }}
          />
        </div>
        {profile && profile.missingSections.length > 0 && (
          <p className="mt-2.5 text-xs text-slate-500">
            Recommended additions: {profile.missingSections.join(' • ')}
          </p>
        )}
      </div>

      {/* Basic Info */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-4">
        <h2 className="text-base font-semibold text-slate-900">Basic Details & Goals</h2>
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="text-xs font-semibold text-slate-600">Full Name *</label>
            <input
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="text-xs font-semibold text-slate-600">Email *</label>
            <input
              required
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="text-xs font-semibold text-slate-600">Headline</label>
            <input
              value={headline}
              onChange={(e) => setHeadline(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="text-xs font-semibold text-slate-600">Location</label>
            <input
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
        </div>
        <div>
          <label className="text-xs font-semibold text-slate-600">Career Goals</label>
          <textarea
            rows={3}
            value={careerGoals}
            onChange={(e) => setCareerGoals(e.target.value)}
            className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
          />
        </div>
      </div>

      {/* Skills & Preferences */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-3">
          <h2 className="text-base font-semibold text-slate-900">Skills</h2>
          <div className="flex gap-2">
            <input
              value={newSkill}
              onChange={(e) => setNewSkill(e.target.value)}
              placeholder="Add skill"
              className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
            />
            <button
              type="button"
              onClick={() => {
                const v = newSkill.trim();
                if (v && !skills.some((s) => s.name.toLowerCase() === v.toLowerCase())) {
                  setSkills([...skills, { name: v, category: 'Technical', source: 'MANUAL' }]);
                }
                setNewSkill('');
              }}
              className="rounded-xl bg-navy-900 px-3.5 py-2 text-xs font-semibold text-white"
            >
              Add
            </button>
          </div>
          <div className="flex flex-wrap gap-2">
            {skills.map((s, i) => (
              <span
                key={`${s.name}-${i}`}
                className="inline-flex items-center gap-1.5 rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-xs font-medium"
              >
                {s.name}
                <button
                  type="button"
                  onClick={() => setSkills(skills.filter((_, idx) => idx !== i))}
                  className="text-slate-400 hover:text-rose-600"
                >
                  ×
                </button>
              </span>
            ))}
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Target Preferences</h2>
          <div>
            <div className="flex gap-2">
              <input
                value={newIndustry}
                onChange={(e) => setNewIndustry(e.target.value)}
                placeholder="Preferred industry (e.g. Fintech)"
                className="flex-1 rounded-xl border border-slate-200 px-3 py-1.5 text-sm"
              />
              <button
                type="button"
                onClick={() => {
                  const v = newIndustry.trim();
                  if (v && !preferredIndustries.includes(v)) setPreferredIndustries([...preferredIndustries, v]);
                  setNewIndustry('');
                }}
                className="rounded-xl border border-slate-200 px-3 py-1.5 text-xs font-semibold"
              >
                Add
              </button>
            </div>
            <div className="mt-2 flex flex-wrap gap-1.5">
              {preferredIndustries.map((ind) => (
                <span key={ind} className="inline-flex items-center gap-1 rounded-full bg-brand-50 px-2.5 py-1 text-xs text-brand-700">
                  {ind}
                  <button type="button" onClick={() => setPreferredIndustries(preferredIndustries.filter((x) => x !== ind))}>
                    ×
                  </button>
                </span>
              ))}
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <div className="flex gap-1.5">
                <input
                  value={newLocation}
                  onChange={(e) => setNewLocation(e.target.value)}
                  placeholder="Preferred city"
                  className="w-full rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
                />
                <button
                  type="button"
                  onClick={() => {
                    const v = newLocation.trim();
                    if (v && !preferredLocations.includes(v)) setPreferredLocations([...preferredLocations, v]);
                    setNewLocation('');
                  }}
                  className="rounded-xl border border-slate-200 px-2.5 text-xs font-semibold"
                >
                  +
                </button>
              </div>
              <div className="mt-1.5 flex flex-wrap gap-1.5">
                {preferredLocations.map((loc) => (
                  <span key={loc} className="inline-flex items-center gap-1 rounded-full bg-slate-100 px-2.5 py-0.5 text-xs">
                    {loc}
                    <button type="button" onClick={() => setPreferredLocations(preferredLocations.filter((x) => x !== loc))}>
                      ×
                    </button>
                  </span>
                ))}
              </div>
            </div>

            <div>
              <div className="flex gap-1.5">
                <input
                  value={newCompany}
                  onChange={(e) => setNewCompany(e.target.value)}
                  placeholder="Target startup"
                  className="w-full rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
                />
                <button
                  type="button"
                  onClick={() => {
                    const v = newCompany.trim();
                    if (v && !targetCompanies.includes(v)) setTargetCompanies([...targetCompanies, v]);
                    setNewCompany('');
                  }}
                  className="rounded-xl border border-slate-200 px-2.5 text-xs font-semibold"
                >
                  +
                </button>
              </div>
              <div className="mt-1.5 flex flex-wrap gap-1.5">
                {targetCompanies.map((c) => (
                  <span key={c} className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs text-emerald-700">
                    {c}
                    <button type="button" onClick={() => setTargetCompanies(targetCompanies.filter((x) => x !== c))}>
                      ×
                    </button>
                  </span>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Education, Experiences, Projects */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-card space-y-6">
        {/* Education */}
        <div className="space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">Education</h2>
            <button
              type="button"
              onClick={() => setEducations([...educations, { institution: '', degree: '', fieldOfStudy: '', graduationYear: '' }])}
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
                placeholder="Degree"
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
                  className="p-1.5 text-slate-400 hover:text-rose-600"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>

        {/* Experience */}
        <div className="space-y-3 border-t border-slate-100 pt-5">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">Internships & Experience</h2>
            <button
              type="button"
              onClick={() =>
                setExperiences([...experiences, { organization: '', roleTitle: '', duration: '', description: '', isInternship: true }])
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
                    className="p-1.5 text-slate-400 hover:text-rose-600"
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
                placeholder="Responsibilities & concrete outcomes"
                className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
              />
            </div>
          ))}
        </div>

        {/* Projects */}
        <div className="space-y-3 border-t border-slate-100 pt-5">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">Projects</h2>
            <button
              type="button"
              onClick={() => setProjects([...projects, { title: '', description: '', techStack: '', projectUrl: '' }])}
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
                    placeholder="Tech Stack"
                    className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
                  />
                  <button
                    type="button"
                    onClick={() => setProjects(projects.filter((_, i) => i !== idx))}
                    className="p-1.5 text-slate-400 hover:text-rose-600"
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
                placeholder="Project description"
                className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs"
              />
            </div>
          ))}
        </div>
      </div>
    </form>
  );
};
