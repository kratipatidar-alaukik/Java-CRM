export interface ContactResponse {
  id: number;
  firstName: string;
  lastName: string;
  fullName: string;
  email: string;
  phone?: string;
  designation?: string;
  companyId?: number | null;
  companyName?: string;
  notes?: string;
  ownerId: number;
  ownerName: string;
  createdById: number;
  createdByName: string;
  isArchived: boolean;
  dealCount: number;
  activityCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface ContactSummaryResponse {
  id: number;
  fullName: string;
  email: string;
  phone?: string;
  companyId?: number | null;
  companyName?: string;
}

export interface CreateContactRequest {
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  designation?: string;
  companyId?: number | null;
  companyName?: string;
  notes?: string;
  ownerId?: number | null;
}

export type UpdateContactRequest = CreateContactRequest;

export interface ContactLinkedSummary {
  contactId: number;
  dealCount: number;
  activityCount: number;
  taskCount: number;
  meetingCount: number;
}
