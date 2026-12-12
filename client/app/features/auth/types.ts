import type { Role } from "~/types/user";

/** The signed-in user, as returned by GET /api/v1/auth/me (ADR 0001). */
export interface CurrentUser {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
  siteId: number | null;
  regionId: number | null;
  supplierId: number | null;
}

/** Answer of the password step: a sign-in link was sent by e-mail. */
export interface PendingSignIn {
  /** ISO-8601 instant after which the link no longer works. */
  expiresAt: string;
}
