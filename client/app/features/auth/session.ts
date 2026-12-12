import { redirect, useRouteLoaderData } from "react-router";
import { ApiError } from "~/api/client";
import { getCurrentUser } from "./api";
import type { CurrentUser } from "./types";

/** Id of the layout route that guards every signed-in page (app/routes/protected.tsx). */
const PROTECTED_ROUTE_ID = "routes/protected";

/** Returns the signed-in user, or sends the browser to the sign-in page. */
export async function requireCurrentUser(): Promise<CurrentUser> {
  try {
    return await getCurrentUser();
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      throw redirect("/login");
    }
    throw error;
  }
}

/** The signed-in user, in any page under the protected layout. */
export function useCurrentUser(): CurrentUser {
  const data = useRouteLoaderData(PROTECTED_ROUTE_ID) as { user: CurrentUser } | undefined;
  if (!data) {
    throw new Error("useCurrentUser() is only available in pages under the protected layout.");
  }
  return data.user;
}
