import type { Route } from "./+types/reset-password";
import { resetPassword } from "~/features/auth/api";
import { SetPasswordPage } from "~/features/auth/SetPasswordPage";

export function meta({}: Route.MetaArgs) {
  return [
    { title: "New password · Supply Chain Command Center" },
    // The page is opened from an e-mail link: never send its address to another site.
    { name: "referrer", content: "no-referrer" },
  ];
}

export default function ResetPassword() {
  return <SetPasswordPage title="Choose a new password" submitLabel="Save the password" save={resetPassword} />;
}
