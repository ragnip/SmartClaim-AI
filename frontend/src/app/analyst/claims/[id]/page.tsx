"use client";

import { useParams } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { AiReviewCard } from "@/components/claims/AiReviewCard";
import { AnalystActions } from "@/components/claims/AnalystActions";
import { ClaimInfoCard } from "@/components/claims/ClaimInfoCard";
import { DocumentList } from "@/components/claims/DocumentList";
import { StatusTimeline } from "@/components/claims/StatusTimeline";
import { ApiRequestError, api } from "@/lib/api";
import type {
  AiRecommendationResponse,
  ClaimDetailResponse,
  ClaimDocumentResponse,
  FraudScoreResponse,
} from "@/lib/types";

/** Both AI endpoints 404 until ai-review-service has processed the claim - that's expected, not an error. */
async function fetchOrNull<T>(path: string): Promise<T | null> {
  try {
    return await api.get<T>(path);
  } catch (err) {
    if (err instanceof ApiRequestError && err.status === 404) return null;
    throw err;
  }
}

export default function AnalystClaimDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [detail, setDetail] = useState<ClaimDetailResponse | null>(null);
  const [documents, setDocuments] = useState<ClaimDocumentResponse[]>([]);
  const [recommendation, setRecommendation] = useState<AiRecommendationResponse | null>(null);
  const [fraudScore, setFraudScore] = useState<FraudScoreResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    api
      .get<ClaimDetailResponse>(`/api/claims/${id}`)
      .then(setDetail)
      .catch(() => setError("Could not load this claim."));
    api.get<ClaimDocumentResponse[]>(`/api/documents/claims/${id}`).then(setDocuments);
    fetchOrNull<AiRecommendationResponse>(`/api/ai-review/claims/${id}`).then(setRecommendation);
    fetchOrNull<FraudScoreResponse>(`/api/ai-review/claims/${id}/fraud-score`).then(setFraudScore);
  }, [id]);

  useEffect(() => {
    load();
  }, [load]);

  if (error) {
    return <p className="text-sm text-red-600 dark:text-red-400">{error}</p>;
  }

  if (!detail) {
    return <p className="text-sm text-slate-500 dark:text-slate-400">Loading...</p>;
  }

  return (
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
      <div className="space-y-6 lg:col-span-2">
        <ClaimInfoCard claim={detail.claim} />
        <AiReviewCard recommendation={recommendation} fraudScore={fraudScore} />
        <DocumentList documents={documents} />
      </div>
      <div className="space-y-6">
        <AnalystActions claim={detail.claim} onChanged={load} />
        <StatusTimeline history={detail.statusHistory} />
      </div>
    </div>
  );
}
