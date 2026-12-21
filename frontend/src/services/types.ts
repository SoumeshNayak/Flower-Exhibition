import type {
  AdminStats, AuthUser, Judge, JudgeView, LoginType,
  Registration, RegistrationInput, RegistrationUpdate, ResultRow,
} from "../types";

/**
 * Everything the UI needs from the backend. The mock and the Spring Boot (HTTP)
 * implementations both satisfy this, so pages never know which one is active.
 * The backend identifies the caller from the auth token, so none of these
 * take the logged-in user's email.
 */
export interface Api {
  // --- auth ---
  sendOtp(email: string, type: LoginType): Promise<void>;
  verifyOtp(email: string, otp: string, type: LoginType): Promise<AuthUser>;

  // --- individual / institution ---
  submitRegistration(input: RegistrationInput): Promise<Registration>;
  getMyRegistration(): Promise<Registration | null>;

  // --- admin ---
  getStats(): Promise<AdminStats>;
  listRegistrations(): Promise<Registration[]>;
  updateRegistration(id: string, input: RegistrationUpdate): Promise<Registration>;
  deleteRegistration(id: string): Promise<void>;
  listJudges(): Promise<Judge[]>;
  addJudge(input: { name: string; email: string }): Promise<Judge>;
  removeJudge(id: string): Promise<void>;
  assignCategories(judgeId: string, categoryCodes: string[]): Promise<Judge>;
  getResults(): Promise<ResultRow[]>;

  // --- judge ---
  getJudgeView(): Promise<JudgeView>;
  saveMarks(entryId: string, marks: number): Promise<void>;
}
