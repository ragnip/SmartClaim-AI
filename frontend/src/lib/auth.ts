import type { Role } from "./types";

const TOKEN_STORAGE_KEY = "smartclaim.token";

export interface DecodedUser {
  userId: string;
  email: string;
  roles: Role[];
  expiresAt: number;
}

/** Decodes the JWT payload client-side only to read claims for the UI - the backend is the
 * actual source of truth/enforcement for every authorization decision. */
export function decodeToken(token: string): DecodedUser | null {
  try {
    const payloadSegment = token.split(".")[1];
    const normalized = payloadSegment.replace(/-/g, "+").replace(/_/g, "/");
    const padded = normalized + "=".repeat((4 - (normalized.length % 4)) % 4);
    const json = decodeURIComponent(
      atob(padded)
        .split("")
        .map((c) => "%" + c.charCodeAt(0).toString(16).padStart(2, "0"))
        .join("")
    );
    const payload = JSON.parse(json) as { sub: string; email: string; roles: Role[]; exp: number };
    return { userId: payload.sub, email: payload.email, roles: payload.roles, expiresAt: payload.exp * 1000 };
  } catch {
    return null;
  }
}

export function isExpired(user: DecodedUser): boolean {
  return Date.now() >= user.expiresAt;
}

export function getStoredToken(): string | null {
  if (typeof window === "undefined") {
    return null;
  }
  return window.localStorage.getItem(TOKEN_STORAGE_KEY);
}

export function storeToken(token: string): void {
  window.localStorage.setItem(TOKEN_STORAGE_KEY, token);
}

export function clearToken(): void {
  window.localStorage.removeItem(TOKEN_STORAGE_KEY);
}

export function homePathForRole(roles: Role[]): string {
  if (roles.includes("ADMIN")) return "/admin";
  if (roles.includes("MANAGER")) return "/manager";
  if (roles.includes("CLAIMS_ANALYST")) return "/analyst";
  return "/customer";
}
