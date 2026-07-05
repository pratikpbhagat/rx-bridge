"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import { getRole, isAuthenticated } from "@/lib/auth";
import type { MessageResponse } from "@/lib/types";

export default function MessagesPage() {
  const router = useRouter();
  const [messages, setMessages] = useState<MessageResponse[]>([]);
  const [body, setBody] = useState("");
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);

  useEffect(() => {
    if (!isAuthenticated() || getRole() !== "PATIENT") {
      router.push("/login");
      return;
    }
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [router]);

  function load() {
    api.get<MessageResponse[]>("/account/messages").then(setMessages).finally(() => setLoading(false));
  }

  async function send(e: React.FormEvent) {
    e.preventDefault();
    if (!body.trim()) return;
    setSending(true);
    try {
      await api.post("/account/messages", { body });
      setBody("");
      load();
    } finally {
      setSending(false);
    }
  }

  if (loading) return <p>Loading…</p>;

  return (
    <div className="mx-auto flex max-w-lg flex-col gap-6">
      <h1 className="text-2xl font-semibold tracking-tight">Messages</h1>
      <div className="flex flex-col gap-3">
        {messages.map((m) => (
          <div
            key={m.id}
            className={`rounded-lg border p-3 text-sm ${
              m.senderType === "patient"
                ? "ml-8 border-zinc-300 bg-zinc-100 dark:border-zinc-700 dark:bg-zinc-900"
                : "mr-8 border-blue-200 bg-blue-50 dark:border-blue-900 dark:bg-blue-950"
            }`}
          >
            <div className="mb-1 text-xs uppercase text-zinc-500">{m.senderType}</div>
            {m.body}
            <div className="mt-1 text-xs text-zinc-400">{new Date(m.createdAt).toLocaleString()}</div>
          </div>
        ))}
        {messages.length === 0 && <p className="text-zinc-500">No messages yet.</p>}
      </div>
      <form onSubmit={send} className="flex gap-2">
        <input
          value={body}
          onChange={(e) => setBody(e.target.value)}
          placeholder="Write a message…"
          className="flex-1 rounded border border-zinc-300 px-3 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-900"
        />
        <button
          type="submit"
          disabled={sending}
          className="rounded-md bg-zinc-900 px-4 py-2 text-sm text-white hover:bg-zinc-700 disabled:opacity-50 dark:bg-white dark:text-black"
        >
          Send
        </button>
      </form>
    </div>
  );
}
