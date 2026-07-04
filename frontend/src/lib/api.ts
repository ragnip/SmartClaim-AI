import { getStoredToken } from "./auth";
import type { ApiResponse } from "./types";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080";

export class ApiRequestError extends Error {
  constructor(
    message: string,
    public status: number,
    public code?: string
  ) {
    super(message);
    this.name = "ApiRequestError";
  }
}

interface RequestOptions {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
  /** Skips attaching the Authorization header - only needed for /api/auth/register|login. */
  skipAuth?: boolean;
}

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const headers: Record<string, string> = { "Content-Type": "application/json" };

  if (!options.skipAuth) {
    const token = getStoredToken();
    if (token) {
      headers["Authorization"] = `Bearer ${token}`;
    }
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: options.method ?? "GET",
    headers,
    body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
  });

  const envelope = (await response.json().catch(() => null)) as ApiResponse<T> | null;

  if (!response.ok || !envelope || !envelope.success) {
    const message = envelope?.error?.message ?? `Request to ${path} failed with status ${response.status}`;
    throw new ApiRequestError(message, response.status, envelope?.error?.code);
  }

  return envelope.data as T;
}

/** Multipart upload (document upload) needs its own path since it must NOT set Content-Type: application/json. */
async function upload<T>(path: string, formData: FormData): Promise<T> {
  const headers: Record<string, string> = {};
  const token = getStoredToken();
  if (token) {
    headers["Authorization"] = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: "POST",
    headers,
    body: formData,
  });

  const envelope = (await response.json().catch(() => null)) as ApiResponse<T> | null;

  if (!response.ok || !envelope || !envelope.success) {
    const message = envelope?.error?.message ?? `Upload to ${path} failed with status ${response.status}`;
    throw new ApiRequestError(message, response.status, envelope?.error?.code);
  }

  return envelope.data as T;
}

export const api = {
  get: <T>(path: string) => request<T>(path),
  post: <T>(path: string, body?: unknown, options?: Omit<RequestOptions, "method" | "body">) =>
    request<T>(path, { ...options, method: "POST", body }),
  put: <T>(path: string, body?: unknown) => request<T>(path, { method: "PUT", body }),
  patch: <T>(path: string, body?: unknown) => request<T>(path, { method: "PATCH", body }),
  upload: <T>(path: string, formData: FormData) => upload<T>(path, formData),
};
