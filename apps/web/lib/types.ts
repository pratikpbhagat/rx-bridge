export interface Treatment {
  id: string;
  conditionCategory: string;
  name: string;
  description: string;
  slug: string;
  requiresIdentityCheck: boolean;
  subscriptionEligible: boolean;
  basePrice: number;
  billingIntervalDays: number | null;
}

export interface Question {
  id: string;
  questionText: string;
  questionType: "text" | "bool" | "single_choice" | "multi_choice" | "number";
  options: string[] | null;
  displayOrder: number;
}

export interface QuestionnaireResponse {
  id: string;
  treatmentId: string;
  version: number;
  questions: Question[];
}

export interface ConsultationResponse {
  id: string;
  treatmentId: string;
  outcome: "proceed" | "restricted" | "stopped";
  stoppedReason: string | null;
  additionalVisibleQuestionIds: string[];
  submittedAt: string;
}

export interface PrescriptionResponse {
  id: string;
  patientId: string;
  consultationId: string;
  prescriberId: string | null;
  treatmentId: string;
  subscriptionId: string | null;
  status: "pending_review" | "approved" | "rejected" | "on_hold";
  dosageInstructions: string;
  approvedAt: string | null;
  rejectedReason: string | null;
  createdVia: string;
  createdAt: string;
}

export interface ConsultationNoteResponse {
  id: string;
  consultationId: string;
  autoDraftedText: string;
  prescriberEditedText: string | null;
  editedBy: string | null;
  editedAt: string | null;
}

export interface OrderResponse {
  id: string;
  prescriptionId: string;
  status: "pending_payment" | "paid" | "failed" | "refunded";
  totalAmount: number;
  createdAt: string;
}

export interface SubscriptionResponse {
  id: string;
  treatmentId: string;
  status: "active" | "paused" | "cancelled";
  billingIntervalDays: number;
  currentDosageInstructions: string;
  nextIssueDate: string;
}

export interface AdjustmentRequestResponse {
  id: string;
  subscriptionId: string;
  requestedChange: string;
  status: "pending" | "approved" | "rejected";
  reviewedBy: string | null;
  reviewedAt: string | null;
  createdAt: string;
}

export interface MessageResponse {
  id: string;
  staffId: string | null;
  senderType: "patient" | "staff" | "system";
  body: string;
  createdAt: string;
}

export interface LoginResponse {
  token: string;
  role: string;
  name: string;
}

export interface CheckoutResponse {
  orderId: string;
  checkoutUrl: string;
}
