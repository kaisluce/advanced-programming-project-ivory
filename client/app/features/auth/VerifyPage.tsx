import { useEffect, useRef, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router";
import { ApiError } from "~/api/client";
import { verifySignInLink } from "./api";
import { AuthCard } from "./components/AuthCard";

type Status = "verifying" | "invalid" | "unavailable";

/**
 * Step 2 of the sign-in: page opened by the link of the e-mail, /login/verify#token=…
 * The token is in the fragment, which the browser never sends to a server (ADR 0001).
 */
export function VerifyPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const [status, setStatus] = useState<Status>("verifying");
  // Last token sent to the API: React runs effects twice in development, and a token works only once.
  const sentToken = useRef<string | null>(null);

  // Follows the router's location, so a new link pasted in this tab (only the fragment
  // changes, the page does not reload) is handled too.
  useEffect(() => {
    const token = new URLSearchParams(location.hash.slice(1)).get("token");
    if (!token) {
      if (sentToken.current === null) {
        setStatus("invalid");
      }
      return;
    }
    if (token === sentToken.current) {
      return;
    }
    sentToken.current = token;
    setStatus("verifying");
    // Remove the token from the address bar and the browser history (SEC-17).
    navigate({ pathname: location.pathname, hash: "" }, { replace: true });

    verifySignInLink(token)
      .then(() => navigate("/", { replace: true }))
      .catch((error: unknown) => {
        const refused = error instanceof ApiError && (error.status === 400 || error.status === 401);
        setStatus(refused ? "invalid" : "unavailable");
      });
  }, [location.hash, location.pathname, navigate]);

  if (status === "verifying") {
    return (
      <AuthCard title="Signing you in…">
        <p role="status">Checking your sign-in link.</p>
      </AuthCard>
    );
  }

  return (
    <AuthCard title={status === "invalid" ? "Link not valid" : "Service unavailable"}>
      {status === "invalid" ? (
        <p>
          This link has expired, was already used, or was opened in another browser than the one
          where you typed your password.
        </p>
      ) : (
        <p>The sign-in could not be completed. Try again later.</p>
      )}
      <p className="text-center">
        <Link to="/login" className="font-medium text-blue-600 hover:underline dark:text-blue-400">
          Sign in again
        </Link>
      </p>
    </AuthCard>
  );
}
