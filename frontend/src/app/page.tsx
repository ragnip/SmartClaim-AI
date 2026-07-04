"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { homePathForRole } from "@/lib/auth";
import { useAuth } from "@/lib/AuthContext";

export default function RootPage() {
  const { user, isLoading } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (isLoading) return;
    router.replace(user ? homePathForRole(user.roles) : "/login");
  }, [isLoading, user, router]);

  return (
    <div className="flex min-h-screen items-center justify-center text-sm text-slate-500 dark:text-slate-400">
      Loading...
    </div>
  );
}
