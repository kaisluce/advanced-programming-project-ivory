import { config } from "dotenv";
import { defineConfig } from "prisma/config";

// Mêmes variables que docker compose et Spring Boot (voir .env.example).
config({ quiet: true });

const {
  POSTGRES_HOST = "localhost",
  POSTGRES_PORT = "5432",
  POSTGRES_DB = "supplychain",
  POSTGRES_USER = "supplychain",
  POSTGRES_PASSWORD = "supplychain",
} = process.env;

const databaseUrl =
  process.env.DATABASE_URL ??
  `postgresql://${encodeURIComponent(POSTGRES_USER)}:${encodeURIComponent(POSTGRES_PASSWORD)}` +
    `@${POSTGRES_HOST}:${POSTGRES_PORT}/${POSTGRES_DB}?schema=public`;

export default defineConfig({
  schema: "prisma/schema.prisma",
  migrations: {
    path: "prisma/migrations",
  },
  datasource: {
    url: databaseUrl,
  },
});
