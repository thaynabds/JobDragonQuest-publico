import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";

import { forgetSettings } from "../assistant/settings";
import { onTokenChange, refreshSession, setAccessToken } from "../api/client";
import { api } from "../api/endpoints";
import type { Me, TokenResponse } from "../api/types";

interface Auth {
  user: Me | null;
  ready: boolean;
  /** Com 2FA ativo, devolve o desafio da segunda etapa em vez de entrar. */
  login: (email: string, password: string, rememberMe?: boolean) => Promise<{ desafio: string } | null>;
  completeTwoFactor: (desafio: string, codigo: string) => Promise<void>;
  register: (firstName: string, lastName: string, email: string, password: string, locale: string, termsVersion?: string) => Promise<void>;
  logout: () => Promise<void>;
  reloadUser: () => Promise<void>;
}

const AuthContext = createContext<Auth | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Me | null>(null);
  const [ready, setReady] = useState(false);

  const loadMe = useCallback(async () => {
    const { data } = await api.me();
    setUser(data);
  }, []);

  // Ao abrir o painel, tenta retomar a sessão pelo cookie HttpOnly.
  useEffect(() => {
    let active = true;
    refreshSession()
      .then(async (token) => {
        if (token && active) {
          await loadMe();
        }
      })
      .catch(() => setUser(null))
      .finally(() => active && setReady(true));
    const unsubscribe = onTokenChange((token) => {
      if (!token) {
        setUser(null);
      }
    });
    return () => {
      active = false;
      unsubscribe();
    };
  }, [loadMe]);

  const value = useMemo<Auth>(
    () => ({
      user,
      ready,
      login: async (email, password, rememberMe = true) => {
        const { data } = await api.login({ email, password, rememberMe });
        if ("segundoFator" in data && data.segundoFator) {
          return { desafio: data.desafio };
        }
        setAccessToken((data as TokenResponse).accessToken);
        await loadMe();
        return null;
      },
      completeTwoFactor: async (desafio, codigo) => {
        const { data } = await api.twoFactorLogin(desafio, codigo);
        setAccessToken(data.accessToken);
        await loadMe();
      },
      register: async (firstName, lastName, email, password, locale, termsVersion) => {
        const timeZone = Intl.DateTimeFormat().resolvedOptions().timeZone || "America/Recife";
        const { data } = await api.register({ firstName, lastName, email, password, locale, timeZone, termsVersion });
        setAccessToken(data.accessToken);
        await loadMe();
      },
      reloadUser: loadMe,
      logout: async () => {
        try {
          await api.logout();
        } finally {
          forgetSettings();
          setAccessToken(null);
          setUser(null);
        }
      },
    }),
    [user, ready, loadMe],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): Auth {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth fora do AuthProvider");
  }
  return context;
}
