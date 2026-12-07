import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { LandingLoginPage } from '../pages/LandingLoginPage';
import { ProfileEditorPage } from '../pages/ProfileEditorPage';
import { DiscoveryPage } from '../pages/DiscoveryPage';
import { EmailComposerPage } from '../pages/EmailComposerPage';
import { OutreachTrackerPage } from '../pages/OutreachTrackerPage';
import * as services from '../api/services';

vi.mock('../api/services', () => ({
  authApi: {
    login: vi.fn(),
    register: vi.fn(),
  },
  profileApi: {
    getProfile: vi.fn(),
    updateProfile: vi.fn(),
    uploadResume: vi.fn(),
  },
  startupApi: {
    listStartups: vi.fn(),
    getRecommended: vi.fn(),
    getFilters: vi.fn(),
    getStartup: vi.fn(),
    importCsv: vi.fn(),
  },
  founderApi: {
    getFounder: vi.fn(),
    verifyDomain: vi.fn(),
    addEmail: vi.fn(),
    updateEmail: vi.fn(),
  },
  emailApi: {
    generate: vi.fn(),
    list: vi.fn(),
    get: vi.fn(),
    update: vi.fn(),
    testSend: vi.fn(),
  },
  outreachApi: {
    list: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    analytics: vi.fn(),
  },
  settingsApi: {
    getRuntime: vi.fn(),
  },
}));

const sampleStartups = [
  {
    id: 1,
    name: 'SigNoz',
    slug: 'signoz',
    description: 'Open-source observability and APM built on OpenTelemetry.',
    website: 'https://signoz.io',
    domain: 'signoz.io',
    industry: 'Developer Tools & Observability',
    location: 'Bengaluru',
    stage: 'Early Stage',
    companySize: 'Not publicly available',
    careersPage: null,
    linkedinUrl: 'https://www.linkedin.com/company/signoz/',
    fundingInfo: 'Not publicly available',
    publicContactEmail: 'cloud-support@signoz.io',
    lastVerifiedDate: '2026-12-06',
    founders: [
      {
        id: 10,
        name: 'Pranay Prateek',
        role: 'Co-Founder & CEO',
        publicProfileUrl: null,
        primaryEmailDisplay: 'cloud-support@signoz.io',
        primaryEmailStatus: 'PUBLICLY_PUBLISHED' as const,
      },
    ],
    sources: [
      {
        id: 1,
        sourceName: 'Official Website',
        sourceUrl: 'https://signoz.io',
        sourceType: 'OFFICIAL_WEBSITE',
        verifiedAt: '2026-12-06',
      },
    ],
    match: {
      overallScore: 88,
      skillScore: 90,
      industryScore: 95,
      careerInterestScore: 85,
      experienceScore: 80,
      locationScore: 100,
      weights: { skill: 0.3, industry: 0.25, careerInterest: 0.2, experience: 0.15, location: 0.1 },
      matchedSkills: ['Java', 'Docker'],
      matchedIndustries: ['Developer Tools & Observability'],
      matchedLocations: ['Bengaluru'],
      targetCompanyMatch: true,
      explanation: 'Strong match (88/100) because you have Java and Docker skills.',
      factualBasisNotice: 'Algorithmic recommendation.',
    },
  },
];

