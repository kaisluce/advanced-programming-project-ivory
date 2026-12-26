import { useState, type FormEvent } from "react";
import { useNavigate } from "react-router";
import { ApiError } from "~/api/client";
import { Alert } from "~/components/ui/Alert";
import { Button } from "~/components/ui/Button";
import { TextField } from "~/components/ui/TextField";
import { changePassword } from "./api";
import { tooManyAttemptsMessage } from "./errors";

/** Change of password by the signed-in user (EF-AUTH-08). */
export function ChangePasswordPage() {
  const navigate = useNavigate();
  const [current, setCurrent] = useState("");
  const [password, setPassword] = useState("");
  const [confirmation, setConfirmation] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaved(false);
    if (password !== confirmation) {
      setError("The two new passwords are different.");
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      await changePassword(current, password);
      setSaved(true);
      setCurrent("");
      setPassword("");
      setConfirmation("");
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        navigate("/login");
      } else if (err instanceof ApiError && err.status === 400) {
        // Wrong current password, or the rule broken by the new one.
        setError(err.message);
      } else if (err instanceof ApiError && err.status === 429) {
        setError(tooManyAttemptsMessage(err.retryAfter));
      } else {
        setError("The service is unavailable. Try again later.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="max-w-sm">
      <h1 className="mb-6 text-2xl font-semibold">Change your password</h1>
      <form className="space-y-4" onSubmit={handleSubmit}>
        {error && <Alert tone="error">{error}</Alert>}
        {saved && <Alert tone="success">Password saved. You are signed out of your other browsers.</Alert>}
        <TextField
          label="Current password"
          type="password"
          name="current-password"
          autoComplete="current-password"
          required
          maxLength={128}
          value={current}
          onChange={(event) => setCurrent(event.target.value)}
        />
        <TextField
          label="New password (at least 12 characters)"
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
          label="Confirm the new password"
          type="password"
          name="confirm-password"
          autoComplete="new-password"
          required
          maxLength={128}
          value={confirmation}
          onChange={(event) => setConfirmation(event.target.value)}
        />
        <Button type="submit" disabled={submitting}>
          {submitting ? "Saving…" : "Save the password"}
        </Button>
      </form>
    </section>
  );
}
