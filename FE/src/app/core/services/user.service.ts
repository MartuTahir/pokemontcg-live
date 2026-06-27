import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';

export interface UpdateUsernameRequest {
  username: string;
  currentPassword: string;
}

export interface UserResponse {
  id: number;
  username: string;
  avatar?: 'MALE' | 'FEMALE';
}

export interface UpdateAvatarRequest {
  avatar: 'MALE' | 'FEMALE';
  currentPassword: string;
}

export interface UpdatePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

/**
 * Calls the users profile endpoints (`/api/v1/users/me`).
 * JWT is attached automatically by the auth interceptor.
 */
@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/api/v1/users`;

  changeUsername(newUsername: string, currentPassword: string): Observable<UserResponse> {
    return this.http.patch<UserResponse>(`${this.baseUrl}/me`, {
      username: newUsername,
      currentPassword,
    } satisfies UpdateUsernameRequest);
  }

  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.patch<void>(`${this.baseUrl}/me/password`, {
      currentPassword,
      newPassword,
    } satisfies UpdatePasswordRequest);
  }

  changeAvatar(avatar: 'MALE' | 'FEMALE', currentPassword: string): Observable<UserResponse> {
    return this.http.patch<UserResponse>(`${this.baseUrl}/me/avatar`, {
      avatar,
      currentPassword,
    } satisfies UpdateAvatarRequest);
  }
}
