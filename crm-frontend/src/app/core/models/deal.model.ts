export type DealStage = 'NEW' | 'CONTACTED' | 'QUALIFIED' | 'PROPOSAL' | 'NEGOTIATION' | 'WON' | 'LOST';

export interface Deal {
  id: number;
  name: string;
  companyId: number | null;
  companyName?: string | null;
  contactId: number | null;
  contactName?: string | null;
  leadId: number | null;
  assignedToId: number | null;
  assignedToName?: string | null;
  stage: DealStage;
  amount: number;
  probability: number;
  expectedCloseDate: string | null;
  notes: string | null;
  isArchived: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface DealRequest {
  name: string;
  companyId?: number | null;
  contactId?: number | null;
  leadId?: number | null;
  assignedToId?: number | null;
  stage: DealStage;
  amount: number;
  probability: number;
  expectedCloseDate?: string | null;
  notes?: string | null;
}

export interface PipelineSummary {
  stage: DealStage;
  dealCount: number;
  totalValue: number;
}

export interface DealStageHistory {
  id: number;
  fromStage?: DealStage | null;
  toStage: DealStage;
  changedByName?: string | null;
  notes?: string | null;
  changedAt: string;
}
