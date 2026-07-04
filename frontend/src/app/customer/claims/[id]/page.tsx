"use client";

import { useParams } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { ClaimInfoCard } from "@/components/claims/ClaimInfoCard";
import { DocumentList } from "@/components/claims/DocumentList";
import { DocumentUploadForm } from "@/components/claims/DocumentUploadForm";
import { StatusTimeline } from "@/components/claims/StatusTimeline";
import { api } from "@/lib/api";
import type { ClaimDetailResponse, ClaimDocumentResponse } from "@/lib/types";

export default function CustomerClaimDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [detail, setDetail] = useState<ClaimDetailResponse | null>(null);
  const [documents, setDocuments] = useState<ClaimDocumentResponse[]>([]);
  const [error, setError] = useState<string | null>(null);

  const loadDocuments = useCallback(() => {
    api.get<ClaimDocumentResponse[]>(`/api/documents/claims/${id}`).then(setDocuments);
  }, [id]);

  useEffect(() => {
    api
      .get<ClaimDetailResponse>(`/api/claims/${id}`)
      .then(setDetail)
      .catch(() => setError("Could not load this claim."));
    loadDocuments();
  }, [id, loadDocuments]);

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
        <DocumentUploadForm claimId={id} onUploaded={(doc) => setDocuments((prev) => [doc, ...prev])} />
        <DocumentList documents={documents} />
      </div>
      <div>
        <StatusTimeline history={detail.statusHistory} />
      </div>
    </div>
  );
}
