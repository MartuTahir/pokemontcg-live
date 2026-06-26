import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';

export interface UpdateUsernameRequest {
  username: string;
}

export interface UserResponse {
  id: number;
  username: string;
}

/**
 * Calls the users profile endpoints (`/api/v1/users/me`).
 * JWT is attached automatically by the auth interceptor.
 */
@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/api/v1/users`;

  changeUsername(newUsername: string): Observable<UserResponse> {
    return this.http.patch<UserResponse>(`${this.baseUrl}/me`, {
      username: newUsername,
    } satisfies UpdateUsernameRequest);
  }
}
