// Mirrors the backend's ApiResponse<T> envelope and per-service DTOs field-for-field
// (see docs/api-list.md). Kept hand-written rather than generated since the surface is small
// and stable.

export interface ApiError {
  code: string;
  message: string;
  details: string[];
}

export interface ApiResponse<T> {
  success: boolean;
  data: T | null;
  error: ApiError | null;
  timestamp: string;
}

export type Role = "CUSTOMER" | "CLAIMS_ANALYST" | "MANAGER" | "ADMIN";

export type ClaimStatus =
  | "SUBMITTED"
  | "DOCUMENTS_PENDING"
  | "VALIDATED"
  | "PENDING_AI_REVIEW"
  | "PENDING_ANALYST_REVIEW"
  | "APPROVED"
  | "REJECTED"
  | "INFO_REQUESTED";

export type DocumentType =
  | "CLAIM_FORM"
  | "INVOICE"
  | "POLICY_DOCUMENT"
  | "POLICE_REPORT"
  | "REPAIR_ESTIMATE"
  | "PROOF_OF_OWNERSHIP"
  | "HOSPITAL_INVOICE"
  | "DISCHARGE_SUMMARY"
  | "DAMAGE_PHOTO"
  | "OTHER";

// ---------- user-service ----------

export interface AuthResponse {
  token: string;
  userId: string;
  email: string;
  roles: Role[];
}

export interface UserResponse {
  id: string;
  email: string;
  fullName: string;
  phone: string | null;
  active: boolean;
  roles: Role[];
}

// ---------- claim-service ----------

export interface ClaimResponse {
  id: string;
  claimNumber: string;
  policyNumber: string;
  customerId: string;
  categoryId: string;
  categoryName: string;
  requiredDocuments: string[];
  description: string;
  claimAmount: number;
  status: ClaimStatus;
  assignedAnalystId: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ClaimStatusHistoryResponse {
  previousStatus: ClaimStatus | null;
  newStatus: ClaimStatus;
  changedBy: string;
  reason: string | null;
  createdAt: string;
}

export interface ClaimDetailResponse {
  claim: ClaimResponse;
  statusHistory: ClaimStatusHistoryResponse[];
}

export interface ClaimCategoryResponse {
  id: string;
  name: string;
  requiredDocuments: string[];
}

export interface ManagerDashboardSummaryResponse {
  totalClaims: number;
  claimsByStatus: Record<string, number>;
  avgProcessingTimeHours: number;
  analystWorkload: Record<string, number>;
}

// ---------- document-service ----------

export interface ClaimDocumentResponse {
  id: string;
  claimId: string;
  documentType: DocumentType;
  originalFilename: string;
  contentType: string;
  sizeBytes: number;
  uploadedBy: string;
  uploadedAt: string;
}

export interface DownloadUrlResponse {
  url: string;
  expiresAt: string;
}

// ---------- ai-review-service ----------

export interface AiRecommendationResponse {
  claimId: string;
  claimSummary: string;
  claimCategory: string;
  missingDocuments: string[];
  fraudRiskScore: number;
  fraudRiskReason: string;
  recommendedAction: string;
  confidenceScore: number;
  modelProvider: string;
  modelName: string;
  createdAt: string;
}

export interface FraudScoreResponse {
  claimId: string;
  score: number;
  riskLevel: "LOW" | "MEDIUM" | "HIGH";
  reasoning: string;
  createdAt: string;
}

export interface ReviewRuleResponse {
  id: string;
  ruleName: string;
  conditionExpr: string;
  fallbackAction: string;
  active: boolean;
}

// ---------- notification-service ----------

export interface NotificationResponse {
  id: string;
  claimId: string | null;
  channel: "IN_APP" | "EMAIL" | "SMS";
  subject: string;
  message: string;
  status: "PENDING" | "SENT" | "FAILED";
  createdAt: string;
  sentAt: string | null;
}

// ---------- audit-service ----------

export interface AuditEventResponse {
  id: string;
  entityType: string;
  entityId: string;
  eventType: string;
  actorId: string | null;
  payload: Record<string, unknown>;
  createdAt: string;
}
