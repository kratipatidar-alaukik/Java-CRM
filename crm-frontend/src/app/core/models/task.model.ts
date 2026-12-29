export type TaskStatus = 'PENDING' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type TaskPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';
export type FollowUpType = 'CALL' | 'EMAIL' | 'MEETING' | 'WHATSAPP' | 'OTHER';

export interface TaskResponse {
  id: number;
  title: string;
  description?: string;
  assigneeId: number;
  assigneeName: string;
  createdById: number;
  createdByName: string;
  leadId?: number | null;
  contactId?: number | null;
  contactName?: string;
  dealId?: number | null;
  status: TaskStatus;
  priority: TaskPriority;
  dueDate: string;
  completedAt?: string;
  overdue: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateTaskRequest {
  title: string;
  description?: string;
  assigneeId?: number | null;
  leadId?: number | null;
  contactId?: number | null;
  dealId?: number | null;
  priority: TaskPriority;
  dueDate: string;
}

export type UpdateTaskRequest = CreateTaskRequest;

export interface FollowUpResponse {
  id: number;
  type: FollowUpType;
  notes?: string;
  scheduledAt: string;
  completedAt?: string;
  leadId?: number | null;
  contactId?: number | null;
  contactName?: string;
  dealId?: number | null;
  assignedToId: number;
  assignedToName: string;
  createdById: number;
  createdByName: string;
  createdAt: string;
  updatedAt: string;
}

export interface FollowUpRequest {
  type: FollowUpType;
  notes?: string;
  scheduledAt: string;
  leadId?: number | null;
  contactId?: number | null;
  dealId?: number | null;
  assignedToId?: number | null;
}
