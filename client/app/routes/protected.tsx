import { Outlet } from "react-router";
import type { Route } from "./+types/protected";
import { AppShell } from "~/components/AppShell";
import { requireCurrentUser } from "~/features/auth/session";
import { useSignOut } from "~/features/auth/useSignOut";

// The session cookie is HttpOnly and only the browser holds it: check it on the client.
export async function clientLoader() {
  return { user: await requireCurrentUser() };
}
clientLoader.hydrate = true as const;

export function HydrateFallback() {
  return <p className="p-8 text-sm text-gray-500 dark:text-gray-400">Loading…</p>;
}

export default function ProtectedLayout({ loaderData }: Route.ComponentProps) {
  const { user } = loaderData;
  const { signOut, failed } = useSignOut();
  return (
    <AppShell userName={`${user.firstName} ${user.lastName}`} onSignOut={signOut} signOutFailed={failed}>
      <Outlet />
    </AppShell>
  );
}
