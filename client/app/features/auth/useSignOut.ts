import { useState } from "react";
import { useNavigate } from "react-router";
import { ApiError } from "~/api/client";
import { logout } from "./api";

export function useSignOut() {
  const navigate = useNavigate();
  const [failed, setFailed] = useState(false);

  async function signOut() {
    setFailed(false);
    try {
      await logout();
    } catch (error) {
      // A 401 means the session had already ended: the user is signed out anyway.
      if (!(error instanceof ApiError && error.status === 401)) {
        setFailed(true);
        return;
      }
    }
    navigate("/login", { replace: true });
  }

  return { signOut, failed };
}
