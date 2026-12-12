import { reactRouter } from "@react-router/dev/vite";
import tailwindcss from "@tailwindcss/vite";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [tailwindcss(), reactRouter()],
  resolve: {
    tsconfigPaths: true,
  },
  server: {
    // In development the API is reached through the same origin as the pages, so the
    // session cookie (SameSite=Strict) and the CSRF cookie work without CORS.
    // In production, the reverse proxy does the same (deployment diagram).
    proxy: {
      "/api": "http://localhost:8080",
    },
  },
});
