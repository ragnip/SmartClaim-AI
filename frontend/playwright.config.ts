import { defineConfig, devices } from "@playwright/test";

/**
 * Assumes the full stack is already running (`docker compose up` from the repo root, or
 * `npm run dev` here plus the backend services) - Playwright does NOT start the backend for you,
 * only the frontend's own dev server can reasonably be auto-started, and these tests need
 * api-gateway + user-service + claim-service + Postgres to be reachable too.
 */
export default defineConfig({
  testDir: "./e2e",
  fullyParallel: true,
  retries: process.env.CI ? 1 : 0,
  reporter: "list",
  use: {
    baseURL: process.env.E2E_BASE_URL ?? "http://localhost:3000",
    trace: "retain-on-failure",
  },
  projects: [
    {
      name: "chromium",
      use: { ...devices["Desktop Chrome"] },
    },
  ],
});
