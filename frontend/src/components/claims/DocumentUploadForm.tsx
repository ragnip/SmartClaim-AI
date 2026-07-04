"use client";

import { FormEvent, useRef, useState } from "react";
import { Button } from "@/components/Button";
import { Card } from "@/components/Card";
import { SelectField } from "@/components/FormField";
import { ApiRequestError, api } from "@/lib/api";
import type { ClaimDocumentResponse, DocumentType } from "@/lib/types";

const ALL_DOCUMENT_TYPES: DocumentType[] = [
  "CLAIM_FORM",
  "INVOICE",
  "POLICY_DOCUMENT",
  "POLICE_REPORT",
  "REPAIR_ESTIMATE",
  "PROOF_OF_OWNERSHIP",
  "HOSPITAL_INVOICE",
  "DISCHARGE_SUMMARY",
  "DAMAGE_PHOTO",
  "OTHER",
];

export function DocumentUploadForm({
  claimId,
  onUploaded,
}: {
  claimId: string;
  onUploaded: (document: ClaimDocumentResponse) => void;
}) {
  const [documentType, setDocumentType] = useState<DocumentType>("CLAIM_FORM");
  const [error, setError] = useState<string | null>(null);
  const [isUploading, setIsUploading] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    const file = fileInputRef.current?.files?.[0];
    if (!file) {
      setError("Choose a file to upload.");
      return;
    }

    setError(null);
    setIsUploading(true);
    try {
      const formData = new FormData();
      formData.append("documentType", documentType);
      formData.append("file", file);
      const document = await api.upload<ClaimDocumentResponse>(`/api/documents/claims/${claimId}`, formData);
      onUploaded(document);
      if (fileInputRef.current) fileInputRef.current.value = "";
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : "Upload failed. Please try again.");
    } finally {
      setIsUploading(false);
    }
  }

  return (
    <Card>
      <h3 className="mb-4 font-medium text-slate-900 dark:text-slate-50">Upload a document</h3>
      <form onSubmit={handleSubmit} className="flex flex-col gap-4 sm:flex-row sm:items-end">
        <div className="flex-1">
          <SelectField
            label="Document type"
            value={documentType}
            onChange={(e) => setDocumentType(e.target.value as DocumentType)}
          >
            {ALL_DOCUMENT_TYPES.map((type) => (
              <option key={type} value={type}>
                {type.replaceAll("_", " ")}
              </option>
            ))}
          </SelectField>
        </div>
        <div className="flex-1">
          <input
            ref={fileInputRef}
            type="file"
            className="block w-full text-sm text-slate-600 file:mr-4 file:rounded-md file:border-0 file:bg-slate-900 file:px-4 file:py-2 file:text-sm file:font-medium file:text-white hover:file:bg-slate-700 dark:text-slate-300 dark:file:bg-slate-100 dark:file:text-slate-900"
          />
        </div>
        <Button type="submit" disabled={isUploading}>
          {isUploading ? "Uploading..." : "Upload"}
        </Button>
      </form>
      {error && <p className="mt-2 text-sm text-red-600 dark:text-red-400">{error}</p>}
    </Card>
  );
}
