export type Role = "ADMIN" | "JUDGE" | "INDIVIDUAL";
/** What the person picks on the login screen. Admins can pick either. */
export type LoginType = "Individual" | "Judge";

export interface AuthUser {
  email: string;
  role: Role;
  name?: string;
  token?: string;
}

export type ParticipantType = "INDIVIDUAL" | "INSTITUTION";
export type PaymentMethod = "ONLINE" | "OFFLINE" | "NONE";

export interface RegistrationInput {
  participantType: ParticipantType;
  name: string;
  contactPerson: string;
  mobile: string;
  email: string;
  telephone: string;
  address: string;
  entryCodes: string[]; // e.g. "B/a", "P/-"
  paymentMethod: PaymentMethod;
  declarationAccepted: boolean;
}

export interface Registration extends RegistrationInput {
  id: string;
  tokenNumber: string; // generated on registration and mapped to the email, e.g. "TKN-0001"
  amount: number;
  createdAt: string;
}

/** Fields an admin may change. Email and token number are fixed. */
export type RegistrationUpdate = Omit<RegistrationInput, "email" | "declarationAccepted">;

export interface Judge {
  id: string;
  name: string;
  email: string;
  categoryCodes: string[]; // assigned item codes, e.g. ["B/a","B/b","C/-"]; a whole class = all its codes
}

export interface JudgeEntry {
  entryId: string;
  code: string;
  classLetter: string;
  categoryLabel: string;
  tokenNumber: string; // judges see the token only, never the contestant's name
  marks: number | null;
}

export interface JudgeView {
  name: string;
  categoryCodes: string[];
  entries: JudgeEntry[];
}

export interface ResultRow {
  entryId: string;
  code: string;
  classLetter: string;
  categoryLabel: string;
  tokenNumber: string;
  contestantName: string;
  participantType: ParticipantType;
  scores: { judgeName: string; marks: number }[];
  judgesAssigned: number; // judges whose assignment covers this sub-class
  average: number | null;
  rank: number | null; // rank within the sub-class (1 = winner; ties share a rank)
}

export interface AdminStats {
  registrations: number;
  entries: number;
  judges: number;
  scoredEntries: number;
}
