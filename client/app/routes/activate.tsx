import type { Route } from "./+types/activate";
import { activateAccount } from "~/features/auth/api";
import { SetPasswordPage } from "~/features/auth/SetPasswordPage";

export function meta({}: Route.MetaArgs) {
  return [
    { title: "Activate your account · Supply Chain Command Center" },
    // The page is opened from an e-mail link: never send its address to another site.
    { name: "referrer", content: "no-referrer" },
  ];
}

export default function Activate() {
  return <SetPasswordPage title="Activate your account" submitLabel="Activate my account" save={activateAccount} />;
}
