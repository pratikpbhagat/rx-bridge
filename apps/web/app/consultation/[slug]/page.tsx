"use client";

import { useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { api, ApiError } from "@/lib/api";
import { getRole, isAuthenticated } from "@/lib/auth";
import type { CheckoutResponse, ConsultationResponse, QuestionnaireResponse, Treatment } from "@/lib/types";

export default function ConsultationPage() {
  const { slug } = useParams<{ slug: string }>();
  const router = useRouter();

  const [treatment, setTreatment] = useState<Treatment | null>(null);
  const [questionnaire, setQuestionnaire] = useState<QuestionnaireResponse | null>(null);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [result, setResult] = useState<ConsultationResponse | null>(null);
  const [subscribe, setSubscribe] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!isAuthenticated() || getRole() !== "PATIENT") {
      router.push("/login");
      return;
    }
    Promise.all([
      api.get<Treatment>(`/treatments/${slug}`),
      api.get<QuestionnaireResponse>(`/treatments/${slug}/questionnaire`),
    ])
      .then(([t, q]) => {
        setTreatment(t);
        setQuestionnaire(q);
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : "Failed to load consultation"))
      .finally(() => setLoading(false));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [slug]);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    if (!treatment) return;
    setSubmitting(true);
    setError(null);
    try {
      const response = await api.post<ConsultationResponse>("/consultations", {
        treatmentId: treatment.id,
        answers,
      });
      setResult(response);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to submit consultation");
    } finally {
      setSubmitting(false);
    }
  }

  async function startCheckout() {
    if (!treatment) return;
    setSubmitting(true);
    setError(null);
    try {
      const response = await api.post<CheckoutResponse>("/checkout", { treatmentId: treatment.id, subscribe });
      window.location.href = response.checkoutUrl;
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to start checkout");
      setSubmitting(false);
    }
  }

  if (loading) return <p>Loading…</p>;
  if (!treatment || !questionnaire) return <p className="text-red-600">{error ?? "Not found"}</p>;

  if (result) {
    return (
      <div className="mx-auto flex max-w-lg flex-col gap-4">
        <h1 className="text-2xl font-semibold tracking-tight">Consultation submitted</h1>
        {result.outcome === "proceed" && (
          <div className="flex flex-col gap-4 rounded-lg border border-green-300 bg-green-50 p-5 dark:border-green-800 dark:bg-green-950">
            <p>You&apos;re clear to proceed to checkout for {treatment.name}.</p>
            {treatment.subscriptionEligible && (
              <label className="flex items-center gap-2 text-sm">
                <input type="checkbox" checked={subscribe} onChange={(e) => setSubscribe(e.target.checked)} />
                Set up as a recurring subscription (every {treatment.billingIntervalDays} days)
              </label>
            )}
            <button
              onClick={startCheckout}
              disabled={submitting}
              className="rounded-md bg-zinc-900 px-4 py-2 text-white hover:bg-zinc-700 disabled:opacity-50 dark:bg-white dark:text-black"
            >
              {submitting ? "Redirecting…" : "Proceed to checkout"}
            </button>
          </div>
        )}
        {result.outcome === "restricted" && (
          <div className="rounded-lg border border-amber-300 bg-amber-50 p-5 text-sm dark:border-amber-800 dark:bg-amber-950">
            Based on your answers, this treatment needs additional prescriber review before you can check out.
            A prescriber will be in touch via your messages.
          </div>
        )}
        {result.outcome === "stopped" && (
          <div className="rounded-lg border border-red-300 bg-red-50 p-5 text-sm dark:border-red-800 dark:bg-red-950">
            {result.stoppedReason}
          </div>
        )}
        {error && <p className="text-sm text-red-600">{error}</p>}
      </div>
    );
  }

  return (
    <div className="mx-auto flex max-w-lg flex-col gap-6">
      <h1 className="text-2xl font-semibold tracking-tight">Consultation — {treatment.name}</h1>
      <form onSubmit={submit} className="flex flex-col gap-5">
        {questionnaire.questions.map((q) => (
          <div key={q.id} className="flex flex-col gap-2">
            <label className="text-sm font-medium">{q.questionText}</label>
            {q.questionType === "bool" && (
              <div className="flex gap-4 text-sm">
                {["true", "false"].map((v) => (
                  <label key={v} className="flex items-center gap-1">
                    <input
                      type="radio"
                      name={q.id}
                      required
                      checked={answers[q.id] === v}
                      onChange={() => setAnswers((a) => ({ ...a, [q.id]: v }))}
                    />
                    {v === "true" ? "Yes" : "No"}
                  </label>
                ))}
              </div>
            )}
            {q.questionType === "single_choice" && q.options && (
              <div className="flex flex-col gap-1 text-sm">
                {q.options.map((opt) => (
                  <label key={opt} className="flex items-center gap-2">
                    <input
                      type="radio"
                      name={q.id}
                      required
                      checked={answers[q.id] === opt}
                      onChange={() => setAnswers((a) => ({ ...a, [q.id]: opt }))}
                    />
                    {opt}
                  </label>
                ))}
              </div>
            )}
            {(q.questionType === "text" || q.questionType === "number" || q.questionType === "multi_choice") && (
              <input
                type={q.questionType === "number" ? "number" : "text"}
                required
                value={answers[q.id] ?? ""}
                onChange={(e) => setAnswers((a) => ({ ...a, [q.id]: e.target.value }))}
                className="rounded border border-zinc-300 px-3 py-2 dark:border-zinc-700 dark:bg-zinc-900"
              />
            )}
          </div>
        ))}
        {error && <p className="text-sm text-red-600">{error}</p>}
        <button
          type="submit"
          disabled={submitting}
          className="rounded-md bg-zinc-900 px-4 py-2 text-white hover:bg-zinc-700 disabled:opacity-50 dark:bg-white dark:text-black"
        >
          {submitting ? "Submitting…" : "Submit consultation"}
        </button>
      </form>
    </div>
  );
}
