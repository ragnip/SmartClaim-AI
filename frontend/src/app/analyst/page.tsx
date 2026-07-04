"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Card } from "@/components/Card";
import { SelectField } from "@/components/FormField";
import { StatusBadge } from "@/components/StatusBadge";
import { api } from "@/lib/api";
import { formatCurrency, formatDate } from "@/lib/format";
import type { ClaimResponse, ClaimStatus } from "@/lib/types";

const STATUS_FILTERS: { value: ClaimStatus | ""; label: string }[] = [
  { value: "PENDING_ANALYST_REVIEW", label: "Pending analyst review" },
  { value: "PENDING_AI_REVIEW", label: "Pending AI review" },
  { value: "VALIDATED", label: "Validated" },
  { value: "DOCUMENTS_PENDING", label: "Documents pending" },
  { value: "INFO_REQUESTED", label: "Info requested" },
  { value: "APPROVED", label: "Approved" },
  { value: "REJECTED", label: "Rejected" },
  { value: "", label: "All claims" },
];

export default function AnalystQueuePage() {
  const [status, setStatus] = useState<ClaimStatus | "">("PENDING_ANALYST_REVIEW");
  const [claims, setClaims] = useState<ClaimResponse[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setClaims(null);
    const query = status ? `?status=${status}` : "";
    api
      .get<ClaimResponse[]>(`/api/claims${query}`)
      .then(setClaims)
      .catch(() => setError("Could not load the claims queue."));
  }, [status]);

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold text-slate-900 dark:text-slate-50">Claims queue</h1>
        <div className="w-64">
          <SelectField label="" value={status} onChange={(e) => setStatus(e.target.value as ClaimStatus | "")}>
            {STATUS_FILTERS.map((filter) => (
              <option key={filter.value} value={filter.value}>
                {filter.label}
              </option>
            ))}
          </SelectField>
        </div>
      </div>

      {error && <p className="text-sm text-red-600 dark:text-red-400">{error}</p>}

      {claims && claims.length === 0 && (
        <Card>
          <p className="text-sm text-slate-500 dark:text-slate-400">No claims match this filter.</p>
        </Card>
      )}

      {claims && claims.length > 0 && (
        <Card className="overflow-x-auto p-0">
          <table className="w-full text-sm">
            <thead className="border-b border-slate-200 text-left text-slate-500 dark:border-slate-700 dark:text-slate-400">
              <tr>
                <th className="px-4 py-3 font-medium">Claim #</th>
                <th className="px-4 py-3 font-medium">Category</th>
                <th className="px-4 py-3 font-medium">Amount</th>
                <th className="px-4 py-3 font-medium">Status</th>
                <th className="px-4 py-3 font-medium">Submitted</th>
              </tr>
            </thead>
            <tbody>
              {claims.map((claim) => (
                <tr
                  key={claim.id}
                  className="border-b border-slate-100 last:border-0 hover:bg-slate-50 dark:border-slate-800 dark:hover:bg-slate-800/50"
                >
                  <td className="px-4 py-3">
                    <Link href={`/analyst/claims/${claim.id}`} className="font-medium text-slate-900 hover:underline dark:text-slate-100">
                      {claim.claimNumber}
                    </Link>
                  </td>
                  <td className="px-4 py-3 text-slate-600 dark:text-slate-300">{claim.categoryName}</td>
                  <td className="px-4 py-3 text-slate-600 dark:text-slate-300">{formatCurrency(claim.claimAmount)}</td>
                  <td className="px-4 py-3">
                    <StatusBadge status={claim.status} />
                  </td>
                  <td className="px-4 py-3 text-slate-500 dark:text-slate-400">{formatDate(claim.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}
    </div>
  );
}
