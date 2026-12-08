export type CompanySize = 'STARTUP' | 'SMALL' | 'MEDIUM' | 'ENTERPRISE';

export interface Company {
  id: number;
  name: string;
  industry: string | null;
  website: string | null;
  email: string | null;
  phone: string | null;
  address: string | null;
  city: string | null;
  country: string | null;
  companySize: CompanySize | null;
  businessDetails: string | null;
  ownerId: number | null;
  ownerName: string | null;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CompanySummary {
  id: number;
  name: string;
  industry: string | null;
}

export interface CompanyRequest {
  name: string;
  industry?: string | null;
  website?: string | null;
  email?: string | null;
  phone?: string | null;
  address?: string | null;
  city?: string | null;
  country?: string | null;
  companySize?: CompanySize | null;
  businessDetails?: string | null;
  ownerId?: number | null;
}