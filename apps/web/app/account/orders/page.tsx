"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import { getRole, isAuthenticated } from "@/lib/auth";
import type { OrderResponse } from "@/lib/types";

export default function OrdersPage() {
  const router = useRouter();
  const [orders, setOrders] = useState<OrderResponse[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!isAuthenticated() || getRole() !== "PATIENT") {
      router.push("/login");
      return;
    }
    api.get<OrderResponse[]>("/account/orders").then(setOrders).finally(() => setLoading(false));
  }, [router]);

  if (loading) return <p>Loading…</p>;

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-2xl font-semibold tracking-tight">Your orders</h1>
      {orders.length === 0 && <p className="text-zinc-500">No orders yet.</p>}
      <div className="flex flex-col gap-3">
        {orders.map((o) => (
          <Link
            key={o.id}
            href={`/account/orders/${o.id}`}
            className="flex items-center justify-between rounded-lg border border-zinc-200 p-4 hover:border-zinc-400 dark:border-zinc-800"
          >
            <div>
              <div className="font-medium">Order {o.id.slice(0, 8)}</div>
              <div className="text-sm text-zinc-500">{new Date(o.createdAt).toLocaleString()}</div>
            </div>
            <div className="flex items-center gap-4">
              <span>£{o.totalAmount.toFixed(2)}</span>
              <StatusBadge status={o.status} />
            </div>
          </Link>
        ))}
      </div>
    </div>
  );
}

export function StatusBadge({ status }: { status: string }) {
  const colors: Record<string, string> = {
    paid: "bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200",
    approved: "bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200",
    active: "bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200",
    pending_payment: "bg-amber-100 text-amber-800 dark:bg-amber-900 dark:text-amber-200",
    pending_review: "bg-amber-100 text-amber-800 dark:bg-amber-900 dark:text-amber-200",
    pending: "bg-amber-100 text-amber-800 dark:bg-amber-900 dark:text-amber-200",
    rejected: "bg-red-100 text-red-800 dark:bg-red-900 dark:text-red-200",
    failed: "bg-red-100 text-red-800 dark:bg-red-900 dark:text-red-200",
    cancelled: "bg-zinc-100 text-zinc-700 dark:bg-zinc-800 dark:text-zinc-300",
  };
  return (
    <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${colors[status] ?? "bg-zinc-100 text-zinc-700"}`}>
      {status.replace(/_/g, " ")}
    </span>
  );
}
