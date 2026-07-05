"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import { isStaff } from "@/lib/auth";
import type { PrescriptionResponse } from "@/lib/types";

export default function PrescriberQueuePage() {
  const router = useRouter();
  const [prescriptions, setPrescriptions] = useState<PrescriptionResponse[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!isStaff()) {
      router.push("/staff/login");
      return;
    }
    api.get<PrescriptionResponse[]>("/prescriber/queue").then(setPrescriptions).finally(() => setLoading(false));
  }, [router]);

  if (loading) return <p>Loading…</p>;

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-2xl font-semibold tracking-tight">Prescriber review queue</h1>
      {prescriptions.length === 0 && <p className="text-zinc-500">Nothing pending review.</p>}
      <div className="flex flex-col gap-3">
        {prescriptions.map((p) => (
          <Link
            key={p.id}
            href={`/prescriber/prescriptions/${p.id}`}
            className="flex items-center justify-between rounded-lg border border-zinc-200 p-4 hover:border-zinc-400 dark:border-zinc-800"
          >
            <div>
              <div className="font-medium">Prescription {p.id.slice(0, 8)}</div>
              <div className="text-sm text-zinc-500">Submitted {new Date(p.createdAt).toLocaleString()}</div>
            </div>
            <span className="text-sm text-zinc-500">{p.createdVia.replace(/_/g, " ")}</span>
          </Link>
        ))}
      </div>
    </div>
  );
}
