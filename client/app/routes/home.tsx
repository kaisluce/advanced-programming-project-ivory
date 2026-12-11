import type { Route } from "./+types/home";

export function meta({}: Route.MetaArgs) {
  return [
    { title: "Supply Chain Command Center" },
    { name: "description", content: "Supply Chain Command Center" },
  ];
}

export default function Home() {
  return (
    <main className="flex min-h-screen items-center justify-center">
      <h1 className="text-2xl font-semibold">Supply Chain Command Center</h1>
    </main>
  );
}
