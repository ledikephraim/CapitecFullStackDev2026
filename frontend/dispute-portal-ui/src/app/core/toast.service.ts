import { Injectable, signal } from '@angular/core';

export interface ToastMessage {
  id: number;
  text: string;
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  private nextId = 0;
  private readonly currentToasts = signal<ToastMessage[]>([]);
  readonly toasts = this.currentToasts.asReadonly();

  show(text: string): void {
    const toast = { id: this.nextId++, text };
    this.currentToasts.update((toasts) => [...toasts, toast]);
  }

  dismiss(id: number): void {
    this.currentToasts.update((toasts) => toasts.filter((toast) => toast.id !== id));
  }
}
