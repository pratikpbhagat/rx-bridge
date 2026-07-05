"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import { isStaff } from "@/lib/auth";
import type { AdjustmentRequestResponse, SubscriptionResponse } from "@/lib/types";

export default function SubscriptionAdjustmentsPage() {
  const router = useRouter();
  const [requests, setRequests] = useState<AdjustmentRequestResponse[]>([]);
  const [subscriptions, setSubscriptions] = useState<SubscriptionResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    if (!isStaff()) {
      router.push("/staff/login");
      return;
    }
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [router]);

  function load() {
    Promise.all([
      api.get<AdjustmentRequestResponse[]>("/prescriber/subscription-adjustments"),
      api.get<SubscriptionResponse[]>("/prescriber/subscriptions"),
    ])
      .then(([reqs, subs]) => {
        setRequests(reqs);
        setSubscriptions(subs);
      })
      .finally(() => setLoading(false));
  }

  async function review(id: string, approve: boolean) {
    setBusyId(id);
    try {
      await api.post(`/prescriber/subscription-adjustments/${id}/review`, { approve });
      load();
    } finally {
      setBusyId(null);
    }
  }

  async function simulateNextCycle(subscriptionId: string) {
    setBusyId(subscriptionId);
    setMessage(null);
    try {
      const prescription = await api.post<{ id: string; status: string }>(
        `/prescriber/subscriptions/${subscriptionId}/simulate-next-cycle`
      );
      setMessage(
        `Simulated next billing cycle — new prescription ${prescription.id.slice(0, 8)} is ${prescription.status}.`
      );
      load();
    } finally {
      setBusyId(null);
    }
  }

  if (loading) return <p>Loading…</p>;

  return (
    <div className="flex flex-col gap-8">
      <div className="flex flex-col gap-4">
        <h1 className="text-2xl font-semibold tracking-tight">Pending subscription adjustments</h1>
        {requests.length === 0 && <p className="text-zinc-500">Nothing pending.</p>}
        <div className="flex flex-col gap-3">
          {requests.map((r) => (
            <div key={r.id} className="rounded-lg border border-zinc-200 p-4 dark:border-zinc-800">
              <p className="text-sm">
                <span className="text-zinc-500">Requested change: </span>
                {r.requestedChange}
              </p>
              <p className="mt-1 text-xs text-zinc-400">{new Date(r.createdAt).toLocaleString()}</p>
              <div className="mt-3 flex gap-2">
                <button
                  onClick={() => review(r.id, true)}
                  disabled={busyId === r.id}
                  className="rounded-md bg-green-600 px-3 py-1.5 text-sm text-white hover:bg-green-500 disabled:opacity-50"
                >
                  Approve
                </button>
                <button
                  onClick={() => review(r.id, false)}
                  disabled={busyId === r.id}
                  className="rounded-md bg-red-600 px-3 py-1.5 text-sm text-white hover:bg-red-500 disabled:opacity-50"
                >
                  Reject
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="flex flex-col gap-4">
        <div>
          <h2 className="text-xl font-semibold tracking-tight">All subscriptions</h2>
          <p className="text-sm text-zinc-500">
            &quot;Simulate next billing cycle&quot; manually triggers what a real Stripe renewal webhook would do —
            useful since mock/test payments never generate real recurring invoices.
          </p>
        </div>
        {message && <p className="rounded-md bg-zinc-100 p-3 text-sm dark:bg-zinc-900">{message}</p>}
        {subscriptions.length === 0 && <p className="text-zinc-500">No subscriptions yet.</p>}
        <div className="flex flex-col gap-3">
          {subscriptions.map((s) => (
            <div key={s.id} className="rounded-lg border border-zinc-200 p-4 dark:border-zinc-800">
              <div className="flex items-center justify-between">
                <span className="font-medium capitalize">{s.status}</span>
                <span className="text-sm text-zinc-500">Next issue: {s.nextIssueDate}</span>
              </div>
              <p className="mt-2 text-sm">
                <span className="text-zinc-500">Current dosage: </span>
                {s.currentDosageInstructions}
              </p>
              <button
                onClick={() => simulateNextCycle(s.id)}
                disabled={busyId === s.id}
                className="mt-3 rounded-md border border-zinc-300 px-3 py-1.5 text-sm hover:bg-zinc-100 disabled:opacity-50 dark:border-zinc-700 dark:hover:bg-zinc-900"
              >
                {busyId === s.id ? "Simulating…" : "Simulate next billing cycle"}
              </button>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
