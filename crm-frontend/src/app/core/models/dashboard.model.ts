export type DashboardRole = 'SUPER_ADMIN' | 'ADMIN' | 'TEAM_LEAD' | 'EMPLOYEE';

export interface KpiResponse {
  totalLeads: number;
  convertedLeads: number;
  conversionRatePercent: number;
  totalCompanies: number;
  totalDeals: number;
  wonDeals: number;
  wonRevenue: number;
  pipelineValue: number;
  totalInvoiced: number;
  collectedRevenue: number;
  pendingTasks: number;
  upcomingMeetings: number;
}

export interface ChartSeriesResponse {
  labels: string[];
  counts: number[];
  values: number[];
}

export interface EmployeePerformanceResponse {
  userId: number;
  fullName: string;
  role: DashboardRole;
  leadsHandled: number;
  convertedLeads: number;
  dealsWon: number;
  wonRevenue: number;
}

export interface RecentActivityResponse {
  id: number;
  actorName: string;
  action: string;
  entityType: string;
  entityId: number | null;
  createdAt: string;
}

export interface DashboardResponse {
  role: DashboardRole;
  scopeLabel: string;
  kpis: KpiResponse;
  leadsByStatus: ChartSeriesResponse;
  leadsBySource: ChartSeriesResponse;
  pipelineByStage: ChartSeriesResponse;
  topPerformers: EmployeePerformanceResponse[];
  recentActivities: RecentActivityResponse[];
}
