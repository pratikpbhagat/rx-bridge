"use client";

import { Suspense, useEffect, useState } from "react";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import { api } from "@/lib/api";
import { getRole, isAuthenticated } from "@/lib/auth";
import type { OrderResponse } from "@/lib/types";
import { StatusBadge } from "../page";

export default function OrderDetailPage() {
  return (
    <Suspense fallback={<p>Loading…</p>}>
      <OrderDetail />
    </Suspense>
  );
}

function OrderDetail() {
  const { id } = useParams<{ id: string }>();
  const searchParams = useSearchParams();
  const router = useRouter();
  const [order, setOrder] = useState<OrderResponse | null>(null);
  const checkoutState = searchParams.get("checkout");

  useEffect(() => {
    if (!isAuthenticated() || getRole() !== "PATIENT") {
      router.push("/login");
      return;
    }
    api.get<OrderResponse>(`/account/orders/${id}`).then(setOrder);
  }, [id, router]);

  if (!order) return <p>Loading…</p>;

  return (
    <div className="mx-auto flex max-w-md flex-col gap-4">
      <h1 className="text-2xl font-semibold tracking-tight">Order {order.id.slice(0, 8)}</h1>
      {checkoutState === "success" && (
        <p className="rounded-md bg-green-50 p-3 text-sm text-green-800 dark:bg-green-950 dark:text-green-200">
          Payment received — your order is now awaiting prescriber review.
        </p>
      )}
      {checkoutState === "cancelled" && (
        <p className="rounded-md bg-amber-50 p-3 text-sm text-amber-800 dark:bg-amber-950 dark:text-amber-200">
          Checkout was cancelled.
        </p>
      )}
      <dl className="grid grid-cols-2 gap-2 text-sm">
        <dt className="text-zinc-500">Status</dt>
        <dd>
          <StatusBadge status={order.status} />
        </dd>
        <dt className="text-zinc-500">Total</dt>
        <dd>£{order.totalAmount.toFixed(2)}</dd>
        <dt className="text-zinc-500">Placed</dt>
        <dd>{new Date(order.createdAt).toLocaleString()}</dd>
      </dl>
    </div>
  );
}
