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

const USER_KEY = "sv_user_profile";

const userStorage = {
  get: (): UserProfile | null => {
    if (typeof window === "undefined") return null;
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? (JSON.parse(raw) as UserProfile) : null;
    } catch {
      return null;
    }
  },
  set: (user: UserProfile) => {
    if (typeof window !== "undefined") {
      localStorage.setItem(USER_KEY, JSON.stringify(user));
    }
  },
  clear: () => {
    if (typeof window !== "undefined") localStorage.removeItem(USER_KEY);
  },
};

// Compute synchronously at module init — no network, no blocking
const _cachedUser = (): UserProfile | null => {
  if (typeof window === "undefined") return null;
  return tokenStorage.getAccess() ? userStorage.get() : null;
};

export const useAuthStore = create<AuthState>((set) => {
  const cachedUser = _cachedUser();
  const hasToken =
    typeof window !== "undefined" && !!tokenStorage.getAccess();

  return {
    user: cachedUser,
    isAuthenticated: cachedUser !== null,
    // Only show loading state when there is a token but no cached user yet
    isLoading: hasToken && cachedUser === null,

    login: async (email, password) => {
      const tokens = await authApi.login(email, password);
      tokenStorage.set(tokens.accessToken, tokens.refreshToken);
      const user = await authApi.me();
      userStorage.set(user);
      set({ user, isAuthenticated: true });
    },

    register: async (email, password) => {
      const tokens = await authApi.register(email, password);
      tokenStorage.set(tokens.accessToken, tokens.refreshToken);
      const user = await authApi.me();
      userStorage.set(user);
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
      userStorage.clear();
      set({ user: null, isAuthenticated: false });
    },

    fetchMe: async () => {
      if (!tokenStorage.getAccess()) {
        set({ isLoading: false, user: null, isAuthenticated: false });
        return;
      }
      const cached = userStorage.get();
      if (cached) {
        // Restore immediately (already done at init), then silently refresh in background
        set({ user: cached, isAuthenticated: true, isLoading: false });
        authApi
          .me()
          .then((fresh) => {
            userStorage.set(fresh);
            set({ user: fresh });
          })
          .catch(() => {
            tokenStorage.clear();
            userStorage.clear();
            set({ user: null, isAuthenticated: false });
          });
        return;
      }
      // First login after clearing cache — blocking fetch
      try {
        const user = await authApi.me();
        userStorage.set(user);
        set({ user, isAuthenticated: true, isLoading: false });
      } catch {
        tokenStorage.clear();
        userStorage.clear();
        set({ user: null, isAuthenticated: false, isLoading: false });
      }
    },
  };
});
