import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { NotificationApiService, PortalNotification } from '../../../core/notification-api.service';

@Component({
  selector: 'app-notification-bell',
  imports: [DatePipe],
  templateUrl: './notification-bell.html',
  styleUrl: './notification-bell.css',
})
export class NotificationBellComponent implements OnInit {
  private readonly notificationApi = inject(NotificationApiService);

  protected readonly isOpen = signal(false);
  protected readonly unreadCount = signal(0);
  protected readonly notifications = signal<PortalNotification[]>([]);
  protected readonly error = signal('');
  protected readonly isLoading = signal(false);

  ngOnInit(): void {
    this.loadUnreadCount();
  }

  protected toggle(): void {
    this.isOpen.update((open) => !open);
    if (this.isOpen()) {
      this.loadNotifications();
    }
  }

  protected markRead(notification: PortalNotification): void {
    if (notification.read) {
      return;
    }

    this.notificationApi.markRead(notification.id).subscribe({
      next: () => {
        this.notifications.update((items) => items.map((item) => (
          item.id === notification.id ? { ...item, read: true } : item
        )));
        this.unreadCount.update((count) => Math.max(0, count - 1));
      },
      error: () => this.error.set('Could not update this notification.'),
    });
  }

  private loadNotifications(): void {
    if (this.isLoading()) {
      return;
    }

    this.isLoading.set(true);
    this.error.set('');
    this.notificationApi.getUnreadCount().subscribe({
      next: (response) => this.unreadCount.set(response.unreadCount),
      error: () => this.error.set('Notifications are unavailable right now.'),
    });
    this.notificationApi.getNotifications().subscribe({
      next: (notifications) => this.notifications.set(notifications),
      error: () => {
        this.error.set('Notifications are unavailable right now.');
        this.isLoading.set(false);
      },
      complete: () => this.isLoading.set(false),
    });
  }

  private loadUnreadCount(): void {
    this.notificationApi.getUnreadCount().subscribe({
      next: (response) => this.unreadCount.set(response.unreadCount),
      error: () => this.error.set('Notifications are unavailable right now.'),
    });
  }
}
