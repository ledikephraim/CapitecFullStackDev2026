import { Component, inject } from '@angular/core';
import { ToastService } from '../../../core/toast.service';

@Component({
  selector: 'app-toast-container',
  templateUrl: './toast-container.html',
  styleUrl: './toast-container.css',
})
export class ToastContainerComponent {
  protected readonly toasts = inject(ToastService).toasts;
  private readonly toastService = inject(ToastService);

  protected dismiss(id: number): void {
    this.toastService.dismiss(id);
  }
}
