export type TicketCategory =
  | 'GENERAL'
  | 'BILLING'
  | 'TECHNICAL'
  | 'BUG'
  | 'FEATURE_REQUEST'
  | 'ONBOARDING'
  | 'ACCOUNT_ACCESS';

export type TicketPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export type TicketStatus =
  | 'OPEN'
  | 'IN_PROGRESS'
  | 'WAITING_ON_CUSTOMER'
  | 'RESOLVED'
  | 'CLOSED'
  | 'REOPENED';

export type TicketSource = 'PORTAL' | 'EMAIL' | 'PHONE' | 'WHATSAPP' | 'CHAT';

export interface TicketCommentResponse {
  id: number;
  ticketId: number;
  authorId: number;
  authorName: string;
  body: string;
  isInternal: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface TicketResponse {
  id: number;
  ticketNumber: string;
  subject: string;
  description?: string | null;
  category: TicketCategory;
  priority: TicketPriority;
  status: TicketStatus;
  source: TicketSource;
  slaDueAt?: string | null;
  slaBreached: boolean;
  firstRespondedAt?: string | null;
  resolvedAt?: string | null;
  closedAt?: string | null;
  resolutionNotes?: string | null;
  contactId?: number | null;
  contactName?: string | null;
  companyId?: number | null;
  dealId?: number | null;
  assignedToId?: number | null;
  assignedToName?: string | null;
  createdById: number;
  createdByName: string;
  comments: TicketCommentResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface CreateTicketRequest {
  subject: string;
  description?: string;
  category: TicketCategory;
  priority: TicketPriority;
  source: TicketSource;
  slaDueAt?: string | null;
  contactId?: number | null;
  companyId?: number | null;
  dealId?: number | null;
  assignedToId?: number | null;
}

export interface UpdateTicketRequest extends CreateTicketRequest {
  status: TicketStatus;
  resolutionNotes?: string;
}

export interface TicketSummaryResponse {
  totalTickets: number;
  openTickets: number;
  inProgressTickets: number;
  resolvedTickets: number;
  slaBreachedTickets: number;
}
