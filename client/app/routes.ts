import { type RouteConfig, index, layout, route } from "@react-router/dev/routes";

export default [
  // Sign-in (ADR 0001): open to everyone.
  route("login", "routes/login.tsx"),
  route("login/check-email", "routes/login.check-email.tsx"),
  route("login/verify", "routes/login.verify.tsx"),

  // Links sent by e-mail to choose a password (ADR 0002): open to everyone.
  route("activate", "routes/activate.tsx"),
  route("reset-password", "routes/reset-password.tsx"),

  // Every page below needs a signed-in user.
  layout("routes/protected.tsx", [
    index("routes/home.tsx"),
    route("account/password", "routes/account.password.tsx"),
  ]),
] satisfies RouteConfig;
