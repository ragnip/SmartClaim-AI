"use client";

import { useState } from "react";
import { Button } from "@/components/Button";
import { Card } from "@/components/Card";
import { TextAreaField } from "@/components/FormField";
import { ApiRequestError, api } from "@/lib/api";
import type { ClaimResponse } from "@/lib/types";

type Decision = "APPROVED" | "REJECTED" | "INFO_REQUESTED";

export function AnalystActions({ claim, onChanged }: { claim: ClaimResponse; onChanged: () => void }) {
  const [reason, setReason] = useState("");
  const [requestMessage, setRequestMessage] = useState("");
  const [busyAction, setBusyAction] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const isTerminal = claim.status === "APPROVED" || claim.status === "REJECTED";

  async function runAction(actionKey: string, action: () => Promise<void>) {
    setError(null);
    setNotice(null);
    setBusyAction(actionKey);
    try {
      await action();
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : "That action failed. Please try again.");
    } finally {
      setBusyAction(null);
    }
  }

  function decide(decision: Decision) {
    return runAction(decision, async () => {
      await api.patch(`/api/claims/${claim.id}/decision`, { decision, reason: reason || undefined });
      onChanged();
    });
  }

  function retriggerAiReview() {
    return runAction("retrigger", async () => {
      await api.post(`/api/claims/${claim.id}/ai-review/retrigger`);
      onChanged();
    });
  }

  function requestDocuments() {
    return runAction("request-docs", async () => {
      await api.post("/api/notifications/request-documents", {
        claimId: claim.id,
        recipientUserId: claim.customerId,
        message: requestMessage,
      });
      setNotice("Request sent to the customer.");
      setRequestMessage("");
    });
  }

  return (
    <Card>
      <h3 className="mb-4 font-medium text-slate-900 dark:text-slate-50">Analyst actions</h3>

      {!isTerminal && (
        <div className="space-y-3">
          <TextAreaField
            label="Decision reason (optional)"
            rows={2}
            value={reason}
            onChange={(e) => setReason(e.target.value)}
          />
          <div className="flex flex-wrap gap-2">
            <Button onClick={() => decide("APPROVED")} disabled={busyAction !== null}>
              {busyAction === "APPROVED" ? "Approving..." : "Approve"}
            </Button>
            <Button variant="danger" onClick={() => decide("REJECTED")} disabled={busyAction !== null}>
              {busyAction === "REJECTED" ? "Rejecting..." : "Reject"}
            </Button>
            <Button variant="secondary" onClick={() => decide("INFO_REQUESTED")} disabled={busyAction !== null}>
              {busyAction === "INFO_REQUESTED" ? "Saving..." : "Request more info"}
            </Button>
            <Button variant="ghost" onClick={retriggerAiReview} disabled={busyAction !== null}>
              {busyAction === "retrigger" ? "Re-triggering..." : "Re-trigger AI review"}
            </Button>
          </div>
        </div>
      )}

      {isTerminal && (
        <p className="text-sm text-slate-500 dark:text-slate-400">
          This claim is {claim.status.toLowerCase()} and can no longer be changed.
        </p>
      )}

      <div className="mt-6 border-t border-slate-100 pt-4 dark:border-slate-800">
        <TextAreaField
          label="Request missing documents from the customer"
          rows={2}
          value={requestMessage}
          onChange={(e) => setRequestMessage(e.target.value)}
          placeholder="e.g. Please upload the police report for this claim."
        />
        <Button
          variant="secondary"
          className="mt-2"
          onClick={requestDocuments}
          disabled={busyAction !== null || !requestMessage.trim()}
        >
          {busyAction === "request-docs" ? "Sending..." : "Send request"}
        </Button>
      </div>

      {notice && <p className="mt-3 text-sm text-green-600 dark:text-green-400">{notice}</p>}
      {error && <p className="mt-3 text-sm text-red-600 dark:text-red-400">{error}</p>}
    </Card>
  );
}
