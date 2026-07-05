"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { api, ApiError } from "@/lib/api";
import { isStaff } from "@/lib/auth";
import type { OrderResponse, QuestionnaireResponse, Treatment } from "@/lib/types";

/**
 * Section 3.4: staff-restricted tool for creating a consultation +
 * prescription + order chain for patients handled outside the normal
 * website flow (phone consultations, exceptional cases).
 */
export default function InternalOrderPage() {
  const router = useRouter();
  const [treatments, setTreatments] = useState<Treatment[]>([]);
  const [treatmentId, setTreatmentId] = useState("");
  const [questionnaire, setQuestionnaire] = useState<QuestionnaireResponse | null>(null);
  const [patientId, setPatientId] = useState("");
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [dosageInstructions, setDosageInstructions] = useState("");
  const [result, setResult] = useState<OrderResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!isStaff()) {
      router.push("/staff/login");
      return;
    }
    api.get<Treatment[]>("/treatments").then(setTreatments);
  }, [router]);

  useEffect(() => {
    if (!treatmentId) {
      setQuestionnaire(null);
      return;
    }
    const treatment = treatments.find((t) => t.id === treatmentId);
    if (!treatment) return;
    api.get<QuestionnaireResponse>(`/treatments/${treatment.slug}/questionnaire`).then((q) => {
      setQuestionnaire(q);
      setAnswers({});
    });
  }, [treatmentId, treatments]);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const order = await api.post<OrderResponse>("/internal/orders", {
        patientId,
        treatmentId,
        answers,
        dosageInstructions,
      });
      setResult(order);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to create order chain");
    } finally {
      setSubmitting(false);
    }
  }

  if (result) {
    return (
      <div className="mx-auto max-w-md rounded-lg border border-green-300 bg-green-50 p-5 text-sm dark:border-green-800 dark:bg-green-950">
        Order chain created: order {result.id.slice(0, 8)}, status {result.status}. The linked prescription is now
        in the prescriber review queue.
      </div>
    );
  }

  return (
    <div className="mx-auto flex max-w-lg flex-col gap-6">
      <h1 className="text-2xl font-semibold tracking-tight">Internal order creation</h1>
      <p className="text-sm text-zinc-500">
        For patients handled outside the normal website flow (phone consultations, exceptional cases). Writes
        through the same tables and audit log as the patient-web flow.
      </p>
      <form onSubmit={submit} className="flex flex-col gap-4">
        <label className="flex flex-col gap-1 text-sm">
          Patient ID
          <input
            required
            value={patientId}
            onChange={(e) => setPatientId(e.target.value)}
            placeholder="UUID of an existing patient"
            className="rounded border border-zinc-300 px-3 py-2 dark:border-zinc-700 dark:bg-zinc-900"
          />
        </label>
        <label className="flex flex-col gap-1 text-sm">
          Treatment
          <select
            required
            value={treatmentId}
            onChange={(e) => setTreatmentId(e.target.value)}
            className="rounded border border-zinc-300 px-3 py-2 dark:border-zinc-700 dark:bg-zinc-900"
          >
            <option value="">Select a treatment…</option>
            {treatments.map((t) => (
              <option key={t.id} value={t.id}>
                {t.name}
              </option>
            ))}
          </select>
        </label>

        {questionnaire?.questions.map((q) => (
          <label key={q.id} className="flex flex-col gap-1 text-sm">
            {q.questionText}
            <input
              required
              value={answers[q.id] ?? ""}
              onChange={(e) => setAnswers((a) => ({ ...a, [q.id]: e.target.value }))}
              className="rounded border border-zinc-300 px-3 py-2 dark:border-zinc-700 dark:bg-zinc-900"
            />
          </label>
        ))}

        <label className="flex flex-col gap-1 text-sm">
          Dosage instructions
          <input
            required
            value={dosageInstructions}
            onChange={(e) => setDosageInstructions(e.target.value)}
            className="rounded border border-zinc-300 px-3 py-2 dark:border-zinc-700 dark:bg-zinc-900"
          />
        </label>

        {error && <p className="text-sm text-red-600">{error}</p>}
        <button
          type="submit"
          disabled={submitting}
          className="rounded-md bg-zinc-900 px-4 py-2 text-white hover:bg-zinc-700 disabled:opacity-50 dark:bg-white dark:text-black"
        >
          {submitting ? "Creating…" : "Create order chain"}
        </button>
      </form>
    </div>
  );
}
