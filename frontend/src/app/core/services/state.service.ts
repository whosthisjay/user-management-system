import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, StateItem, StateRequest } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class StateService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/states`;

  getStates(activeOnly?: boolean): Observable<StateItem[]> {
    let params = new HttpParams();
    if (activeOnly !== undefined) {
      params = params.set('activeOnly', activeOnly);
    }

    return this.http
      .get<ApiResponse<StateItem[]>>(this.baseUrl, { params })
      .pipe(map((res) => res.data));
  }

  getStatesByCountry(countryId: number, activeOnly?: boolean): Observable<StateItem[]> {
    let params = new HttpParams();
    if (activeOnly !== undefined) {
      params = params.set('activeOnly', activeOnly);
    }

    return this.http
      .get<ApiResponse<StateItem[]>>(`${this.baseUrl}/country/${countryId}`, { params })
      .pipe(map((res) => res.data));
  }

  createState(payload: StateRequest): Observable<StateItem> {
    return this.http
      .post<ApiResponse<StateItem>>(this.baseUrl, payload)
      .pipe(map((res) => res.data));
  }

  updateState(id: number, payload: StateRequest): Observable<StateItem> {
    return this.http
      .put<ApiResponse<StateItem>>(`${this.baseUrl}/${id}`, payload)
      .pipe(map((res) => res.data));
  }

  deleteState(id: number): Observable<string> {
    return this.http
      .delete<ApiResponse<void>>(`${this.baseUrl}/${id}`)
      .pipe(map((res) => res.message));
  }

  clearCache(): Observable<string> {
    return this.http
      .delete<ApiResponse<void>>(`${this.baseUrl}/cache`)
      .pipe(map((res) => res.message));
  }
}
