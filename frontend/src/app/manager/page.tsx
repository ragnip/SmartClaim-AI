"use client";

import { useEffect, useState } from "react";
import { Card, StatTile } from "@/components/Card";
import { api } from "@/lib/api";
import type { ManagerDashboardSummaryResponse } from "@/lib/types";

function Breakdown({ title, entries }: { title: string; entries: [string, number][] }) {
  const max = Math.max(1, ...entries.map(([, count]) => count));
  return (
    <Card>
      <h3 className="mb-4 font-medium text-slate-900 dark:text-slate-50">{title}</h3>
      {entries.length === 0 ? (
        <p className="text-sm text-slate-500 dark:text-slate-400">No data yet.</p>
      ) : (
        <ul className="space-y-3">
          {entries.map(([label, count]) => (
            <li key={label}>
              <div className="mb-1 flex items-center justify-between text-sm">
                <span className="text-slate-700 dark:text-slate-300">{label.replaceAll("_", " ")}</span>
                <span className="font-medium text-slate-900 dark:text-slate-100">{count}</span>
              </div>
              <div className="h-2 rounded-full bg-slate-100 dark:bg-slate-800">
                <div
                  className="h-2 rounded-full bg-slate-700 dark:bg-slate-300"
                  style={{ width: `${(count / max) * 100}%` }}
                />
              </div>
            </li>
          ))}
        </ul>
      )}
    </Card>
  );
}

export default function ManagerDashboardPage() {
  const [summary, setSummary] = useState<ManagerDashboardSummaryResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<ManagerDashboardSummaryResponse>("/api/dashboard/manager/summary")
      .then(setSummary)
      .catch(() => setError("Could not load the dashboard summary."));
  }, []);

  if (error) {
    return <p className="text-sm text-red-600 dark:text-red-400">{error}</p>;
  }

  if (!summary) {
    return <p className="text-sm text-slate-500 dark:text-slate-400">Loading...</p>;
  }

  const approved = summary.claimsByStatus["APPROVED"] ?? 0;
  const rejected = summary.claimsByStatus["REJECTED"] ?? 0;
  const pending = summary.totalClaims - approved - rejected;

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-semibold text-slate-900 dark:text-slate-50">Manager dashboard</h1>

      <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
        <StatTile label="Total claims" value={summary.totalClaims} />
        <StatTile label="Pending" value={pending} />
        <StatTile label="Approved" value={approved} />
        <StatTile label="Rejected" value={rejected} />
      </div>

      <StatTile label="Avg. processing time (hours)" value={summary.avgProcessingTimeHours.toFixed(1)} />

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <Breakdown title="Claims by status" entries={Object.entries(summary.claimsByStatus).filter(([, count]) => count > 0)} />
        <Breakdown title="Analyst workload (open claims)" entries={Object.entries(summary.analystWorkload)} />
      </div>

      <Card>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Fraud-risk trends aren&apos;t shown here yet - that data lives in ai-review-service and
          isn&apos;t denormalized into claim-service&apos;s dashboard query. See docs/kafka-events.md.
        </p>
      </Card>
    </div>
  );
}
