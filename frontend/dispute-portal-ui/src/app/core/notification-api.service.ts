import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface PortalNotification {
  id: string;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class NotificationApiService {
  private readonly http = inject(HttpClient);

  getUnreadCount(): Observable<{ unreadCount: number }> {
    return this.http.get<{ unreadCount: number }>(`${environment.apiUrls.notification}/unread-count`);
  }

  getNotifications(): Observable<PortalNotification[]> {
    return this.http.get<PortalNotification[]>(environment.apiUrls.notification);
  }

  markRead(id: string): Observable<void> {
    return this.http.patch<void>(
      `${environment.apiUrls.notification}/${encodeURIComponent(id)}/read`,
      {},
    );
  }
}
