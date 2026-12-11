import { ApiError } from "~/api/client";

/**
 * Message shown when the password step fails. Every 401 gets the same text: the API
 * never says whether the e-mail, the password or the account status was wrong (EF-AUTH-07).
 */
export function loginErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    switch (error.status) {
      case 400:
        return "Enter a valid e-mail address and your password.";
      case 401:
        return "Incorrect e-mail or password.";
      case 429:
        return tooManyAttemptsMessage(error.retryAfter);
      case 503:
        return "The sign-in e-mail could not be sent. Try again in a moment.";
    }
  }
  return "The service is unavailable. Try again later.";
}

export function tooManyAttemptsMessage(retryAfter: number | null): string {
  if (retryAfter === null) {
    return "Too many attempts. Try again later.";
  }
  if (retryAfter < 60) {
    return `Too many attempts. Try again in ${retryAfter} s.`;
  }
  return `Too many attempts. Try again in ${Math.ceil(retryAfter / 60)} min.`;
}
