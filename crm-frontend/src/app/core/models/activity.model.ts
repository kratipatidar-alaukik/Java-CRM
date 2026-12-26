export type ActivityType =
  | 'CALL'
  | 'EMAIL'
  | 'MEETING'
  | 'NOTE'
  | 'TASK'
  | 'FOLLOW_UP'
  | 'WHATSAPP'
  | 'SMS'
  | 'DEAL_STAGE_CHANGE'
  | 'SYSTEM';

export type ActivityDirection = 'INBOUND' | 'OUTBOUND' | 'INTERNAL';

export interface CreateActivityRequest {
  activityType: ActivityType;
  direction?: ActivityDirection | null;
  subject: string;
  description?: string;
  outcome?: string;
  durationMinutes?: number | null;
  occurredAt?: string;
  isPinned?: boolean;
  contactId?: number | null;
  companyId?: number | null;
  leadId?: number | null;
  dealId?: number | null;
  taskId?: number | null;
  meetingId?: number | null;
}

export interface UpdateActivityRequest extends CreateActivityRequest {
  occurredAt: string;
}

export interface ActivityCommentRequest {
  body: string;
}

export interface ActivityCommentResponse {
  id: number;
  activityId: number;
  authorId: number;
  authorName: string;
  body: string;
  createdAt: string;
  updatedAt: string;
}

export interface ActivityResponse {
  id: number;
  activityType: ActivityType;
  direction?: ActivityDirection | null;
  subject: string;
  description?: string | null;
  outcome?: string | null;
  durationMinutes?: number | null;
  occurredAt: string;
  isPinned: boolean;
  contactId?: number | null;
  contactName?: string | null;
  companyId?: number | null;
  leadId?: number | null;
  dealId?: number | null;
  taskId?: number | null;
  taskTitle?: string | null;
  meetingId?: number | null;
  meetingTitle?: string | null;
  performedById: number;
  performedByName: string;
  comments: ActivityCommentResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface ActivitySummaryResponse {
  totalActivities: number;
  callCount: number;
  emailCount: number;
  meetingCount: number;
  noteCount: number;
  pinnedCount: number;
}

export interface TimelineItemResponse {
  itemKey: string;
  sourceType: 'ACTIVITY' | 'TASK' | 'FOLLOW_UP' | 'MEETING';
  sourceId: number;
  category: string;
  title: string;
  description?: string | null;
  statusOrOutcome?: string | null;
  occurredAt: string;
  actorId?: number | null;
  actorName?: string | null;
  contactId?: number | null;
  contactName?: string | null;
  leadId?: number | null;
  dealId?: number | null;
  pinned: boolean;
}
