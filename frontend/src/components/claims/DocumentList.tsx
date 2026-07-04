"use client";

import { useState } from "react";
import { Button } from "@/components/Button";
import { Card } from "@/components/Card";
import { api } from "@/lib/api";
import { formatDate } from "@/lib/format";
import type { ClaimDocumentResponse, DownloadUrlResponse } from "@/lib/types";

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function DocumentList({ documents }: { documents: ClaimDocumentResponse[] }) {
  const [downloadingId, setDownloadingId] = useState<string | null>(null);

  async function handleDownload(documentId: string) {
    setDownloadingId(documentId);
    try {
      const { url } = await api.get<DownloadUrlResponse>(`/api/documents/${documentId}/download-url`);
      window.open(url, "_blank", "noopener,noreferrer");
    } finally {
      setDownloadingId(null);
    }
  }

  return (
    <Card>
      <h3 className="mb-4 font-medium text-slate-900 dark:text-slate-50">Documents</h3>
      {documents.length === 0 ? (
        <p className="text-sm text-slate-500 dark:text-slate-400">No documents uploaded yet.</p>
      ) : (
        <ul className="divide-y divide-slate-100 dark:divide-slate-800">
          {documents.map((doc) => (
            <li key={doc.id} className="flex items-center justify-between py-3">
              <div>
                <p className="text-sm font-medium text-slate-900 dark:text-slate-100">{doc.originalFilename}</p>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  {doc.documentType.replaceAll("_", " ")} - {formatBytes(doc.sizeBytes)} - {formatDate(doc.uploadedAt)}
                </p>
              </div>
              <Button variant="secondary" onClick={() => handleDownload(doc.id)} disabled={downloadingId === doc.id}>
                {downloadingId === doc.id ? "Opening..." : "Download"}
              </Button>
            </li>
          ))}
        </ul>
      )}
    </Card>
  );
}
