"use client";

import { create } from "zustand";
import { authApi, tokenStorage } from "@/lib/api-client";
import type { UserProfile } from "@/lib/types";

interface AuthState {
  user: UserProfile | null;
  isLoading: boolean;
  isAuthenticated: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  fetchMe: () => Promise<void>;
}

export const useAuthStore = create<AuthState>((set) => ({
  user: null,
  isLoading: true,
  isAuthenticated: false,

  login: async (email, password) => {
    const tokens = await authApi.login(email, password);
    tokenStorage.set(tokens.accessToken, tokens.refreshToken);
    const user = await authApi.me();
    set({ user, isAuthenticated: true });
  },

  register: async (email, password) => {
    const tokens = await authApi.register(email, password);
    tokenStorage.set(tokens.accessToken, tokens.refreshToken);
    const user = await authApi.me();
    set({ user, isAuthenticated: true });
  },

  logout: async () => {
    const refresh = tokenStorage.getRefresh();
    if (refresh) {
      try {
        await authApi.logout(refresh);
      } catch {}
    }
    tokenStorage.clear();
    set({ user: null, isAuthenticated: false });
  },

  fetchMe: async () => {
    if (!tokenStorage.getAccess()) {
      set({ isLoading: false });
      return;
    }
    try {
      const user = await authApi.me();
      set({ user, isAuthenticated: true, isLoading: false });
    } catch {
      tokenStorage.clear();
      set({ user: null, isAuthenticated: false, isLoading: false });
    }
  },
}));
