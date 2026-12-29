import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  AddCampaignMembersRequest,
  CampaignMemberResponse,
  CampaignMemberStatus,
  CampaignResponse,
  CampaignStatus,
  CampaignSummaryResponse,
  CampaignType,
  CreateCampaignRequest,
  UpdateCampaignRequest
} from '../models/campaign.model';

@Injectable({
  providedIn: 'root'
})
export class CampaignService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/campaigns`;

  getCampaigns(
    page: number = 0,
    size: number = environment.defaultPageSize,
    search?: string,
    status?: CampaignStatus | '',
    campaignType?: CampaignType | ''
  ): Observable<ApiResponse<PagedResponse<CampaignResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (search && search.trim()) params = params.set('search', search.trim());
    if (status) params = params.set('status', status);
    if (campaignType) params = params.set('campaignType', campaignType);

    return this.http.get<ApiResponse<PagedResponse<CampaignResponse>>>(this.baseUrl, { params });
  }

  getSummary(): Observable<ApiResponse<CampaignSummaryResponse>> {
    return this.http.get<ApiResponse<CampaignSummaryResponse>>(`${this.baseUrl}/summary`);
  }

  createCampaign(request: CreateCampaignRequest): Observable<ApiResponse<CampaignResponse>> {
    return this.http.post<ApiResponse<CampaignResponse>>(this.baseUrl, request);
  }

  updateCampaign(id: number, request: UpdateCampaignRequest): Observable<ApiResponse<CampaignResponse>> {
    return this.http.put<ApiResponse<CampaignResponse>>(`${this.baseUrl}/${id}`, request);
  }

  updateStatus(id: number, status: CampaignStatus): Observable<ApiResponse<CampaignResponse>> {
    return this.http.patch<ApiResponse<CampaignResponse>>(`${this.baseUrl}/${id}/status`, { status });
  }

  launchCampaign(id: number): Observable<ApiResponse<CampaignResponse>> {
    return this.http.post<ApiResponse<CampaignResponse>>(`${this.baseUrl}/${id}/launch`, {});
  }

  deleteCampaign(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.baseUrl}/${id}`);
  }

  getMembers(
    campaignId: number,
    page: number = 0,
    size: number = 25,
    status?: CampaignMemberStatus | ''
  ): Observable<ApiResponse<PagedResponse<CampaignMemberResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());
    if (status) params = params.set('status', status);

    return this.http.get<ApiResponse<PagedResponse<CampaignMemberResponse>>>(
      `${this.baseUrl}/${campaignId}/members`,
      { params }
    );
  }

  addMembers(
    campaignId: number,
    request: AddCampaignMembersRequest
  ): Observable<ApiResponse<CampaignMemberResponse[]>> {
    return this.http.post<ApiResponse<CampaignMemberResponse[]>>(
      `${this.baseUrl}/${campaignId}/members`,
      request
    );
  }

  updateMemberStatus(
    campaignId: number,
    memberId: number,
    memberStatus: CampaignMemberStatus,
    notes?: string
  ): Observable<ApiResponse<CampaignMemberResponse>> {
    return this.http.patch<ApiResponse<CampaignMemberResponse>>(
      `${this.baseUrl}/${campaignId}/members/${memberId}/status`,
      { memberStatus, notes }
    );
  }

  removeMember(campaignId: number, memberId: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.baseUrl}/${campaignId}/members/${memberId}`);
  }
}
