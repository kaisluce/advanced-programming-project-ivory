import type { Route } from "./+types/login.check-email";
import { CheckEmailPage } from "~/features/auth/CheckEmailPage";

export function meta({}: Route.MetaArgs) {
  return [{ title: "Check your e-mail · Supply Chain Command Center" }];
}

export default function LoginCheckEmail() {
  return <CheckEmailPage />;
}
