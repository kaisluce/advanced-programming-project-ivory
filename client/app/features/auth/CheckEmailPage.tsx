import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router";
import { ApiError } from "~/api/client";
import { Alert } from "~/components/ui/Alert";
import { Button } from "~/components/ui/Button";
import { resendSignInLink } from "./api";
import { AuthCard } from "./components/AuthCard";
import { tooManyAttemptsMessage } from "./errors";

/** Navigation state passed by the sign-in page. */
export interface CheckEmailState {
  expiresAt?: string;
}

type Notice = { tone: "success" | "error"; message: string };

/** Between the two steps: the sign-in link has been e-mailed (ADR 0001). */
export function CheckEmailPage() {
  const location = useLocation();
  const [expiresAt, setExpiresAt] = useState<string | null>(null);
  const [notice, setNotice] = useState<Notice | null>(null);
  const [expired, setExpired] = useState(false);
  const [sending, setSending] = useState(false);

  // Read after the first render: the server renders this page without navigation state.
  useEffect(() => {
    setExpiresAt((location.state as CheckEmailState | null)?.expiresAt ?? null);
  }, [location.state]);

  async function handleResend() {
    setNotice(null);
    setSending(true);
    try {
      const pending = await resendSignInLink();
      setExpiresAt(pending.expiresAt);
      setNotice({ tone: "success", message: "A new link was sent. The previous one no longer works." });
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) {
        setExpired(true);
      } else if (error instanceof ApiError && error.status === 429) {
        setNotice({ tone: "error", message: tooManyAttemptsMessage(error.retryAfter) });
      } else {
        setNotice({ tone: "error", message: "The e-mail could not be sent. Try again in a moment." });
      }
    } finally {
      setSending(false);
    }
  }

  if (expired) {
    return (
      <AuthCard title="Sign-in expired">
        <p>Your sign-in has expired. Type your e-mail and password again to get a new link.</p>
        <SignInAgainLink />
      </AuthCard>
    );
  }

  return (
    <AuthCard title="Check your e-mail">
      <p>
        We sent you a sign-in link. Open it <strong>in this browser</strong> to finish signing in.
      </p>
      <p>
        The link works once
        {expiresAt ? `, until ${formatTime(expiresAt)}` : ", for a few minutes"}.
      </p>
      {notice && <Alert tone={notice.tone}>{notice.message}</Alert>}
      <Button type="button" variant="secondary" className="w-full" disabled={sending} onClick={handleResend}>
        {sending ? "Sending…" : "Send a new link"}
      </Button>
      <SignInAgainLink label="Use another account" />
      {import.meta.env.DEV && (
        <Alert tone="info">
          Development: the e-mail is in Mailpit,{" "}
          <a className="underline" href="http://localhost:8025" target="_blank" rel="noreferrer">
            localhost:8025
          </a>
          .
        </Alert>
      )}
    </AuthCard>
  );
}

function SignInAgainLink({ label = "Sign in again" }: { label?: string }) {
  return (
    <p className="text-center">
      <Link to="/login" className="font-medium text-blue-600 hover:underline dark:text-blue-400">
        {label}
      </Link>
    </p>
  );
}

function formatTime(instant: string): string {
  return new Date(instant).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
}
