import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  ApiResponse,
  PagedResponse,
  User,
  UserPatchRequest,
  UserRequest
} from '../models/api.models';

export interface UserQueryParams {
  page: number;
  size: number;
  sortBy: string;
  sortDir: 'asc' | 'desc';
  search?: string;
}

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/users`;

  getUsers(query: UserQueryParams): Observable<PagedResponse<User>> {
    let params = new HttpParams()
      .set('page', query.page)
      .set('size', query.size)
      .set('sortBy', query.sortBy)
      .set('sortDir', query.sortDir);

    if (query.search && query.search.trim()) {
      params = params.set('search', query.search.trim());
    }

    return this.http
      .get<ApiResponse<PagedResponse<User>>>(this.baseUrl, { params })
      .pipe(map((res) => res.data));
  }

  getUserById(id: number): Observable<User> {
    return this.http
      .get<ApiResponse<User>>(`${this.baseUrl}/${id}`)
      .pipe(map((res) => res.data));
  }

  createUser(payload: UserRequest): Observable<User> {
    return this.http
      .post<ApiResponse<User>>(this.baseUrl, payload)
      .pipe(map((res) => res.data));
  }

  updateUser(id: number, payload: UserRequest): Observable<User> {
    return this.http
      .put<ApiResponse<User>>(`${this.baseUrl}/${id}`, payload)
      .pipe(map((res) => res.data));
  }

  patchUser(id: number, payload: UserPatchRequest): Observable<User> {
    return this.http
      .patch<ApiResponse<User>>(`${this.baseUrl}/${id}`, payload)
      .pipe(map((res) => res.data));
  }

  deleteUser(id: number): Observable<string> {
    return this.http
      .delete<ApiResponse<void>>(`${this.baseUrl}/${id}`)
      .pipe(map((res) => res.message));
  }
}
