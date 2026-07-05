"use client";

import { Suspense, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { api, ApiError } from "@/lib/api";
import { getRole, isAuthenticated } from "@/lib/auth";
import type { SubscriptionResponse } from "@/lib/types";

export default function SubscriptionsPage() {
  return (
    <Suspense fallback={<p>Loading…</p>}>
      <Subscriptions />
    </Suspense>
  );
}

function Subscriptions() {
  const router = useRouter();
  const [subscriptions, setSubscriptions] = useState<SubscriptionResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [requestText, setRequestText] = useState<Record<string, string>>({});
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    if (!isAuthenticated() || getRole() !== "PATIENT") {
      router.push("/login");
      return;
    }
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [router]);

  function load() {
    api.get<SubscriptionResponse[]>("/account/subscriptions").then(setSubscriptions).finally(() => setLoading(false));
  }

  async function requestAdjustment(subscriptionId: string) {
    const change = requestText[subscriptionId];
    if (!change) return;
    setMessage(null);
    try {
      await api.post(`/account/subscriptions/${subscriptionId}/adjustment-requests`, { requestedChange: change });
      setMessage("Adjustment request sent to your prescriber for review.");
      setRequestText((r) => ({ ...r, [subscriptionId]: "" }));
    } catch (err) {
      setMessage(err instanceof ApiError ? err.message : "Failed to send request");
    }
  }

  if (loading) return <p>Loading…</p>;

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-2xl font-semibold tracking-tight">Your subscriptions</h1>
      {message && <p className="rounded-md bg-zinc-100 p-3 text-sm dark:bg-zinc-900">{message}</p>}
      {subscriptions.length === 0 && <p className="text-zinc-500">No active subscriptions.</p>}
      <div className="flex flex-col gap-5">
        {subscriptions.map((s) => (
          <div key={s.id} className="rounded-lg border border-zinc-200 p-5 dark:border-zinc-800">
            <div className="flex items-center justify-between">
              <span className="font-medium capitalize">{s.status}</span>
              <span className="text-sm text-zinc-500">Next issue: {s.nextIssueDate}</span>
            </div>
            <p className="mt-2 text-sm">
              <span className="text-zinc-500">Current dosage: </span>
              {s.currentDosageInstructions}
            </p>
            <div className="mt-4 flex gap-2">
              <input
                value={requestText[s.id] ?? ""}
                onChange={(e) => setRequestText((r) => ({ ...r, [s.id]: e.target.value }))}
                placeholder="Request a dosage/frequency change…"
                className="flex-1 rounded border border-zinc-300 px-3 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-900"
              />
              <button
                onClick={() => requestAdjustment(s.id)}
                className="rounded-md bg-zinc-900 px-4 py-2 text-sm text-white hover:bg-zinc-700 dark:bg-white dark:text-black"
              >
                Request change
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
