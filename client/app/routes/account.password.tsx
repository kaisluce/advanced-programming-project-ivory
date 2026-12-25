import type { Route } from "./+types/account.password";
import { ChangePasswordPage } from "~/features/auth/ChangePasswordPage";

export function meta({}: Route.MetaArgs) {
  return [{ title: "Change your password · Supply Chain Command Center" }];
}

export default function AccountPassword() {
  return <ChangePasswordPage />;
}
