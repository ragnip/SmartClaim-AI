import { Card } from "@/components/Card";
import { RiskBadge } from "@/components/StatusBadge";
import type { AiRecommendationResponse, FraudScoreResponse } from "@/lib/types";

export function AiReviewCard({
  recommendation,
  fraudScore,
}: {
  recommendation: AiRecommendationResponse | null;
  fraudScore: FraudScoreResponse | null;
}) {
  if (!recommendation) {
    return (
      <Card>
        <h3 className="mb-2 font-medium text-slate-900 dark:text-slate-50">AI review</h3>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          No AI analysis yet - it runs automatically once all required documents are uploaded.
        </p>
      </Card>
    );
  }

  return (
    <Card>
      <div className="mb-3 flex items-center justify-between">
        <h3 className="font-medium text-slate-900 dark:text-slate-50">AI review</h3>
        {fraudScore && <RiskBadge level={fraudScore.riskLevel} />}
      </div>

      <p className="text-sm text-slate-700 dark:text-slate-300">{recommendation.claimSummary}</p>

      <dl className="mt-4 grid grid-cols-2 gap-4 text-sm">
        <div>
          <dt className="text-slate-500 dark:text-slate-400">AI classification</dt>
          <dd className="font-medium text-slate-900 dark:text-slate-100">{recommendation.claimCategory}</dd>
        </div>
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Recommended action</dt>
          <dd className="font-medium text-slate-900 dark:text-slate-100">
            {recommendation.recommendedAction.replaceAll("_", " ")}
          </dd>
        </div>
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Fraud risk score</dt>
          <dd className="font-medium text-slate-900 dark:text-slate-100">
            {(recommendation.fraudRiskScore * 100).toFixed(0)}%
          </dd>
        </div>
        <div>
          <dt className="text-slate-500 dark:text-slate-400">Confidence</dt>
          <dd className="font-medium text-slate-900 dark:text-slate-100">
            {(recommendation.confidenceScore * 100).toFixed(0)}%
          </dd>
        </div>
      </dl>

      {recommendation.missingDocuments.length > 0 && (
        <div className="mt-4">
          <dt className="text-sm text-slate-500 dark:text-slate-400">Missing documents</dt>
          <dd className="mt-1 text-sm text-amber-700 dark:text-amber-400">
            {recommendation.missingDocuments.join(", ").replaceAll("_", " ")}
          </dd>
        </div>
      )}

      <div className="mt-4">
        <dt className="text-sm text-slate-500 dark:text-slate-400">Fraud risk reasoning</dt>
        <dd className="mt-1 text-sm text-slate-700 dark:text-slate-300">{recommendation.fraudRiskReason}</dd>
      </div>

      <p className="mt-4 text-xs text-slate-400 dark:text-slate-500">
        {recommendation.modelProvider} / {recommendation.modelName}
      </p>
    </Card>
  );
}
