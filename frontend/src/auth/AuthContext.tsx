import { createContext, useContext, useMemo, useState } from "react";
import type { ReactNode } from "react";
import type { AuthUser, Role } from "../types";

const KEY = "plaAuthUser";

interface AuthValue {
  user: AuthUser | null;
  signIn: (user: AuthUser) => void;
  signOut: () => void;
}

const AuthContext = createContext<AuthValue | null>(null);

export const homeFor = (role: Role) =>
  role === "ADMIN" ? "/admin" : role === "JUDGE" ? "/judge-dashboard" : "/registration";

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(() => {
    try {
      const raw = sessionStorage.getItem(KEY);
      return raw ? (JSON.parse(raw) as AuthUser) : null;
    } catch {
      return null;
    }
  });

  const value = useMemo<AuthValue>(
    () => ({
      user,
      signIn: (u) => {
        sessionStorage.setItem(KEY, JSON.stringify(u));
        if (u.token) sessionStorage.setItem("plaToken", u.token);
        setUser(u);
      },
      signOut: () => {
        sessionStorage.removeItem(KEY);
        sessionStorage.removeItem("plaToken");
        sessionStorage.removeItem("plaPendingLogin");
        setUser(null);
      },
    }),
    [user]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used inside <AuthProvider>");
  return ctx;
}
