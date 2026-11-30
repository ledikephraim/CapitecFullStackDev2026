export interface EnumOption {
  value: string;
  label: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface Account {
  id: string;
  accountNumber: string;
  accountType: string;
  accountTypeLabel: string;
  currency: string;
  currentBalance: number;
  createdAt: string;
}

export interface CreateAccountRequest {
  accountType: string;
  initialDeposit?: number;
}

export interface Transaction {
  id: string;
  accountId: string;
  customerId: string;
  referenceNumber: string;
  merchantName: string;
  merchantCategory: string;
  merchantCategoryLabel: string;
  amount: number;
  currency: string;
  status: 'POSTED' | 'PENDING' | 'REVERSED' | string;
  statusLabel: string;
  transactionTimestamp: string;
}

export interface TransactionMetadata {
  statuses: EnumOption[];
  categories: EnumOption[];
  accountTypes: EnumOption[];
}

export interface TransactionFilters {
  accountId?: string;
  search?: string;
  category?: string;
  status?: string;
  fromDate?: string;
  toDate?: string;
  page?: number;
  size?: number;
}

export interface Dispute {
  id: string;
  disputeReference: string;
  transactionId: string;
  accountId: string;
  customerId: string;
  merchantName: string;
  transactionReference: string;
  disputedAmount: number;
  currency: string;
  reasonCode: string;
  reasonCodeLabel: string;
  description: string;
  status: 'SUBMITTED' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED' | string;
  statusLabel: string;
  assignedAgentId: string | null;
  assignedAgentUsername: string | null;
  resolutionNotes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface DisputeHistory {
  id: string;
  fromStatus: string | null;
  fromStatusLabel: string | null;
  toStatus: string;
  toStatusLabel: string;
  changedBy: string;
  changedByRole: string;
  notes: string;
  changedAt: string;
}

export interface DisputeDetail {
  dispute: Dispute;
  history: DisputeHistory[];
}

export interface CreateDisputeRequest {
  transactionId: string;
  reasonCode: string;
  description: string;
  disputedAmount?: number;
}

export interface DisputeFilters {
  status?: string;
  reasonCode?: string;
  search?: string;
  unassigned?: boolean;
  assignedToMe?: boolean;
  page?: number;
  size?: number;
}

export interface DisputeMetadata {
  reasonCodes: EnumOption[];
  statuses: EnumOption[];
}
