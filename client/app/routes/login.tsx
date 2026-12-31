import type { Route } from "./+types/login";
import { LoginPage } from "~/features/auth/LoginPage";

export function meta({}: Route.MetaArgs) {
  return [{ title: "Sign in · Supply Chain Command Center" }];
}

export default function Login() {
  return <LoginPage />;
}
