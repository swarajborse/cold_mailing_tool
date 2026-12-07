import { apiClient } from './client';
import type {
  ApiResponse,
  AuthResponse,
  CsvImportResult,
  DomainVerificationResponse,
  EmailDraft,
  FounderDetail,
  FounderEmail,
  OutreachAnalytics,
  OutreachPurpose,
  OutreachRecord,
  OutreachStatus,
  PageResponse,
  ResumeExtractionResponse,
  RuntimeSettings,
  StartupDetail,
  StartupFilterMetadata,
  StartupSummary,
  TestSendResponse,
  UpdateProfilePayload,
  UserProfile,
  VerificationStatus,
  EmailContactType,
  DiscoveryMethod,
  EmailDraftStatus,
} from '../types';

export const authApi = {
  register: async (fullName: string, email: string, password: string) => {
    const { data } = await apiClient.post<ApiResponse<AuthResponse>>('/auth/register', {
      fullName,
      email,
      password,
    });
    return data.data;
  },
  login: async (email: string, password: string) => {
    const { data } = await apiClient.post<ApiResponse<AuthResponse>>('/auth/login', {
      email,
      password,
    });
    return data.data;
  },
};

export const profileApi = {
  getProfile: async () => {
    const { data } = await apiClient.get<ApiResponse<UserProfile>>('/profile');
    return data.data;
  },
  updateProfile: async (payload: UpdateProfilePayload) => {
    const { data } = await apiClient.put<ApiResponse<UserProfile>>('/profile', payload);
    return data.data;
  },
  uploadResume: async (file: File) => {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await apiClient.post<ApiResponse<ResumeExtractionResponse>>(
      '/profile/resume',
      formData,
      { headers: { 'Content-Type': 'multipart/form-data' } }
    );
    return data.data;
  },
};

export interface StartupQueryParams {
  query?: string;
  industry?: string;
  location?: string;
  stage?: string;
  companySize?: string;
  hasCareersPage?: boolean;
  sortBy?: 'relevance' | 'name' | 'id';
  page?: number;
  size?: number;
}

export const startupApi = {
  listStartups: async (params: StartupQueryParams) => {
    const { data } = await apiClient.get<ApiResponse<PageResponse<StartupSummary>>>('/startups', {
      params,
    });
    return data.data;
  },
  getRecommended: async (limit = 6) => {
    const { data } = await apiClient.get<ApiResponse<StartupSummary[]>>('/startups/recommended', {
      params: { limit },
    });
    return data.data;
  },
  getFilters: async () => {
    const { data } = await apiClient.get<ApiResponse<StartupFilterMetadata>>('/startups/filters');
    return data.data;
  },
  getStartup: async (id: number) => {
    const { data } = await apiClient.get<ApiResponse<StartupDetail>>(`/startups/${id}`);
    return data.data;
  },
  importCsv: async (file: File) => {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await apiClient.post<ApiResponse<CsvImportResult>>(
      '/startups/import-csv',
      formData,
      { headers: { 'Content-Type': 'multipart/form-data' } }
    );
    return data.data;
  },
};

export const founderApi = {
  getFounder: async (id: number) => {
    const { data } = await apiClient.get<ApiResponse<FounderDetail>>(`/founders/${id}`);
    return data.data;
  },
  verifyDomain: async (founderId: number) => {
    const { data } = await apiClient.post<ApiResponse<DomainVerificationResponse>>(
      `/founders/${founderId}/verify-domain`
    );
    return data.data;
  },
  addEmail: async (
    founderId: number,
    payload: {
      email: string;
      contactType: EmailContactType;
      sourceUrl?: string;
      discoveryMethod: DiscoveryMethod;
      verificationStatus: VerificationStatus;
      notes?: string;
      runMxCheck: boolean;
    }
  ) => {
    const { data } = await apiClient.post<ApiResponse<FounderEmail>>(
      `/founders/${founderId}/emails`,
      payload
    );
    return data.data;
  },
  updateEmail: async (
    emailId: number,
    payload: {
      email: string;
      verificationStatus: VerificationStatus;
      sourceUrl?: string;
      notes?: string;
      runMxCheck: boolean;
    }
  ) => {
    const { data } = await apiClient.put<ApiResponse<FounderEmail>>(
      `/founders/emails/${emailId}`,
      payload
    );
    return data.data;
  },
};

export const emailApi = {
  generate: async (payload: {
    startupId: number;
    founderId: number;
    purpose: OutreachPurpose;
    preferOllama: boolean;
    customFocusNote?: string;
  }) => {
    const { data } = await apiClient.post<ApiResponse<EmailDraft>>('/emails/generate', payload);
    return data.data;
  },
  list: async () => {
    const { data } = await apiClient.get<ApiResponse<EmailDraft[]>>('/emails');
    return data.data;
  },
  get: async (id: number) => {
    const { data } = await apiClient.get<ApiResponse<EmailDraft>>(`/emails/${id}`);
    return data.data;
  },
  update: async (
    id: number,
    payload: { subject: string; body: string; status?: EmailDraftStatus }
  ) => {
    const { data } = await apiClient.put<ApiResponse<EmailDraft>>(`/emails/${id}`, payload);
    return data.data;
  },
  testSend: async (id: number, recipientEmail?: string) => {
    const { data } = await apiClient.post<ApiResponse<TestSendResponse>>(
      `/emails/${id}/test-send`,
      recipientEmail ? { recipientEmail } : {}
    );
    return data.data;
  },
};

export const outreachApi = {
  list: async () => {
    const { data } = await apiClient.get<ApiResponse<OutreachRecord[]>>('/outreach');
    return data.data;
  },
  create: async (payload: {
    startupId: number;
    founderId: number;
    emailDraftId?: number | null;
    emailSubject: string;
    status: OutreachStatus;
    notes?: string;
    nextFollowUpDate?: string | null;
  }) => {
    const { data } = await apiClient.post<ApiResponse<OutreachRecord>>('/outreach', payload);
    return data.data;
  },
  update: async (
    id: number,
    payload: { status: OutreachStatus; notes?: string; nextFollowUpDate?: string | null }
  ) => {
    const { data } = await apiClient.put<ApiResponse<OutreachRecord>>(`/outreach/${id}`, payload);
    return data.data;
  },
  analytics: async () => {
    const { data } = await apiClient.get<ApiResponse<OutreachAnalytics>>('/outreach/analytics');
    return data.data;
  },
};

export const settingsApi = {
  getRuntime: async () => {
    const { data } = await apiClient.get<ApiResponse<RuntimeSettings>>('/settings/runtime');
    return data.data;
  },
};
