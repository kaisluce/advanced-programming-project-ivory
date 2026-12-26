import { useEffect, useState, type FormEvent } from "react";
import { Link, useLocation, useNavigate } from "react-router";
import { ApiError } from "~/api/client";
import { Alert } from "~/components/ui/Alert";
import { Button } from "~/components/ui/Button";
import { TextField } from "~/components/ui/TextField";
import { AuthCard } from "./components/AuthCard";

interface SetPasswordPageProps {
  title: string;
  submitLabel: string;
  /** Sends the token of the link and the chosen password to the API. */
  save: (token: string, password: string) => Promise<void>;
}

type Status = "form" | "invalid" | "done";

/**
 * Page opened by an activation or reset link, …#token=… The token is in the fragment, which
 * the browser never sends to a server; it is kept in memory only (SEC-17).
 */
export function SetPasswordPage({ title, submitLabel, save }: SetPasswordPageProps) {
  const location = useLocation();
  const navigate = useNavigate();
  const [token, setToken] = useState<string | null>(null);
  const [status, setStatus] = useState<Status>("form");
  const [password, setPassword] = useState("");
  const [confirmation, setConfirmation] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    const received = new URLSearchParams(location.hash.slice(1)).get("token");
    if (received) {
      setToken(received);
      setStatus("form");
      // Remove the token from the address bar and the browser history.
      navigate({ pathname: location.pathname, hash: "" }, { replace: true });
    }
  }, [location.hash, location.pathname, navigate]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!token) {
      setStatus("invalid");
      return;
    }
    if (password !== confirmation) {
      setError("The two passwords are different.");
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      await save(token, password);
      setStatus("done");
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        setStatus("invalid");
      } else if (err instanceof ApiError && err.status === 400) {
        // The API says which rule the password breaks.
        setError(err.message);
      } else {
        setError("The service is unavailable. Try again later.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  if (status === "invalid") {
    return (
      <AuthCard title="Link not valid">
        <p>This link has expired or was already used. Ask your administrator for a new one.</p>
      </AuthCard>
    );
  }

  if (status === "done") {
    return (
      <AuthCard title="Password saved">
        <p role="status">You can now sign in with your new password.</p>
        <p className="text-center">
          <Link to="/login" className="font-medium text-blue-600 hover:underline dark:text-blue-400">
            Sign in
          </Link>
        </p>
      </AuthCard>
    );
  }

  return (
    <AuthCard title={title}>
      <form className="space-y-4" onSubmit={handleSubmit}>
        {error && <Alert tone="error">{error}</Alert>}
        <TextField
          label="New password"
          type="password"
          name="new-password"
          autoComplete="new-password"
          required
          minLength={12}
          maxLength={128}
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
        <TextField
          label="Confirm the password"
          type="password"
          name="confirm-password"
          autoComplete="new-password"
          required
          maxLength={128}
          value={confirmation}
          onChange={(event) => setConfirmation(event.target.value)}
        />
        <Button type="submit" className="w-full" disabled={submitting}>
          {submitting ? "Saving…" : submitLabel}
        </Button>
      </form>
      <p className="text-xs text-gray-500 dark:text-gray-400">
        At least 12 characters. A sentence is easier to remember than a complicated word.
      </p>
    </AuthCard>
  );
}
