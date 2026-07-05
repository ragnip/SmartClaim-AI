import { expect, test } from "@playwright/test";

// Frontend-only: no backend calls happen before the redirect, since RoleGuard checks the
// client-side auth state (empty localStorage -> no user) before rendering anything protected.
test.describe("route protection", () => {
  test("unauthenticated visitor to a protected dashboard is redirected to login", async ({ page }) => {
    await page.goto("/admin");
    await expect(page).toHaveURL(/\/login$/);
  });

  test("root path redirects to login when signed out", async ({ page }) => {
    await page.goto("/");
    await expect(page).toHaveURL(/\/login$/);
  });
});
