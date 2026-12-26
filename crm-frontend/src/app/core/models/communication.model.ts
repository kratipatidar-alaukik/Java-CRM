export type CommunicationChannel = 'WHATSAPP' | 'EMAIL' | 'SMS' | 'PHONE';
export type MessageDirection = 'OUTBOUND' | 'INBOUND';
export type DeliveryStatus = 'PENDING' | 'SENT' | 'DELIVERED' | 'READ' | 'FAILED' | 'RECEIVED';
export type WebhookProcessingStatus = 'PROCESSED' | 'DUPLICATE_IGNORED' | 'REJECTED_SIGNATURE' | 'FAILED';

export interface SendCommunicationRequest {
  channel: CommunicationChannel;
  recipientAddress: string;
  subject?: string | null;
  body: string;
  durationSeconds?: number | null;
  templateName?: string | null;
  templateLanguage?: string | null;
  contactId?: number | null;
  leadId?: number | null;
  dealId?: number | null;
}

export interface InboundWebhookPayload {
  externalEventId?: string;
  providerMessageId?: string;
  channel: CommunicationChannel;
  senderAddress: string;
  recipientAddress?: string;
  subject?: string;
  body: string;
  contactId?: number | null;
  assignedToId?: number | null;
}

export interface DeliveryReceiptWebhookRequest {
  externalEventId?: string;
  providerMessageId: string;
  status: DeliveryStatus;
  errorMessage?: string;
}

export interface CommunicationMessageResponse {
  id: number;
  channel: CommunicationChannel;
  direction: MessageDirection;
  status: DeliveryStatus;
  recipientAddress: string;
  senderAddress?: string;
  subject?: string;
  body: string;
  durationSeconds?: number;
  providerMessageId?: string;
  idempotencyKey?: string;
  webhookSignatureValid?: boolean;
  errorMessage?: string;
  contactId?: number;
  contactName?: string;
  leadId?: number;
  leadName?: string;
  dealId?: number;
  dealName?: string;
  assignedToId?: number;
  assignedToName?: string;
  sentById?: number;
  sentByName?: string;
  dispatchedAt?: string;
  deliveredAt?: string;
  readAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface CommunicationSummaryResponse {
  totalMessages: number;
  outboundCount: number;
  inboundCount: number;
  deliveredOrReadCount: number;
  failedCount: number;
  whatsappCount: number;
  emailCount: number;
  smsCount: number;
  phoneCount: number;
  gatewayMode: string;
}

export interface WebhookLogResponse {
  id: number;
  provider: string;
  eventType: string;
  externalEventId?: string;
  signatureValid: boolean;
  processingStatus: WebhookProcessingStatus;
  errorDetail?: string;
  createdAt: string;
}
