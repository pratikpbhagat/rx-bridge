"use client";

import { useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { api, ApiError } from "@/lib/api";
import { isStaff } from "@/lib/auth";
import type { ConsultationNoteResponse, PrescriptionResponse } from "@/lib/types";
import { StatusBadge } from "@/app/account/orders/page";

export default function PrescriptionDetailPage() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const [prescription, setPrescription] = useState<PrescriptionResponse | null>(null);
  const [note, setNote] = useState<ConsultationNoteResponse | null>(null);
  const [editedText, setEditedText] = useState("");
  const [rejectReason, setRejectReason] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!isStaff()) {
      router.push("/staff/login");
      return;
    }
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id, router]);

  async function load() {
    const p = await api.get<PrescriptionResponse>(`/prescriber/prescriptions/${id}`);
    setPrescription(p);
    try {
      const n = await api.get<ConsultationNoteResponse>(`/prescriber/consultations/${p.consultationId}/note`);
      setNote(n);
      setEditedText(n.prescriberEditedText ?? n.autoDraftedText);
    } catch {
      setNote(null);
    }
  }

  async function approve() {
    if (!prescription) return;
    setBusy(true);
    setError(null);
    try {
      const updated = await api.post<PrescriptionResponse>(`/prescriber/prescriptions/${prescription.id}/approve`);
      setPrescription(updated);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to approve");
    } finally {
      setBusy(false);
    }
  }

  async function reject() {
    if (!prescription || !rejectReason.trim()) return;
    setBusy(true);
    setError(null);
    try {
      const updated = await api.post<PrescriptionResponse>(`/prescriber/prescriptions/${prescription.id}/reject`, {
        reason: rejectReason,
      });
      setPrescription(updated);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to reject");
    } finally {
      setBusy(false);
    }
  }

  async function saveNote() {
    if (!prescription) return;
    setBusy(true);
    try {
      const updated = await api.put<ConsultationNoteResponse>(
        `/prescriber/consultations/${prescription.consultationId}/note`,
        { editedText }
      );
      setNote(updated);
    } finally {
      setBusy(false);
    }
  }

  if (!prescription) return <p>Loading…</p>;

  return (
    <div className="mx-auto flex max-w-2xl flex-col gap-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold tracking-tight">Prescription {prescription.id.slice(0, 8)}</h1>
        <StatusBadge status={prescription.status} />
      </div>

      <dl className="grid grid-cols-2 gap-2 text-sm">
        <dt className="text-zinc-500">Dosage instructions</dt>
        <dd>{prescription.dosageInstructions}</dd>
        <dt className="text-zinc-500">Created via</dt>
        <dd>{prescription.createdVia.replace(/_/g, " ")}</dd>
      </dl>

      {note && (
        <div className="flex flex-col gap-2">
          <h2 className="text-sm font-medium">Consultation notes (auto-drafted, editable)</h2>
          <textarea
            value={editedText}
            onChange={(e) => setEditedText(e.target.value)}
            rows={8}
            className="rounded border border-zinc-300 px-3 py-2 font-mono text-xs dark:border-zinc-700 dark:bg-zinc-900"
          />
          <button
            onClick={saveNote}
            disabled={busy}
            className="self-start rounded-md border border-zinc-300 px-3 py-1.5 text-sm hover:bg-zinc-100 dark:border-zinc-700 dark:hover:bg-zinc-900"
          >
            Save note
          </button>
        </div>
      )}

      {prescription.status === "pending_review" && (
        <div className="flex flex-col gap-3 rounded-lg border border-zinc-200 p-4 dark:border-zinc-800">
          <button
            onClick={approve}
            disabled={busy}
            className="rounded-md bg-green-600 px-4 py-2 text-white hover:bg-green-500 disabled:opacity-50"
          >
            Approve
          </button>
          <div className="flex gap-2">
            <input
              value={rejectReason}
              onChange={(e) => setRejectReason(e.target.value)}
              placeholder="Reason for rejection…"
              className="flex-1 rounded border border-zinc-300 px-3 py-2 text-sm dark:border-zinc-700 dark:bg-zinc-900"
            />
            <button
              onClick={reject}
              disabled={busy || !rejectReason.trim()}
              className="rounded-md bg-red-600 px-4 py-2 text-sm text-white hover:bg-red-500 disabled:opacity-50"
            >
              Reject
            </button>
          </div>
        </div>
      )}
      {error && <p className="text-sm text-red-600">{error}</p>}
    </div>
  );
}
