export type LeadStatus = 'NEW' | 'CONTACTED' | 'QUALIFIED' | 'CONVERTED' | 'UNQUALIFIED' | 'LOST';
export type LeadPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export interface LeadSource {
  id: number;
  name: string;
  description?: string | null;
  isActive: boolean;
}

export interface Lead {
  id: number;
  firstName: string;
  lastName: string;
  email: string | null;
  phone: string | null;
  companyName: string | null;
  jobTitle: string | null;
  sourceId: number | null;
  sourceName?: string | null;
  priority: LeadPriority;
  status: LeadStatus;
  assignedToId: number | null;
  assignedToName?: string | null;
  notes: string | null;
  isArchived: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface LeadRequest {
  firstName: string;
  lastName: string;
  email?: string | null;
  phone?: string | null;
  companyName?: string | null;
  jobTitle?: string | null;
  sourceId?: number | null;
  priority: LeadPriority;
  assignedToId?: number | null;
  notes?: string | null;
}

export interface LeadAssignmentHistory {
  id: number;
  fromUserName?: string | null;
  toUserName?: string | null;
  reason?: string | null;
  assignedByName?: string | null;
  assignedAt: string;
}

export interface LeadImportResult {
  totalRows: number;
  importedCount: number;
  skippedDuplicateCount: number;
  failedCount: number;
  errors: string[];
}

export interface LeadConvertRequest {
  existingCompanyId?: number | null;
  companyName?: string | null;
  industry?: string | null;
  createDeal: boolean;
  dealName?: string | null;
  dealAmount?: number | null;
}
