export type Gender = 'MALE' | 'FEMALE' | 'OTHER';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
  path: string;
}

export interface PagedResponse<T> {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface ErrorDetails {
  timestamp: string;
  status: number;
  errorCode: string;
  message: string;
  path: string;
  validationErrors?: Record<string, string>;
}

export interface User {
  id: number;
  name: string;
  age: number;
  address: string;
  mobileNumber: string;
  email: string;
  gender: Gender;
  hobbies: string[];
  createdAt: string;
  updatedAt: string;
}

export interface UserRequest {
  name: string;
  age: number;
  address: string;
  mobileNumber: string;
  email: string;
  password: string;
  gender: Gender;
  hobbies: string[];
}

export interface UserPatchRequest {
  name?: string;
  age?: number;
  address?: string;
  mobileNumber?: string;
  email?: string;
  password?: string;
  gender?: Gender;
  hobbies?: string[];
}

export interface AuthRequest {
  email: string;
  password: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  refreshExpiresIn: number;
  user: User;
}

export interface Country {
  id: number;
  name: string;
  code: string;
  phoneCode: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CountryRequest {
  name: string;
  code: string;
  phoneCode: string;
  active: boolean;
}

export interface StateItem {
  id: number;
  name: string;
  code: string;
  countryId: number;
  countryName: string;
  countryCode: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface StateRequest {
  name: string;
  code: string;
  countryId: number;
  active: boolean;
}
