export interface AiChatRequest {
  message: string;
  context?: string;
  excludeQuestions?: string[];
}

export interface AiChatResponse {
  answer: string;
  scopeApplied: string;
  providerMode: string;
  suggestions: string[];
}

export interface LeadScoreResponse {
  leadId: number;
  leadName: string;
  score: number;
  tier: 'HOT' | 'WARM' | 'COLD' | string;
  factors: string[];
  recommendation: string;
  providerMode: string;
}

export interface FollowUpSuggestionResponse {
  entityType: string;
  entityId: number;
  entityTitle: string;
  suggestedAction: string;
  suggestedTiming: string;
  priority: string;
  reasoning: string;
  providerMode: string;
}

export interface EmailDraftRequest {
  contactId?: number | null;
  leadId?: number | null;
  tone: string;
  intent: string;
}

export interface EmailDraftResponse {
  recipientName: string;
  recipientEmail: string;
  subject: string;
  body: string;
  disclaimer: string;
  providerMode: string;
}

export interface AiSummaryResponse {
  entityType: string;
  entityId: number;
  title: string;
  summary: string;
  keyPoints: string[];
  actionItems: string[];
  providerMode: string;
}

export interface AiInteractionHistoryResponse {
  id: number;
  featureType: string;
  entityType?: string;
  entityId?: number;
  promptText: string;
  responseText: string;
  providerMode: string;
  createdAt: string;
}
