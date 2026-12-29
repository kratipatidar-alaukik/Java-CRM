import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  CalendarEventResponse,
  CreateMeetingRequest,
  MeetingResponse,
  MeetingStatus,
  MeetingStatusUpdateRequest,
  MeetingSummaryResponse,
  MeetingType,
  ParticipantRsvpRequest,
  UpdateMeetingRequest
} from '../models/meeting.model';

@Injectable({
  providedIn: 'root'
})
export class MeetingService {
  private readonly http = inject(HttpClient);
  private readonly meetingsUrl = `${environment.apiBaseUrl}/meetings`;
  private readonly calendarUrl = `${environment.apiBaseUrl}/calendar`;

  getMeetings(
    page: number = 0,
    size: number = environment.defaultPageSize,
    search?: string,
    status?: MeetingStatus | '',
    meetingType?: MeetingType | '',
    sortDir: 'asc' | 'desc' = 'desc'
  ): Observable<ApiResponse<PagedResponse<MeetingResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())
      .set('sortBy', 'startTime')
      .set('sortDir', sortDir);

    if (search && search.trim()) params = params.set('search', search.trim());
    if (status) params = params.set('status', status);
    if (meetingType) params = params.set('meetingType', meetingType);

    return this.http.get<ApiResponse<PagedResponse<MeetingResponse>>>(this.meetingsUrl, { params });
  }

  getSummary(): Observable<ApiResponse<MeetingSummaryResponse>> {
    const params = new HttpParams().set('tzOffsetMinutes', String(new Date().getTimezoneOffset()));
    return this.http.get<ApiResponse<MeetingSummaryResponse>>(`${this.meetingsUrl}/summary`, { params });
  }

  getMeetingById(id: number): Observable<ApiResponse<MeetingResponse>> {
    return this.http.get<ApiResponse<MeetingResponse>>(`${this.meetingsUrl}/${id}`);
  }

  createMeeting(request: CreateMeetingRequest): Observable<ApiResponse<MeetingResponse>> {
    return this.http.post<ApiResponse<MeetingResponse>>(this.meetingsUrl, request);
  }

  updateMeeting(id: number, request: UpdateMeetingRequest): Observable<ApiResponse<MeetingResponse>> {
    return this.http.put<ApiResponse<MeetingResponse>>(`${this.meetingsUrl}/${id}`, request);
  }

  updateMeetingStatus(
    id: number,
    request: MeetingStatusUpdateRequest
  ): Observable<ApiResponse<MeetingResponse>> {
    return this.http.patch<ApiResponse<MeetingResponse>>(`${this.meetingsUrl}/${id}/status`, request);
  }

  updateParticipantRsvp(
    meetingId: number,
    participantId: number,
    request: ParticipantRsvpRequest
  ): Observable<ApiResponse<MeetingResponse>> {
    return this.http.patch<ApiResponse<MeetingResponse>>(
      `${this.meetingsUrl}/${meetingId}/participants/${participantId}/rsvp`,
      request
    );
  }

  deleteMeeting(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.meetingsUrl}/${id}`);
  }

  checkConflicts(
    startTime: string,
    endTime: string,
    organizerId?: number | null,
    excludeMeetingId?: number | null
  ): Observable<ApiResponse<MeetingResponse[]>> {
    let params = new HttpParams()
      .set('startTime', startTime)
      .set('endTime', endTime);

    if (organizerId) params = params.set('organizerId', organizerId.toString());
    if (excludeMeetingId) params = params.set('excludeMeetingId', excludeMeetingId.toString());

    return this.http.get<ApiResponse<MeetingResponse[]>>(`${this.meetingsUrl}/conflicts`, { params });
  }

  getCalendarEvents(
    from: string,
    to: string,
    includeTasks: boolean = true,
    includeFollowUps: boolean = true
  ): Observable<ApiResponse<CalendarEventResponse[]>> {
    const params = new HttpParams()
      .set('from', from)
      .set('to', to)
      .set('includeTasks', String(includeTasks))
      .set('includeFollowUps', String(includeFollowUps));

    return this.http.get<ApiResponse<CalendarEventResponse[]>>(`${this.calendarUrl}/events`, { params });
  }
}
