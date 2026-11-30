import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Account,
  CreateAccountRequest,
  PagedResponse,
  Transaction,
  TransactionFilters,
  TransactionMetadata,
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
export class TransactionApiService {
  private readonly http = inject(HttpClient);

  getAccounts(): Observable<Account[]> {
    return this.http.get<Account[]>(`${environment.apiUrls.transaction}/accounts`);
  }

  createAccount(request: CreateAccountRequest): Observable<Account> {
    return this.http.post<Account>(`${environment.apiUrls.transaction}/accounts`, request);
  }

  getTransactions(filters: TransactionFilters = {}): Observable<PagedResponse<Transaction>> {
    return this.http.get<PagedResponse<Transaction>>(`${environment.apiUrls.transaction}/transactions`, {
      params: toParams(filters),
    });
  }

  getTransaction(id: string): Observable<Transaction> {
    return this.http.get<Transaction>(
      `${environment.apiUrls.transaction}/transactions/${encodeURIComponent(id)}`,
    );
  }

  getMetadata(): Observable<TransactionMetadata> {
    return this.http.get<TransactionMetadata>(
      `${environment.apiUrls.transaction}/transactions/metadata`,
    );
  }
}
