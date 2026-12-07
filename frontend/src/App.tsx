import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Toaster } from 'react-hot-toast';
import { AuthProvider, useAuth } from './context/AuthContext';
import { AppLayout } from './components/Layout';
import { LandingLoginPage } from './pages/LandingLoginPage';
import { OnboardingPage } from './pages/OnboardingPage';
import { ProfileEditorPage } from './pages/ProfileEditorPage';
import { DashboardPage } from './pages/DashboardPage';
import { DiscoveryPage } from './pages/DiscoveryPage';
import { CompanyDetailPage } from './pages/CompanyDetailPage';
import { FounderDetailPage } from './pages/FounderDetailPage';
import { EmailComposerPage } from './pages/EmailComposerPage';
import { OutreachTrackerPage } from './pages/OutreachTrackerPage';
import { SettingsPage } from './pages/SettingsPage';

const ProtectedRoute: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { isAuthenticated } = useAuth();
  if (!isAuthenticated) {
    return <Navigate to="/" replace />;
  }
  return <>{children}</>;
};

export const AppRoutes: React.FC = () => (
  <Routes>
    <Route path="/" element={<LandingLoginPage />} />
    <Route path="/login" element={<LandingLoginPage />} />

    <Route
      element={
        <ProtectedRoute>
          <AppLayout />
        </ProtectedRoute>
      }
    >
      <Route path="/onboarding" element={<OnboardingPage />} />
      <Route path="/dashboard" element={<DashboardPage />} />
      <Route path="/profile" element={<ProfileEditorPage />} />
      <Route path="/discover" element={<DiscoveryPage />} />
      <Route path="/startups/:id" element={<CompanyDetailPage />} />
      <Route path="/founders/:id" element={<FounderDetailPage />} />
      <Route path="/emails" element={<EmailComposerPage />} />
      <Route path="/emails/:id" element={<EmailComposerPage />} />
      <Route path="/compose" element={<EmailComposerPage />} />
      <Route path="/outreach" element={<OutreachTrackerPage />} />
      <Route path="/settings" element={<SettingsPage />} />
    </Route>

    <Route path="*" element={<Navigate to="/" replace />} />
  </Routes>
);

export function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Toaster position="top-right" toastOptions={{ duration: 3500 }} />
        <AppRoutes />
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