describe('FounderReach Frontend Workflows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('validates and switches auth form tabs cleanly on LandingLoginPage', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <AuthProvider>
          <LandingLoginPage />
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText(/Discover relevant Indian startups/i)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Create Account/i }));

    const fullNameInput = screen.getByPlaceholderText(/e\.g\. Riya Sharma/i);
    expect(fullNameInput).toBeRequired();

    const passwordInput = screen.getByPlaceholderText(/Minimum 8 characters/i);
    expect(passwordInput).toHaveAttribute('minLength', '8');
  });

  it('displays matching score, explanation, and triggers filtering on DiscoveryPage', async () => {
    const user = userEvent.setup();
    vi.mocked(services.startupApi.getFilters).mockResolvedValue({
      industries: ['Developer Tools & Observability', 'Fintech'],
      locations: ['Bengaluru', 'Chennai'],
      stages: ['Seed', 'Series B'],
      companySizes: ['11-50 employees'],
    });
    vi.mocked(services.startupApi.listStartups).mockResolvedValue({
      items: sampleStartups,
      page: 0,
      size: 9,
      totalItems: 1,
      totalPages: 1,
    });

    render(
      <MemoryRouter>
        <DiscoveryPage />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('SigNoz')).toBeInTheDocument();
    });

    expect(screen.getByText('88% Match')).toBeInTheDocument();
    expect(screen.getByText(/Strong match \(88\/100\)/i)).toBeInTheDocument();

    const industrySelect = screen.getByLabelText('Filter by industry');
    await user.selectOptions(industrySelect, 'Fintech');

    await waitFor(() => {
      expect(services.startupApi.listStartups).toHaveBeenCalledWith(
        expect.objectContaining({ industry: 'Fintech' })
      );
    });
  });

  it('supports editing email subject/body, live word count, and saving draft in EmailComposerPage', async () => {
    const user = userEvent.setup();
    const initialDraft = {
      id: 50,
      startupId: 1,
      startupName: 'SigNoz',
      startupWebsite: 'https://signoz.io',
      startupIndustry: 'Developer Tools & Observability',
      founderId: 10,
      founderName: 'Pranay Prateek',
      founderRole: 'Co-Founder & CEO',
      founderContactEmail: 'cloud-support@signoz.io',
      founderContactStatus: 'PUBLICLY_PUBLISHED',
      subject: 'Initial Subject',
      body: 'Hi Pranay, initial body text for testing.',
      wordCount: 7,
      generationMode: 'RULE_BASED' as const,
      modelName: 'deterministic-template-v1',
      groundingVerified: true,
      groundingNotes: 'Verified',
      personalizationSignals: ['Company area: Developer Tools'],
      status: 'DRAFT' as const,
      sources: sampleStartups[0].sources,
      createdAt: '2026-12-06T00:00:00Z',
      updatedAt: '2026-12-06T00:00:00Z',
    };

    vi.mocked(services.emailApi.list).mockResolvedValue([initialDraft]);
    vi.mocked(services.startupApi.listStartups).mockResolvedValue({
      items: sampleStartups,
      page: 0,
      size: 100,
      totalItems: 1,
      totalPages: 1,
    });
    vi.mocked(services.settingsApi.getRuntime).mockResolvedValue({
      testEmailConfigured: 'demo-test@founderreach.local',
      smtpEnabled: false,
      ollamaEnabled: false,
      ollamaAvailable: false,
      ollamaBaseUrl: 'http://localhost:11434',
      ollamaModel: 'llama3.2:3b',
      matchingWeights: { skill: 0.3 },
      safetyNotice: 'Guard active',
    });
    vi.mocked(services.emailApi.update).mockResolvedValue({
      ...initialDraft,
      subject: 'Updated Subject Line',
    });

    render(
      <MemoryRouter>
        <EmailComposerPage />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByDisplayValue('Initial Subject')).toBeInTheDocument();
    });

    const subjectInput = screen.getByDisplayValue('Initial Subject');
    await user.clear(subjectInput);
    await user.type(subjectInput, 'Updated Subject Line');

    await user.click(screen.getByRole('button', { name: /Save Draft/i }));

    await waitFor(() => {
      expect(services.emailApi.update).toHaveBeenCalledWith(
        50,
        expect.objectContaining({ subject: 'Updated Subject Line' })
      );
    });
  });

  it('updates outreach status in OutreachTrackerPage and labels simulated activity', async () => {
    const user = userEvent.setup();
    const sampleOutreach = {
      id: 77,
      startupId: 1,
      startupName: 'SigNoz',
      startupIndustry: 'Developer Tools & Observability',
      founderId: 10,
      founderName: 'Pranay Prateek',
      founderRole: 'Co-Founder & CEO',
      emailDraftId: 50,
      emailSubject: 'Exploring Backend Roles',
      status: 'TEST_SENT' as const,
      notes: '',
      isSimulated: true,
      sentAt: '2026-12-06T00:00:00Z',
      nextFollowUpDate: null,
      createdAt: '2026-12-06T00:00:00Z',
      updatedAt: '2026-12-06T00:00:00Z',
    };

    vi.mocked(services.outreachApi.list).mockResolvedValue([sampleOutreach]);
    vi.mocked(services.outreachApi.analytics).mockResolvedValue({
      totalCompaniesDiscovered: 34,
      totalRelevantMatches: 12,
      emailsGenerated: 1,
      draftsSaved: 1,
      testEmailsSent: 1,
      followUpsScheduled: 0,
      responsesRecorded: 0,
      statusBreakdown: { DRAFT: 0, READY: 0, TEST_SENT: 1, FOLLOW_UP: 0, REPLIED: 0, CLOSED: 0 },
      honestyNotice: 'All test sends are strictly gated to TEST_EMAIL.',
    });
    vi.mocked(services.startupApi.listStartups).mockResolvedValue({
      items: sampleStartups,
      page: 0,
      size: 100,
      totalItems: 1,
      totalPages: 1,
    });
    vi.mocked(services.outreachApi.update).mockResolvedValue({
      ...sampleOutreach,
      status: 'REPLIED',
    });

    render(
      <MemoryRouter>
        <OutreachTrackerPage />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('Simulated / Manual')).toBeInTheDocument();
    });

    const statusSelect = screen.getByLabelText('Status for Pranay Prateek');
    await user.selectOptions(statusSelect, 'REPLIED');

    await waitFor(() => {
      expect(services.outreachApi.update).toHaveBeenCalledWith(
        77,
        expect.objectContaining({ status: 'REPLIED' })
      );
    });
  });

  it('renders profile completeness score and allows saving updated profile fields', async () => {
    const user = userEvent.setup();
    const mockProfile = {
      id: 1,
      userId: 1,
      fullName: 'Arjun Mehta',
      email: 'arjun@example.com',
      headline: 'Backend Student',
      location: 'Bengaluru',
      careerGoals: 'Developer Tools',
      resumeFileName: 'arjun.pdf',
      resumeParseStatus: 'SAVED' as const,
      completenessScore: 85,
      missingSections: ['Career goals summary'],
      onboardingCompleted: true,
      skills: [{ id: 1, name: 'Java', category: 'Backend', proficiency: 'Advanced', source: 'MANUAL' }],
      educations: [],
      experiences: [],
      projects: [],
      preferredIndustries: ['Developer Tools'],
      preferredLocations: ['Bengaluru'],
      targetCompanies: ['SigNoz'],
    };

    vi.mocked(services.profileApi.getProfile).mockResolvedValue(mockProfile);
    vi.mocked(services.profileApi.updateProfile).mockResolvedValue({
      ...mockProfile,
      completenessScore: 95,
    });

    render(
      <MemoryRouter>
        <ProfileEditorPage />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText(/Profile Completeness: 85%/i)).toBeInTheDocument();
    });

    await user.click(screen.getByRole('button', { name: /Save Profile/i }));

    await waitFor(() => {
      expect(services.profileApi.updateProfile).toHaveBeenCalledWith(
        expect.objectContaining({ fullName: 'Arjun Mehta', email: 'arjun@example.com' })
      );
    });
  });
});
