import type { ClaimStatus } from "@/lib/types";

const STATUS_STYLES: Record<ClaimStatus, string> = {
  SUBMITTED: "bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200",
  DOCUMENTS_PENDING: "bg-amber-100 text-amber-800 dark:bg-amber-900 dark:text-amber-200",
  VALIDATED: "bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200",
  PENDING_AI_REVIEW: "bg-purple-100 text-purple-800 dark:bg-purple-900 dark:text-purple-200",
  PENDING_ANALYST_REVIEW: "bg-indigo-100 text-indigo-800 dark:bg-indigo-900 dark:text-indigo-200",
  APPROVED: "bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200",
  REJECTED: "bg-red-100 text-red-800 dark:bg-red-900 dark:text-red-200",
  INFO_REQUESTED: "bg-orange-100 text-orange-800 dark:bg-orange-900 dark:text-orange-200",
};

export function StatusBadge({ status }: { status: ClaimStatus }) {
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[status]}`}>
      {status.replaceAll("_", " ")}
    </span>
  );
}

const RISK_STYLES: Record<"LOW" | "MEDIUM" | "HIGH", string> = {
  LOW: "bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200",
  MEDIUM: "bg-amber-100 text-amber-800 dark:bg-amber-900 dark:text-amber-200",
  HIGH: "bg-red-100 text-red-800 dark:bg-red-900 dark:text-red-200",
};

export function RiskBadge({ level }: { level: "LOW" | "MEDIUM" | "HIGH" }) {
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-medium ${RISK_STYLES[level]}`}>
      {level} RISK
    </span>
  );
}
