import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, Country, CountryRequest } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class CountryService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/countries`;

  getCountries(activeOnly?: boolean): Observable<Country[]> {
    let params = new HttpParams();
    if (activeOnly !== undefined) {
      params = params.set('activeOnly', activeOnly);
    }

    return this.http
      .get<ApiResponse<Country[]>>(this.baseUrl, { params })
      .pipe(map((res) => res.data));
  }

  getCountryById(id: number): Observable<Country> {
    return this.http
      .get<ApiResponse<Country>>(`${this.baseUrl}/${id}`)
      .pipe(map((res) => res.data));
  }

  createCountry(payload: CountryRequest): Observable<Country> {
    return this.http
      .post<ApiResponse<Country>>(this.baseUrl, payload)
      .pipe(map((res) => res.data));
  }

  updateCountry(id: number, payload: CountryRequest): Observable<Country> {
    return this.http
      .put<ApiResponse<Country>>(`${this.baseUrl}/${id}`, payload)
      .pipe(map((res) => res.data));
  }

  deleteCountry(id: number): Observable<string> {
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
