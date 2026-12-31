import type { ReactNode } from "react";
import { Link } from "react-router";
import { Alert } from "./ui/Alert";
import { Button } from "./ui/Button";

interface AppShellProps {
  userName: string;
  onSignOut: () => void;
  signOutFailed: boolean;
  children: ReactNode;
}

/** Frame of every page reserved to signed-in users. */
export function AppShell({ userName, onSignOut, signOutFailed, children }: AppShellProps) {
  return (
    <div className="min-h-screen text-gray-900 dark:text-gray-100">
      <header className="border-b border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-4 py-3">
          <span className="font-semibold">Supply Chain Command Center</span>
          <div className="flex items-center gap-3">
            <span className="text-sm text-gray-600 dark:text-gray-400">{userName}</span>
            <Link to="/account/password" className="text-sm text-blue-600 hover:underline dark:text-blue-400">
              Change password
            </Link>
            <Button type="button" variant="secondary" onClick={onSignOut}>
              Sign out
            </Button>
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-8">
        {signOutFailed && (
          <div className="mb-6">
            <Alert tone="error">Sign-out failed. Check your connection and try again.</Alert>
          </div>
        )}
        {children}
      </main>
    </div>
  );
}
