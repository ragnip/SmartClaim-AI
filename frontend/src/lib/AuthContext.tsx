"use client";

import { createContext, ReactNode, useContext, useEffect, useState } from "react";
import { api } from "./api";
import { clearToken, decodeToken, DecodedUser, getStoredToken, isExpired, storeToken } from "./auth";
import type { AuthResponse } from "./types";

interface AuthContextValue {
  user: DecodedUser | null;
  isLoading: boolean;
  login: (email: string, password: string) => Promise<DecodedUser>;
  register: (email: string, password: string, fullName: string, phone?: string) => Promise<DecodedUser>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<DecodedUser | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    const token = getStoredToken();
    if (token) {
      const decoded = decodeToken(token);
      if (decoded && !isExpired(decoded)) {
        setUser(decoded);
      } else {
        clearToken();
      }
    }
    setIsLoading(false);
  }, []);

  function applyAuthResponse(response: AuthResponse): DecodedUser {
    storeToken(response.token);
    const decoded = decodeToken(response.token);
    if (!decoded) {
      throw new Error("Received a malformed token from the server");
    }
    setUser(decoded);
    return decoded;
  }

  async function login(email: string, password: string) {
    const response = await api.post<AuthResponse>("/api/auth/login", { email, password }, { skipAuth: true });
    return applyAuthResponse(response);
  }

  async function register(email: string, password: string, fullName: string, phone?: string) {
    const response = await api.post<AuthResponse>(
      "/api/auth/register",
      { email, password, fullName, phone },
      { skipAuth: true }
    );
    return applyAuthResponse(response);
  }

  function logout() {
    clearToken();
    setUser(null);
  }

  return <AuthContext.Provider value={{ user, isLoading, login, register, logout }}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
}
