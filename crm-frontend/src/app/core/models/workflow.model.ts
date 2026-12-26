export type WorkflowTriggerType =
  | 'LEAD_CREATED'
  | 'LEAD_STATUS_CHANGED'
  | 'DEAL_STAGE_CHANGED'
  | 'INVOICE_OVERDUE';

export type WorkflowActionType = 'SEND_NOTIFICATION' | 'LOG_AUDIT';

export interface WorkflowRuleRequest {
  name: string;
  description?: string | null;
  triggerType: WorkflowTriggerType;
  conditionField?: string | null;
  conditionValue?: string | null;
  actionType: WorkflowActionType;
  actionTargetUserId?: number | null;
  actionMessage?: string | null;
  isActive?: boolean;
}

export interface WorkflowRule {
  id: number;
  name: string;
  description: string | null;
  triggerType: WorkflowTriggerType;
  conditionField: string | null;
  conditionValue: string | null;
  actionType: WorkflowActionType;
  actionTargetUserId: number | null;
  actionTargetUserName: string | null;
  actionMessage: string | null;
  isActive: boolean;
  createdById: number | null;
  createdByName: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface WorkflowExecutionLog {
  id: number;
  ruleId: number;
  ruleName: string;
  triggerType: WorkflowTriggerType;
  entityType: string;
  entityId: number | null;
  status: string;
  details: string | null;
  executedAt: string;
}
