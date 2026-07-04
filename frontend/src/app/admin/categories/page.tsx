"use client";

import { FormEvent, useEffect, useState } from "react";
import { Button } from "@/components/Button";
import { Card } from "@/components/Card";
import { TextField } from "@/components/FormField";
import { ApiRequestError, api } from "@/lib/api";
import type { ClaimCategoryResponse } from "@/lib/types";

function parseDocumentList(value: string): string[] {
  return value
    .split(",")
    .map((s) => s.trim().toUpperCase().replaceAll(" ", "_"))
    .filter(Boolean);
}

function CategoryForm({
  initial,
  onSaved,
  submitLabel,
}: {
  initial?: ClaimCategoryResponse;
  onSaved: (category: ClaimCategoryResponse) => void;
  submitLabel: string;
}) {
  const [name, setName] = useState(initial?.name ?? "");
  const [requiredDocuments, setRequiredDocuments] = useState(initial?.requiredDocuments.join(", ") ?? "");
  const [error, setError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setIsSubmitting(true);
    try {
      const payload = { name, requiredDocuments: parseDocumentList(requiredDocuments) };
      const saved = initial
        ? await api.put<ClaimCategoryResponse>(`/api/claim-categories/${initial.id}`, payload)
        : await api.post<ClaimCategoryResponse>("/api/claim-categories", payload);
      onSaved(saved);
      if (!initial) {
        setName("");
        setRequiredDocuments("");
      }
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : "Could not save this category.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-3">
      <TextField label="Name" required value={name} onChange={(e) => setName(e.target.value)} />
      <TextField
        label="Required documents (comma-separated)"
        required
        value={requiredDocuments}
        onChange={(e) => setRequiredDocuments(e.target.value)}
        placeholder="CLAIM_FORM, POLICE_REPORT, REPAIR_ESTIMATE"
      />
      {error && <p className="text-sm text-red-600 dark:text-red-400">{error}</p>}
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? "Saving..." : submitLabel}
      </Button>
    </form>
  );
}

export default function AdminCategoriesPage() {
  const [categories, setCategories] = useState<ClaimCategoryResponse[] | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<ClaimCategoryResponse[]>("/api/claim-categories")
      .then(setCategories)
      .catch(() => setError("Could not load claim categories."));
  }, []);

  function upsert(category: ClaimCategoryResponse) {
    setCategories((prev) => {
      if (!prev) return [category];
      const exists = prev.some((c) => c.id === category.id);
      return exists ? prev.map((c) => (c.id === category.id ? category : c)) : [...prev, category];
    });
    setEditingId(null);
  }

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-semibold text-slate-900 dark:text-slate-50">Claim categories</h1>
      {error && <p className="text-sm text-red-600 dark:text-red-400">{error}</p>}

      <Card>
        <h3 className="mb-4 font-medium text-slate-900 dark:text-slate-50">Add a category</h3>
        <CategoryForm onSaved={upsert} submitLabel="Create category" />
      </Card>

      {categories?.map((category) => (
        <Card key={category.id}>
          {editingId === category.id ? (
            <CategoryForm initial={category} onSaved={upsert} submitLabel="Save changes" />
          ) : (
            <div className="flex items-start justify-between">
              <div>
                <p className="font-medium text-slate-900 dark:text-slate-100">{category.name}</p>
                <p className="text-sm text-slate-500 dark:text-slate-400">
                  {category.requiredDocuments.join(", ").replaceAll("_", " ")}
                </p>
              </div>
              <Button variant="secondary" onClick={() => setEditingId(category.id)}>
                Edit
              </Button>
            </div>
          )}
        </Card>
      ))}
    </div>
  );
}
