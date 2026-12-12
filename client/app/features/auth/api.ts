import { apiRequest } from "~/api/client";
import type { CurrentUser, PendingSignIn } from "./types";

/** Step 1: checks the e-mail and password; the API then e-mails a sign-in link. */
export function login(email: string, password: string): Promise<PendingSignIn> {
  return apiRequest("/auth/login", { method: "POST", body: { email, password } });
}

/** Sends a new sign-in link; the previous one stops working. */
export function resendSignInLink(): Promise<PendingSignIn> {
  return apiRequest("/auth/mfa/resend", { method: "POST" });
}

/** Step 2: completes the sign-in with the token of the link. */
export function verifySignInLink(token: string): Promise<CurrentUser> {
  return apiRequest("/auth/mfa", { method: "POST", body: { token } });
}

export function getCurrentUser(): Promise<CurrentUser> {
  return apiRequest("/auth/me");
}

export function logout(): Promise<void> {
  return apiRequest("/auth/logout", { method: "POST" });
}
