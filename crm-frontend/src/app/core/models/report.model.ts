import { Role } from './user.model';

export interface ReportBreakdownItem {
  label: string;
  count: number;
  amount: number;
}

export interface LeadReportResponse {
  startDate: string | null;
  endDate: string | null;
  totalLeads: number;
  newLeads: number;
  contactedLeads: number;
  qualifiedLeads: number;
  convertedLeads: number;
  lostLeads: number;
  conversionRatePercent: number;
  byStatus: ReportBreakdownItem[];
  bySource: ReportBreakdownItem[];
}

export interface SalesReportResponse {
  startDate: string | null;
  endDate: string | null;
  totalDeals: number;
  openDeals: number;
  wonDeals: number;
  lostDeals: number;
  winRatePercent: number;
  openPipelineValue: number;
  wonRevenue: number;
  averageWonDealSize: number;
  byStage: ReportBreakdownItem[];
}

export interface EmployeeReportResponse {
  userId: number;
  fullName: string;
  email: string;
  role: Role;
  leadsAssigned: number;
  leadsConverted: number;
  dealsAssigned: number;
  dealsWon: number;
  wonRevenue: number;
  invoicesCreated: number;
}

export interface BillingReportResponse {
  startDate: string | null;
  endDate: string | null;
  totalQuotations: number;
  acceptedQuotations: number;
  totalInvoices: number;
  paidInvoices: number;
  overdueInvoices: number;
  totalInvoicedAmount: number;
  totalCollectedAmount: number;
  totalOutstandingAmount: number;
}
