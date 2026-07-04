import { Card } from "@/components/Card";
import { StatusBadge } from "@/components/StatusBadge";
import { formatCurrency, formatDate } from "@/lib/format";
import type { ClaimResponse } from "@/lib/types";

export function ClaimInfoCard({ claim }: { claim: ClaimResponse }) {
  return (
    <Card>
      <div className="flex items-start justify-between">
        <div>
          <h2 className="text-lg font-semibold text-slate-900 dark:text-slate-50">{claim.claimNumber}</h2>
          <p className="text-sm text-slate-500 dark:text-slate-400">{claim.categoryName}</p>
        </div>
        <StatusBadge status={claim.status} />
      </div>

      <dl className="mt-4 grid grid-cols-2 gap-4 text-sm">
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Policy number</dt>
          <dd className="font-medium text-slate-900 dark:text-slate-100">{claim.policyNumber}</dd>
        </div>
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Claim amount</dt>
          <dd className="font-medium text-slate-900 dark:text-slate-100">{formatCurrency(claim.claimAmount)}</dd>
        </div>
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Submitted</dt>
          <dd className="font-medium text-slate-900 dark:text-slate-100">{formatDate(claim.createdAt)}</dd>
        </div>
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Last updated</dt>
          <dd className="font-medium text-slate-900 dark:text-slate-100">{formatDate(claim.updatedAt)}</dd>
        </div>
      </dl>

      <div className="mt-4">
        <dt className="text-sm text-slate-500 dark:text-slate-400">Description</dt>
        <dd className="mt-1 text-sm text-slate-700 dark:text-slate-300">{claim.description}</dd>
      </div>
    </Card>
  );
}
