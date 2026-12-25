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

/** First password of a new account, with the token of the activation link. */
export function activateAccount(token: string, password: string): Promise<void> {
  return apiRequest("/auth/activate", { method: "POST", body: { token, password } });
}

/** New password after a reset by an administrator, with the token of the link. */
export function resetPassword(token: string, password: string): Promise<void> {
  return apiRequest("/auth/reset-password", { method: "POST", body: { token, password } });
}

/** The signed-in user changes the password; the sessions in other browsers end. */
export function changePassword(currentPassword: string, newPassword: string): Promise<void> {
  return apiRequest("/auth/password", { method: "POST", body: { currentPassword, newPassword } });
}

export function getCurrentUser(): Promise<CurrentUser> {
  return apiRequest("/auth/me");
}

export function logout(): Promise<void> {
  return apiRequest("/auth/logout", { method: "POST" });
}
