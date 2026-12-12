import type { Route } from "./+types/home";
import { useCurrentUser } from "~/features/auth/session";

export function meta({}: Route.MetaArgs) {
  return [
    { title: "Supply Chain Command Center" },
    { name: "description", content: "Supply Chain Command Center" },
  ];
}

export default function Home() {
  const user = useCurrentUser();
  return (
    <section>
      <h1 className="text-2xl font-semibold">Welcome, {user.firstName}</h1>
      <p className="mt-2 text-sm text-gray-600 dark:text-gray-400">The application's screens will appear here.</p>
    </section>
  );
}
