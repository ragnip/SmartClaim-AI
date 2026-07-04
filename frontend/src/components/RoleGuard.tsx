"use client";

import { useRouter } from "next/navigation";
import { ReactNode, useEffect } from "react";
import { homePathForRole } from "@/lib/auth";
import { useAuth } from "@/lib/AuthContext";
import type { Role } from "@/lib/types";

/** Wraps a role-specific section (e.g. /manager/*): redirects to /login if unauthenticated, or to
 * the caller's own dashboard if authenticated but not permitted here. */
export function RoleGuard({ allow, children }: { allow: Role[]; children: ReactNode }) {
  const { user, isLoading } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (isLoading) return;
    if (!user) {
      router.replace("/login");
      return;
    }
    if (!user.roles.some((role) => allow.includes(role))) {
      router.replace(homePathForRole(user.roles));
    }
  }, [isLoading, user, allow, router]);

  if (isLoading || !user || !user.roles.some((role) => allow.includes(role))) {
    return (
      <div className="flex min-h-screen items-center justify-center text-sm text-slate-500 dark:text-slate-400">
        Loading...
      </div>
    );
  }

  return <>{children}</>;
}
