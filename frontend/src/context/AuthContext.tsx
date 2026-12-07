import React, { createContext, useContext, useState } from 'react';
import type { AuthResponse } from '../types';

interface AuthState {
  token: string | null;
  userId: number | null;
  fullName: string | null;
  email: string | null;
  onboardingCompleted: boolean;
}

interface AuthContextValue extends AuthState {
  isAuthenticated: boolean;
  setAuthSession: (auth: AuthResponse) => void;
  markOnboardingCompleted: () => void;
  logout: () => void;
}

const STORAGE_KEY = 'founderreach_user';
const TOKEN_KEY = 'founderreach_token';

function loadInitialState(): AuthState {
  const token = localStorage.getItem(TOKEN_KEY);
  const rawUser = localStorage.getItem(STORAGE_KEY);
  if (!token || !rawUser) {
    return {
      token: null,
      userId: null,
      fullName: null,
      email: null,
      onboardingCompleted: false,
    };
  }
  try {
    const parsed = JSON.parse(rawUser);
    return {
      token,
      userId: parsed.userId ?? null,
      fullName: parsed.fullName ?? null,
      email: parsed.email ?? null,
      onboardingCompleted: Boolean(parsed.onboardingCompleted),
    };
  } catch {
    return {
      token: null,
      userId: null,
      fullName: null,
      email: null,
      onboardingCompleted: false,
    };
  }
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [state, setState] = useState<AuthState>(loadInitialState);

  const setAuthSession = (auth: AuthResponse) => {
    localStorage.setItem(TOKEN_KEY, auth.token);
    const userObj = {
      userId: auth.userId,
      fullName: auth.fullName,
      email: auth.email,
      onboardingCompleted: auth.onboardingCompleted,
    };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(userObj));
    setState({
      token: auth.token,
      ...userObj,
    });
  };

  const markOnboardingCompleted = () => {
    setState((prev) => {
      const updated = { ...prev, onboardingCompleted: true };
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          userId: updated.userId,
          fullName: updated.fullName,
          email: updated.email,
          onboardingCompleted: true,
        })
      );
      return updated;
    });
  };

  const logout = () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(STORAGE_KEY);
    setState({
      token: null,
      userId: null,
      fullName: null,
      email: null,
      onboardingCompleted: false,
    });
  };

  return (
    <AuthContext.Provider
      value={{
        ...state,
        isAuthenticated: Boolean(state.token),
        setAuthSession,
        markOnboardingCompleted,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
