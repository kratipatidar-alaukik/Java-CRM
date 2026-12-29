export type CampaignType =
  | 'EMAIL'
  | 'WHATSAPP'
  | 'SMS'
  | 'SOCIAL_MEDIA'
  | 'WEBINAR'
  | 'EVENT'
  | 'MULTI_CHANNEL';

export type CampaignStatus =
  | 'DRAFT'
  | 'SCHEDULED'
  | 'ACTIVE'
  | 'PAUSED'
  | 'COMPLETED'
  | 'CANCELLED';

export type CampaignMemberStatus =
  | 'TARGETED'
  | 'SENT'
  | 'OPENED'
  | 'CLICKED'
  | 'RESPONDED'
  | 'CONVERTED'
  | 'BOUNCED'
  | 'UNSUBSCRIBED';

export interface CampaignMetricsResponse {
  totalMembers: number;
  sentCount: number;
  openedCount: number;
  respondedCount: number;
  convertedCount: number;
  conversionRatePercent: number;
  roiPercent: number;
}

export interface CampaignResponse {
  id: number;
  name: string;
  description?: string | null;
  campaignType: CampaignType;
  status: CampaignStatus;
  subjectLine?: string | null;
  contentBody?: string | null;
  startDate?: string | null;
  endDate?: string | null;
  budgetAmount: number;
  actualCost: number;
  expectedRevenue: number;
  ownerId: number;
  ownerName: string;
  createdById: number;
  createdByName: string;
  metrics: CampaignMetricsResponse;
  createdAt: string;
  updatedAt: string;
}

export interface CreateCampaignRequest {
  name: string;
  description?: string;
  campaignType: CampaignType;
  subjectLine?: string;
  contentBody?: string;
  startDate?: string | null;
  endDate?: string | null;
  budgetAmount?: number;
  actualCost?: number;
  expectedRevenue?: number;
  ownerId?: number | null;
}

export interface UpdateCampaignRequest extends CreateCampaignRequest {
  status: CampaignStatus;
}

export interface CampaignSummaryResponse {
  totalCampaigns: number;
  activeCampaigns: number;
  draftCampaigns: number;
  completedCampaigns: number;
  totalBudget: number;
  totalExpectedRevenue: number;
}

export interface CampaignMemberResponse {
  id: number;
  campaignId: number;
  contactId?: number | null;
  contactName?: string | null;
  leadId?: number | null;
  recipientName?: string | null;
  recipientEmail?: string | null;
  recipientPhone?: string | null;
  memberStatus: CampaignMemberStatus;
  sentAt?: string | null;
  respondedAt?: string | null;
  notes?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ExternalRecipientRequest {
  recipientName?: string;
  recipientEmail?: string;
  recipientPhone?: string;
  leadId?: number | null;
  notes?: string;
}

export interface AddCampaignMembersRequest {
  contactIds?: number[];
  externalRecipients?: ExternalRecipientRequest[];
}
