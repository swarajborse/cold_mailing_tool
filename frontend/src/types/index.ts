export type VerificationStatus =
  | 'PUBLICLY_PUBLISHED'
  | 'DOMAIN_VALID'
  | 'MX_VALID'
  | 'INFERRED_UNVERIFIED'
  | 'UNKNOWN';

export type ConfidenceLevel = 'HIGH' | 'MEDIUM' | 'LOW' | 'UNVERIFIED';

export type DiscoveryMethod =
  | 'OFFICIAL_CONTACT_PAGE'
  | 'FOUNDER_PUBLIC_PROFILE'
  | 'PRESS_RELEASE'
  | 'ACCELERATOR_PROFILE'
  | 'MANUAL_ENTRY'
  | 'DOMAIN_MX_CHECK'
  | 'PATTERN_CANDIDATE';

export type EmailContactType = 'COMPANY_PUBLIC' | 'FOUNDER_DIRECT' | 'PATTERN_SUGGESTION';

export type OutreachStatus = 'DRAFT' | 'READY' | 'TEST_SENT' | 'FOLLOW_UP' | 'REPLIED' | 'CLOSED';

export type EmailDraftStatus = 'DRAFT' | 'READY' | 'TEST_SENT';

export type GenerationMode = 'RULE_BASED' | 'OLLAMA_LLM';

export type OutreachPurpose =
  | 'INTERNSHIP'
  | 'FULL_TIME_ROLE'
  | 'PRODUCT_CHAT'
  | 'EXPLORING_OPPORTUNITIES';

export type ResumeParseStatus = 'NONE' | 'EXTRACTED_PENDING_REVIEW' | 'SAVED' | 'FAILED';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  userId: number;
  fullName: string;
  email: string;
  onboardingCompleted: boolean;
}

export interface SkillDto {
  id?: number | null;
  name: string;
  category?: string | null;
  proficiency?: string | null;
  source?: string | null;
}

export interface EducationDto {
  id?: number | null;
  institution: string;
  degree?: string | null;
  fieldOfStudy?: string | null;
  graduationYear?: string | null;
  grade?: string | null;
}

export interface ExperienceDto {
  id?: number | null;
  organization: string;
  roleTitle: string;
  duration?: string | null;
  description?: string | null;
  isInternship: boolean;
}

export interface ProjectDto {
  id?: number | null;
  title: string;
  description?: string | null;
  techStack?: string | null;
  projectUrl?: string | null;
}

export interface UserProfile {
  id: number;
  userId: number;
  fullName: string;
  email: string;
  headline?: string | null;
  location?: string | null;
  careerGoals?: string | null;
  resumeFileName?: string | null;
  resumeParseStatus: ResumeParseStatus;
  resumeParsedAt?: string | null;
  completenessScore: number;
  missingSections: string[];
  onboardingCompleted: boolean;
  skills: SkillDto[];
  educations: EducationDto[];
  experiences: ExperienceDto[];
  projects: ProjectDto[];
  preferredIndustries: string[];
  preferredLocations: string[];
  targetCompanies: string[];
}

export interface UpdateProfilePayload {
  fullName: string;
  email: string;
  headline?: string | null;
  location?: string | null;
  careerGoals?: string | null;
  onboardingCompleted: boolean;
  skills: SkillDto[];
  educations: EducationDto[];
  experiences: ExperienceDto[];
  projects: ProjectDto[];
  preferredIndustries: string[];
  preferredLocations: string[];
  targetCompanies: string[];
}

export interface ResumeExtractionResponse {
  fileName: string;
  status: ResumeParseStatus;
  fullName?: string | null;
  email?: string | null;
  location?: string | null;
  skills: SkillDto[];
  educations: EducationDto[];
  experiences: ExperienceDto[];
  projects: ProjectDto[];
  detectedInterests: string[];
  extractedPreviewText: string;
  notice: string;
}

export interface StartupSource {
  id: number;
  sourceName: string;
  sourceUrl: string;
  sourceType: string;
  verifiedAt?: string | null;
}

export interface MatchBreakdown {
  overallScore: number;
  skillScore: number;
  industryScore: number;
  careerInterestScore: number;
  experienceScore: number;
  locationScore: number;
  weights: Record<string, number>;
  matchedSkills: string[];
  matchedIndustries: string[];
  matchedLocations: string[];
  targetCompanyMatch: boolean;
  explanation: string;
  factualBasisNotice: string;
}

