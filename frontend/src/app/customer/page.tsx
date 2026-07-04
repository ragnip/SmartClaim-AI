"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Button } from "@/components/Button";
import { Card } from "@/components/Card";
import { StatusBadge } from "@/components/StatusBadge";
import { api } from "@/lib/api";
import { formatCurrency, formatDate } from "@/lib/format";
import type { ClaimResponse } from "@/lib/types";

export default function CustomerClaimsPage() {
  const [claims, setClaims] = useState<ClaimResponse[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<ClaimResponse[]>("/api/claims/mine")
      .then(setClaims)
      .catch(() => setError("Could not load your claims."));
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold text-slate-900 dark:text-slate-50">My claims</h1>
        <Link href="/customer/claims/new">
          <Button>Submit a claim</Button>
        </Link>
      </div>

      {error && <p className="text-sm text-red-600 dark:text-red-400">{error}</p>}

      {claims && claims.length === 0 && (
        <Card>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            You haven&apos;t submitted any claims yet.{" "}
            <Link href="/customer/claims/new" className="font-medium text-slate-900 hover:underline dark:text-slate-100">
              Submit your first claim
            </Link>
            .
          </p>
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
                    <Link href={`/customer/claims/${claim.id}`} className="font-medium text-slate-900 hover:underline dark:text-slate-100">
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
