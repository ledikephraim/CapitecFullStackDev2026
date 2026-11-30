import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  CreateDisputeRequest,
  Dispute,
  DisputeDetail,
  DisputeFilters,
  DisputeMetadata,
  PagedResponse,
} from './api.models';

function toParams(filters: object): HttpParams {
  let params = new HttpParams();
  for (const [key, value] of Object.entries(filters)) {
    if (
      (typeof value === 'string' && value !== '')
      || typeof value === 'number'
      || typeof value === 'boolean'
    ) {
      params = params.set(key, String(value));
    }
  }
  return params;
}

@Injectable({ providedIn: 'root' })
export class DisputeApiService {
  private readonly http = inject(HttpClient);

  getCustomerDisputes(filters: DisputeFilters = {}): Observable<PagedResponse<Dispute>> {
    return this.http.get<PagedResponse<Dispute>>(environment.apiUrls.dispute, {
      params: toParams(filters),
    });
  }

  getAgentQueue(filters: DisputeFilters = {}): Observable<PagedResponse<Dispute>> {
    return this.http.get<PagedResponse<Dispute>>(`${environment.apiUrls.dispute}/queue`, {
      params: toParams(filters),
    });
  }

  getDetail(id: string): Observable<DisputeDetail> {
    return this.http.get<DisputeDetail>(
      `${environment.apiUrls.dispute}/${encodeURIComponent(id)}`,
    );
  }

  getMetadata(): Observable<DisputeMetadata> {
    return this.http.get<DisputeMetadata>(`${environment.apiUrls.dispute}/metadata`);
  }

  createDispute(request: CreateDisputeRequest, idempotencyKey: string): Observable<Dispute> {
    return this.http.post<Dispute>(environment.apiUrls.dispute, request, {
      headers: new HttpHeaders({ 'Idempotency-Key': idempotencyKey }),
    });
  }

  claim(id: string): Observable<DisputeDetail> {
    return this.http.post<DisputeDetail>(
      `${environment.apiUrls.dispute}/${encodeURIComponent(id)}/claim`,
      {},
    );
  }

  unclaim(id: string): Observable<DisputeDetail> {
    return this.http.post<DisputeDetail>(
      `${environment.apiUrls.dispute}/${encodeURIComponent(id)}/unclaim`,
      {},
    );
  }

  updateStatus(id: string, newStatus: 'APPROVED' | 'REJECTED', resolutionNotes: string): Observable<DisputeDetail> {
    return this.http.patch<DisputeDetail>(
      `${environment.apiUrls.dispute}/${encodeURIComponent(id)}/status`,
      { newStatus, resolutionNotes },
    );
  }
}
