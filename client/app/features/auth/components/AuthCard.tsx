import type { ReactNode } from "react";

/** Centered card used by the sign-in pages. */
export function AuthCard({ title, children }: { title: string; children: ReactNode }) {
  return (
    <main className="flex min-h-screen items-center justify-center px-4 py-12">
      <div className="w-full max-w-sm">
        <p className="mb-6 text-center text-sm font-medium text-gray-500 dark:text-gray-400">
          Supply Chain Command Center
        </p>
        <section className="rounded-xl border border-gray-200 bg-white p-8 shadow-sm dark:border-gray-800 dark:bg-gray-900">
          <h1 className="mb-6 text-xl font-semibold text-gray-900 dark:text-gray-100">{title}</h1>
          <div className="space-y-4 text-sm text-gray-700 dark:text-gray-300">{children}</div>
        </section>
      </div>
    </main>
  );
}
