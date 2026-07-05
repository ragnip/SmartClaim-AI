import { expect, test } from "@playwright/test";

/**
 * Exercises the full customer happy path against a live stack: register (creates a brand-new
 * user, so this test needs no pre-seeded backend data) -> land on the customer dashboard ->
 * submit a claim -> see it on the claim detail page. Requires api-gateway, user-service,
 * claim-service, and Postgres to actually be running (see docker compose up).
 */
test("a new customer can register and submit a claim", async ({ page }) => {
  const uniqueEmail = `e2e-${Date.now()}@example.com`;

  await page.goto("/register");
  await page.getByLabel("Full name").fill("E2E Test Customer");
  await page.getByLabel("Email").fill(uniqueEmail);
  await page.getByLabel("Password").fill("password123");
  await page.getByRole("button", { name: "Create account" }).click();

  await expect(page).toHaveURL(/\/customer$/);
  await expect(page.getByRole("heading", { name: "My claims" })).toBeVisible();
  await expect(page.getByText("You haven't submitted any claims yet.")).toBeVisible();

  await page.getByRole("link", { name: "Submit a claim" }).first().click();
  await expect(page).toHaveURL(/\/customer\/claims\/new$/);

  await page.getByLabel("Policy number").fill("POL-E2E-001");
  await page.getByLabel("Description").fill("Rear-ended at a red light, bumper damage.");
  await page.getByLabel("Claim amount (USD)").fill("1500");
  await page.getByRole("button", { name: "Submit claim" }).click();

  await expect(page).toHaveURL(/\/customer\/claims\/[0-9a-f-]+$/);
  await expect(page.getByText("SUBMITTED")).toBeVisible();
  await expect(page.getByText("Rear-ended at a red light, bumper damage.")).toBeVisible();
});
