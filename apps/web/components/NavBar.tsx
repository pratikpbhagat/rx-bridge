"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { clearSession, getName, getRole, isStaff } from "@/lib/auth";

export default function NavBar() {
  const router = useRouter();
  const [role, setRole] = useState<string | null>(null);
  const [name, setName] = useState<string | null>(null);

  useEffect(() => {
    setRole(getRole());
    setName(getName());
  }, []);

  function logout() {
    clearSession();
    router.push("/");
    router.refresh();
  }

  const staff = role ? isStaff() : false;

  return (
    <header className="border-b border-zinc-200 bg-white dark:border-zinc-800 dark:bg-black">
      <nav className="mx-auto flex max-w-5xl items-center justify-between px-6 py-4">
        <Link href="/" className="text-lg font-semibold tracking-tight">
          RxBridge
        </Link>
        <div className="flex items-center gap-5 text-sm">
          <Link href="/treatments" className="hover:underline">
            Treatments
          </Link>
          {!role && (
            <>
              <Link href="/login" className="hover:underline">
                Patient login
              </Link>
              <Link href="/staff/login" className="hover:underline">
                Staff login
              </Link>
            </>
          )}
          {role === "PATIENT" && (
            <>
              <Link href="/account/subscriptions" className="hover:underline">
                Subscriptions
              </Link>
              <Link href="/account/orders" className="hover:underline">
                Orders
              </Link>
              <Link href="/account/messages" className="hover:underline">
                Messages
              </Link>
            </>
          )}
          {staff && (
            <>
              <Link href="/prescriber/queue" className="hover:underline">
                Review queue
              </Link>
              <Link href="/prescriber/subscription-adjustments" className="hover:underline">
                Adjustments
              </Link>
              <Link href="/staff/internal-order" className="hover:underline">
                Internal order
              </Link>
            </>
          )}
          {role && (
            <button onClick={logout} className="rounded border border-zinc-300 px-3 py-1 hover:bg-zinc-100 dark:border-zinc-700 dark:hover:bg-zinc-900">
              Log out {name ? `(${name})` : ""}
            </button>
          )}
        </div>
      </nav>
    </header>
  );
}
