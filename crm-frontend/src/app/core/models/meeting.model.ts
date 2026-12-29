export type MeetingType =
  | 'IN_PERSON'
  | 'VIDEO_CALL'
  | 'PHONE_CALL'
  | 'DEMO'
  | 'DISCOVERY'
  | 'FOLLOW_UP';

export type MeetingStatus =
  | 'SCHEDULED'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'RESCHEDULED'
  | 'NO_SHOW';

export type ParticipantStatus =
  | 'INVITED'
  | 'ACCEPTED'
  | 'DECLINED'
  | 'TENTATIVE';

export interface MeetingParticipantRequest {
  userId?: number | null;
  contactId?: number | null;
  externalEmail?: string | null;
  externalName?: string | null;
  isRequired?: boolean;
}

export interface MeetingParticipantResponse {
  id: number;
  userId?: number | null;
  userName?: string | null;
  userEmail?: string | null;
  contactId?: number | null;
  contactName?: string | null;
  externalEmail?: string | null;
  externalName?: string | null;
  rsvpStatus: ParticipantStatus;
  isRequired: boolean;
}

export interface CreateMeetingRequest {
  title: string;
  description?: string;
  meetingType: MeetingType;
  startTime: string;
  endTime: string;
  location?: string;
  meetingLink?: string;
  agenda?: string;
  reminderMinutesBefore?: number;
  organizerId?: number | null;
  contactId?: number | null;
  leadId?: number | null;
  dealId?: number | null;
  participants?: MeetingParticipantRequest[];
}

export interface UpdateMeetingRequest extends CreateMeetingRequest {
  status: MeetingStatus;
  outcomeNotes?: string;
}

export interface MeetingStatusUpdateRequest {
  status: MeetingStatus;
  outcomeNotes?: string;
}

export interface ParticipantRsvpRequest {
  rsvpStatus: ParticipantStatus;
}

export interface MeetingResponse {
  id: number;
  title: string;
  description?: string | null;
  meetingType: MeetingType;
  status: MeetingStatus;
  startTime: string;
  endTime: string;
  location?: string | null;
  meetingLink?: string | null;
  agenda?: string | null;
  outcomeNotes?: string | null;
  reminderMinutesBefore?: number | null;
  reminderSent: boolean;
  organizerId: number;
  organizerName: string;
  contactId?: number | null;
  contactName?: string | null;
  leadId?: number | null;
  dealId?: number | null;
  participants: MeetingParticipantResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface MeetingSummaryResponse {
  totalMeetings: number;
  todayMeetings: number;
  scheduledMeetings: number;
  completedMeetings: number;
  cancelledMeetings: number;
}

export interface CalendarEventResponse {
  eventKey: string;
  sourceId: number;
  eventType: 'MEETING' | 'TASK' | 'FOLLOW_UP';
  title: string;
  subtitle?: string | null;
  status: string;
  startTime: string;
  endTime: string;
  ownerId?: number | null;
  ownerName?: string | null;
  contactId?: number | null;
  contactName?: string | null;
  locationOrLink?: string | null;
}
