import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { AuthTokenResponse } from '../models/api.models';
import { API_ENDPOINTS } from './api.config';

@Injectable({ providedIn: 'root' })
export class AuthApiService {
  private readonly http = inject(HttpClient);

  // Angular's dev proxy forwards these four paths to Auth Service on port 9000.
  requestLoginOtp(email: string, password: string) {
    return this.http.post<{ message: string }>(
      API_ENDPOINTS.login, { email, password }, { timeout: 30000 });
  }

  verifyLoginOtp(email: string, otp: string) {
    return this.http.post<AuthTokenResponse>(
      API_ENDPOINTS.verifyOtp, { email, otp }, { timeout: 15000 });
  }

  forgotPassword(email: string) {
    return this.http.post<{ message: string }>(
      '/api/v1/auth/forgot-password', { email }, { timeout: 30000 });
  }

  resetPassword(email: string, otp: string, newPassword: string) {
    return this.http.post<{ message: string }>(
      '/api/v1/auth/reset-password', { email, otp, newPassword }, { timeout: 15000 });
  }
}
