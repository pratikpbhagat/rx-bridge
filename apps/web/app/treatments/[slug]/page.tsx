import Link from "next/link";
import { notFound } from "next/navigation";
import { SERVER_API_BASE } from "@/lib/serverApi";
import type { Treatment } from "@/lib/types";

async function getTreatment(slug: string): Promise<Treatment | null> {
  const res = await fetch(`${SERVER_API_BASE}/treatments/${slug}`, { cache: "no-store" });
  if (!res.ok) return null;
  return res.json();
}

export default async function TreatmentDetailPage({
  params,
}: {
  params: Promise<{ slug: string }>;
}) {
  const { slug } = await params;
  const treatment = await getTreatment(slug);
  if (!treatment) {
    notFound();
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="text-xs uppercase tracking-wide text-zinc-500">{treatment.conditionCategory}</div>
      <h1 className="text-3xl font-semibold tracking-tight">{treatment.name}</h1>
      <p className="max-w-2xl text-zinc-600 dark:text-zinc-400">{treatment.description}</p>

      <dl className="grid max-w-md grid-cols-2 gap-3 rounded-lg border border-zinc-200 p-5 text-sm dark:border-zinc-800">
        <dt className="text-zinc-500">Price</dt>
        <dd>£{treatment.basePrice.toFixed(2)}</dd>
        <dt className="text-zinc-500">Subscription available</dt>
        <dd>{treatment.subscriptionEligible ? `Yes, every ${treatment.billingIntervalDays} days` : "No"}</dd>
        <dt className="text-zinc-500">ID verification required</dt>
        <dd>{treatment.requiresIdentityCheck ? "Yes" : "No"}</dd>
      </dl>

      <div>
        <Link
          href={`/consultation/${treatment.slug}`}
          className="inline-block rounded-md bg-zinc-900 px-5 py-3 text-white hover:bg-zinc-700 dark:bg-white dark:text-black dark:hover:bg-zinc-300"
        >
          Start consultation
        </Link>
      </div>
    </div>
  );
}