export interface FounderSummary {
  id: number;
  name: string;
  role: string;
  publicProfileUrl?: string | null;
  primaryEmailDisplay: string;
  primaryEmailStatus: VerificationStatus;
}

export interface FounderEmail {
  id: number;
  email: string;
  contactType: EmailContactType;
  sourceUrl?: string | null;
  discoveryMethod: DiscoveryMethod;
  verificationStatus: VerificationStatus;
  confidenceLevel: ConfidenceLevel;
  mxRecords?: string | null;
  notes?: string | null;
  lastCheckedAt?: string | null;
}

export interface FounderDetail {
  id: number;
  startupId: number;
  startupName: string;
  startupWebsite: string;
  startupDomain?: string | null;
  startupIndustry: string;
  startupLocation: string;
  name: string;
  role: string;
  background: string;
  publicProfileUrl?: string | null;
  sourceUrl?: string | null;
  lastVerifiedDate?: string | null;
  emails: FounderEmail[];
  startupSources: StartupSource[];
}

export interface StartupSummary {
  id: number;
  name: string;
  slug: string;
  description: string;
  website: string;
  domain?: string | null;
  industry: string;
  location: string;
  stage: string;
  companySize: string;
  careersPage?: string | null;
  linkedinUrl?: string | null;
  fundingInfo: string;
  publicContactEmail?: string | null;
  lastVerifiedDate?: string | null;
  founders: FounderSummary[];
  sources: StartupSource[];
  match?: MatchBreakdown | null;
}

export interface StartupDetail {
  id: number;
  name: string;
  slug: string;
  description: string;
  website: string;
  domain?: string | null;
  industry: string;
  location: string;
  stage: string;
  companySize: string;
  careersPage?: string | null;
  linkedinUrl?: string | null;
  fundingInfo: string;
  publicContactEmail?: string | null;
  lastVerifiedDate?: string | null;
  founders: FounderDetail[];
  sources: StartupSource[];
  match?: MatchBreakdown | null;
}

export interface StartupFilterMetadata {
  industries: string[];
  locations: string[];
  stages: string[];
  companySizes: string[];
}

export interface CsvImportResult {
  totalRowsProcessed: number;
  startupsCreated: number;
  startupsUpdated: number;
  foundersCreated: number;
  warnings: string[];
}

export interface DomainVerificationResponse {
  domain: string;
  domainResolved: boolean;
  mxFound: boolean;
  mxRecords: string[];
  resultingStatus: VerificationStatus;
  unverifiedPatternCandidates: string[];
  disclaimer: string;
  checkedAt: string;
}

export interface EmailDraft {
  id: number;
  startupId: number;
  startupName: string;
  startupWebsite: string;
  startupIndustry: string;
  founderId: number;
  founderName: string;
  founderRole: string;
  founderContactEmail: string;
  founderContactStatus: string;
  subject: string;
  body: string;
  wordCount: number;
  generationMode: GenerationMode;
  modelName?: string | null;
  groundingVerified: boolean;
  groundingNotes?: string | null;
  personalizationSignals: string[];
  status: EmailDraftStatus;
  lastTestRecipient?: string | null;
  lastTestDeliveryMode?: string | null;
  lastTestSentAt?: string | null;
  sources: StartupSource[];
  createdAt: string;
  updatedAt: string;
}

export interface TestSendResponse {
  emailDraftId: number;
  recipientEmail: string;
  deliveryMode: string;
  externalEmailDelivered: boolean;
  message: string;
  sentAt: string;
}

export interface OutreachRecord {
  id: number;
  startupId: number;
  startupName: string;
  startupIndustry: string;
  founderId: number;
  founderName: string;
  founderRole: string;
  emailDraftId?: number | null;
  emailSubject: string;
  status: OutreachStatus;
  notes?: string | null;
  isSimulated: boolean;
  sentAt?: string | null;
  nextFollowUpDate?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface OutreachAnalytics {
  totalCompaniesDiscovered: number;
  totalRelevantMatches: number;
  emailsGenerated: number;
  draftsSaved: number;
  testEmailsSent: number;
  followUpsScheduled: number;
  responsesRecorded: number;
  statusBreakdown: Record<string, number>;
  honestyNotice: string;
}

export interface RuntimeSettings {
  testEmailConfigured: string;
  smtpEnabled: boolean;
  ollamaEnabled: boolean;
  ollamaAvailable: boolean;
  ollamaBaseUrl: string;
  ollamaModel: string;
  matchingWeights: Record<string, number>;
  safetyNotice: string;
}
