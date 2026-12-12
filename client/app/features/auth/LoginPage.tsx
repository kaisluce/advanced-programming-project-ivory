import { useState, type FormEvent } from "react";
import { useNavigate } from "react-router";
import { Alert } from "~/components/ui/Alert";
import { Button } from "~/components/ui/Button";
import { TextField } from "~/components/ui/TextField";
import { login } from "./api";
import type { CheckEmailState } from "./CheckEmailPage";
import { AuthCard } from "./components/AuthCard";
import { loginErrorMessage } from "./errors";

/** Step 1 of the sign-in: e-mail and password (ADR 0001). */
export function LoginPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const pending = await login(email.trim(), password);
      const state: CheckEmailState = { expiresAt: pending.expiresAt };
      navigate("/login/check-email", { state });
    } catch (err) {
      setError(loginErrorMessage(err));
      setPassword("");
      setSubmitting(false);
    }
  }

  return (
    <AuthCard title="Sign in">
      <form className="space-y-4" onSubmit={handleSubmit}>
        {error && <Alert tone="error">{error}</Alert>}
        <TextField
          label="Professional e-mail"
          type="email"
          name="email"
          autoComplete="username"
          required
          maxLength={254}
          value={email}
          onChange={(event) => setEmail(event.target.value)}
        />
        <TextField
          label="Password"
          type="password"
          name="password"
          autoComplete="current-password"
          required
          maxLength={128}
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
        <Button type="submit" className="w-full" disabled={submitting}>
          {submitting ? "Checking…" : "Continue"}
        </Button>
      </form>
      <p className="text-xs text-gray-500 dark:text-gray-400">
        After your password, we e-mail you a single-use link to finish signing in.
      </p>
    </AuthCard>
  );
}
