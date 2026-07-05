import Link from "next/link";
import { SERVER_API_BASE } from "@/lib/serverApi";
import type { Treatment } from "@/lib/types";

export const metadata = {
  title: "Treatments — RxBridge",
};

async function getTreatments(): Promise<Treatment[]> {
  const res = await fetch(`${SERVER_API_BASE}/treatments`, { cache: "no-store" });
  if (!res.ok) return [];
  return res.json();
}

export default async function TreatmentsPage() {
  const treatments = await getTreatments();

  return (
    <div className="flex flex-col gap-8">
      <h1 className="text-3xl font-semibold tracking-tight">Treatments</h1>
      <div className="grid gap-4 sm:grid-cols-2">
        {treatments.map((t) => (
          <Link
            key={t.id}
            href={`/treatments/${t.slug}`}
            className="rounded-lg border border-zinc-200 p-5 hover:border-zinc-400 dark:border-zinc-800 dark:hover:border-zinc-600"
          >
            <div className="text-xs uppercase tracking-wide text-zinc-500">{t.conditionCategory}</div>
            <h2 className="mt-1 text-xl font-medium">{t.name}</h2>
            <p className="mt-2 text-sm text-zinc-600 dark:text-zinc-400">{t.description}</p>
            <div className="mt-3 text-sm font-medium">
              £{t.basePrice.toFixed(2)}
              {t.subscriptionEligible && t.billingIntervalDays ? ` / ${t.billingIntervalDays} days` : ""}
            </div>
          </Link>
        ))}
        {treatments.length === 0 && (
          <p className="text-zinc-500">
            No treatments found — is the patient-system API running at{" "}
            {process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8081"}?
          </p>
        )}
      </div>
    </div>
  );
}
