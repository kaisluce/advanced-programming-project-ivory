import type { Route } from "./+types/login.verify";
import { VerifyPage } from "~/features/auth/VerifyPage";

export function meta({}: Route.MetaArgs) {
  return [
    { title: "Signing in · Supply Chain Command Center" },
    // The page is opened from an e-mail link: never send its address to another site.
    { name: "referrer", content: "no-referrer" },
  ];
}

export default function LoginVerify() {
  return <VerifyPage />;
}
