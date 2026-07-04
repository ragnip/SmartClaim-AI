import { Card } from "@/components/Card";
import { formatDate } from "@/lib/format";
import type { ClaimStatusHistoryResponse } from "@/lib/types";

export function StatusTimeline({ history }: { history: ClaimStatusHistoryResponse[] }) {
  return (
    <Card>
      <h3 className="mb-4 font-medium text-slate-900 dark:text-slate-50">Audit timeline</h3>
      <ol className="space-y-4 border-l border-slate-200 pl-4 dark:border-slate-700">
        {history.map((entry, index) => (
          <li key={index} className="relative">
            <span className="absolute -left-[21px] top-1 h-2.5 w-2.5 rounded-full bg-slate-400 dark:bg-slate-500" />
            <p className="text-sm font-medium text-slate-900 dark:text-slate-100">
              {entry.previousStatus ? `${entry.previousStatus.replaceAll("_", " ")} -> ` : ""}
              {entry.newStatus.replaceAll("_", " ")}
            </p>
            {entry.reason && <p className="text-sm text-slate-600 dark:text-slate-300">{entry.reason}</p>}
            <p className="text-xs text-slate-400 dark:text-slate-500">{formatDate(entry.createdAt)}</p>
          </li>
        ))}
      </ol>
    </Card>
  );
}
