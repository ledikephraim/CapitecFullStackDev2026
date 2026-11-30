import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnChanges, OnInit, inject, input, output, signal } from '@angular/core';
import { DisputeDetail, Transaction } from '../../../core/api.models';
import { AuthService } from '../../../auth/auth.service';
import { DisputeApiService } from '../../../core/dispute-api.service';
import { TransactionApiService } from '../../../core/transaction-api.service';
import { DisputeTimelineComponent } from '../dispute-timeline/dispute-timeline';
import { StatusBadgeComponent } from '../status-badge/status-badge';

@Component({
  selector: 'app-dispute-detail-drawer',
  imports: [CurrencyPipe, DatePipe, DisputeTimelineComponent, StatusBadgeComponent],
  templateUrl: './dispute-detail-drawer.html',
  styleUrl: './dispute-detail-drawer.css',
})
export class DisputeDetailDrawerComponent implements OnInit, OnChanges {
  private readonly disputeApi = inject(DisputeApiService);
  private readonly transactionApi = inject(TransactionApiService);
  private readonly authService = inject(AuthService);

  readonly disputeId = input.required<string>();
  readonly closed = output<void>();
  protected readonly detail = signal<DisputeDetail | null>(null);
  protected readonly transaction = signal<Transaction | null>(null);
  protected readonly isLoading = signal(true);
  protected readonly error = signal('');
  protected readonly isAgent = this.authService.isAgent;

  private initialized = false;

  ngOnInit(): void {
    this.initialized = true;
    this.loadDetail();
  }

  ngOnChanges(): void {
    if (this.initialized) {
      this.loadDetail();
    }
  }

  private loadDetail(): void {
    const id = this.disputeId();
    this.isLoading.set(true);
    this.error.set('');
    this.disputeApi.getDetail(id).subscribe({
      next: (detail) => {
        this.detail.set(detail);
        this.transactionApi.getTransaction(detail.dispute.transactionId).subscribe({
          next: (transaction) => this.transaction.set(transaction),
        });
      },
      error: () => this.error.set('Could not load dispute details. Please try again.'),
      complete: () => this.isLoading.set(false),
    });
  }
}
