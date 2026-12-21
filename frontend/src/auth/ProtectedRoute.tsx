import { Navigate } from "react-router-dom";
import type { ReactNode } from "react";
import { homeFor, useAuth } from "./AuthContext";
import type { Role } from "../types";

export default function ProtectedRoute({ roles, children }: { roles: Role[]; children: ReactNode }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/register" replace />;
  if (!roles.includes(user.role)) return <Navigate to={homeFor(user.role)} replace />;
  return <>{children}</>;
}
