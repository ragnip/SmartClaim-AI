"use client";

import { FormEvent, useEffect, useState } from "react";
import { Button } from "@/components/Button";
import { Card } from "@/components/Card";
import { TextField } from "@/components/FormField";
import { ApiRequestError, api } from "@/lib/api";
import type { ReviewRuleResponse } from "@/lib/types";

function RuleForm({
  initial,
  onSaved,
  submitLabel,
}: {
  initial?: ReviewRuleResponse;
  onSaved: (rule: ReviewRuleResponse) => void;
  submitLabel: string;
}) {
  const [ruleName, setRuleName] = useState(initial?.ruleName ?? "");
  const [conditionExpr, setConditionExpr] = useState(initial?.conditionExpr ?? "");
  const [fallbackAction, setFallbackAction] = useState(initial?.fallbackAction ?? "");
  const [active, setActive] = useState(initial?.active ?? true);
  const [error, setError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setIsSubmitting(true);
    try {
      const payload = { ruleName, conditionExpr, fallbackAction, active };
      const saved = initial
        ? await api.put<ReviewRuleResponse>(`/api/review-rules/${initial.id}`, payload)
        : await api.post<ReviewRuleResponse>("/api/review-rules", payload);
      onSaved(saved);
      if (!initial) {
        setRuleName("");
        setConditionExpr("");
        setFallbackAction("");
        setActive(true);
      }
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : "Could not save this rule.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-3">
      <TextField label="Rule name" required value={ruleName} onChange={(e) => setRuleName(e.target.value)} />
      <TextField
        label="Condition (descriptive - not evaluated as code)"
        required
        value={conditionExpr}
        onChange={(e) => setConditionExpr(e.target.value)}
        placeholder="confidenceScore < 0.65"
      />
      <TextField
        label="Fallback action"
        required
        value={fallbackAction}
        onChange={(e) => setFallbackAction(e.target.value)}
        placeholder="ROUTE_TO_MANUAL_REVIEW"
      />
      <label className="flex items-center gap-2 text-sm text-slate-700 dark:text-slate-300">
        <input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} />
        Active
      </label>
      {error && <p className="text-sm text-red-600 dark:text-red-400">{error}</p>}
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? "Saving..." : submitLabel}
      </Button>
    </form>
  );
}

export default function AdminReviewRulesPage() {
  const [rules, setRules] = useState<ReviewRuleResponse[] | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<ReviewRuleResponse[]>("/api/review-rules")
      .then(setRules)
      .catch(() => setError("Could not load review rules."));
  }, []);

  function upsert(rule: ReviewRuleResponse) {
    setRules((prev) => {
      if (!prev) return [rule];
      const exists = prev.some((r) => r.id === rule.id);
      return exists ? prev.map((r) => (r.id === rule.id ? rule : r)) : [...prev, rule];
    });
    setEditingId(null);
  }

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-semibold text-slate-900 dark:text-slate-50">AI review fallback rules</h1>
      <p className="text-sm text-slate-500 dark:text-slate-400">
        Applied by ai-review-service when the AI&apos;s confidence score falls below
        smartclaim.ai.confidence-threshold (see docs/ai-workflow.md).
      </p>
      {error && <p className="text-sm text-red-600 dark:text-red-400">{error}</p>}

      <Card>
        <h3 className="mb-4 font-medium text-slate-900 dark:text-slate-50">Add a rule</h3>
        <RuleForm onSaved={upsert} submitLabel="Create rule" />
      </Card>

      {rules?.map((rule) => (
        <Card key={rule.id}>
          {editingId === rule.id ? (
            <RuleForm initial={rule} onSaved={upsert} submitLabel="Save changes" />
          ) : (
            <div className="flex items-start justify-between">
              <div>
                <p className="font-medium text-slate-900 dark:text-slate-100">
                  {rule.ruleName} {!rule.active && <span className="text-xs text-slate-400">(inactive)</span>}
                </p>
                <p className="text-sm text-slate-500 dark:text-slate-400">{rule.conditionExpr}</p>
                <p className="text-sm text-slate-500 dark:text-slate-400">-&gt; {rule.fallbackAction}</p>
              </div>
              <Button variant="secondary" onClick={() => setEditingId(rule.id)}>
                Edit
              </Button>
            </div>
          )}
        </Card>
      ))}
    </div>
  );
}
