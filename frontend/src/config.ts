import type { ParticipantType } from "./types";

/** Use the in-browser mock API. Set VITE_USE_MOCK=false once Spring Boot is ready. */
export const USE_MOCK_API = (import.meta.env.VITE_USE_MOCK ?? "true") === "true";

export const API_BASE_URL: string =
  import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080/api";

/** Entry fee per selected competition entry. */
export const FEE_PER_ENTRY: Record<ParticipantType, number> = {
  INDIVIDUAL: 0,
  INSTITUTION: 20,
};

export const MAX_MARKS = 10;

/** Mock only: in the real system the admin email lives in the database. */
export const MOCK_ADMIN_EMAILS = ["admin@plantlovers.org"];

export const calcFee = (type: ParticipantType, entryCount: number) =>
  FEE_PER_ENTRY[type] * entryCount;

export const DECLARATION_TEXT =
  "I declare that the exhibits entered by me have been raised by me and have been my property for at least three months before the Flower Show. I agree to abide by the rules and the decision of the Flower Show Committee.";
