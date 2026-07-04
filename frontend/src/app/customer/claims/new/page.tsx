"use client";

import { useRouter } from "next/navigation";
import { FormEvent, useEffect, useState } from "react";
import { Button } from "@/components/Button";
import { Card } from "@/components/Card";
import { SelectField, TextAreaField, TextField } from "@/components/FormField";
import { ApiRequestError, api } from "@/lib/api";
import type { ClaimCategoryResponse, ClaimResponse } from "@/lib/types";

export default function NewClaimPage() {
  const router = useRouter();
  const [categories, setCategories] = useState<ClaimCategoryResponse[]>([]);
  const [categoryId, setCategoryId] = useState("");
  const [policyNumber, setPolicyNumber] = useState("");
  const [description, setDescription] = useState("");
  const [claimAmount, setClaimAmount] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    api
      .get<ClaimCategoryResponse[]>("/api/claim-categories")
      .then((data) => {
        setCategories(data);
        if (data.length > 0) setCategoryId(data[0].id);
      })
      .catch(() => setError("Could not load claim categories."));
  }, []);

  const selectedCategory = categories.find((c) => c.id === categoryId);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setIsSubmitting(true);
    try {
      const claim = await api.post<ClaimResponse>("/api/claims", {
        categoryId,
        policyNumber,
        description,
        claimAmount: Number(claimAmount),
      });
      router.replace(`/customer/claims/${claim.id}`);
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : "Could not submit the claim. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <div className="mx-auto max-w-xl space-y-6">
      <h1 className="text-2xl font-semibold text-slate-900 dark:text-slate-50">Submit a claim</h1>
      <Card>
        <form onSubmit={handleSubmit} className="space-y-4">
          <SelectField label="Claim category" required value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
            {categories.map((category) => (
              <option key={category.id} value={category.id}>
                {category.name}
              </option>
            ))}
          </SelectField>

          {selectedCategory && (
            <p className="text-xs text-slate-500 dark:text-slate-400">
              You&apos;ll need to upload: {selectedCategory.requiredDocuments.join(", ").replaceAll("_", " ")}
            </p>
          )}

          <TextField
            label="Policy number"
            required
            value={policyNumber}
            onChange={(e) => setPolicyNumber(e.target.value)}
          />
          <TextAreaField
            label="Description"
            required
            rows={4}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="What happened? Include as much detail as possible."
          />
          <TextField
            label="Claim amount (USD)"
            type="number"
            min="0.01"
            step="0.01"
            required
            value={claimAmount}
            onChange={(e) => setClaimAmount(e.target.value)}
          />

          {error && <p className="text-sm text-red-600 dark:text-red-400">{error}</p>}

          <Button type="submit" disabled={isSubmitting || !categoryId} className="w-full">
            {isSubmitting ? "Submitting..." : "Submit claim"}
          </Button>
        </form>
      </Card>
    </div>
  );
}
