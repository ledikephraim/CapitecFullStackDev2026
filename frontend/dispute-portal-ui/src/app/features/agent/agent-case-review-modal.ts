import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnChanges, OnInit, inject, input, output, signal } from '@angular/core';
import { DisputeDetail, Transaction } from '../../core/api.models';
import { DisputeApiService } from '../../core/dispute-api.service';
import { TransactionApiService } from '../../core/transaction-api.service';
import { DisputeTimelineComponent } from '../../shared/components/dispute-timeline/dispute-timeline';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge';

@Component({
  selector: 'app-agent-case-review-modal',
  imports: [CurrencyPipe, DatePipe, DisputeTimelineComponent, StatusBadgeComponent],
  templateUrl: './agent-case-review-modal.html',
  styleUrl: './agent-case-review-modal.css',
})
export class AgentCaseReviewModalComponent implements OnInit, OnChanges {
  private readonly disputeApi = inject(DisputeApiService);
  private readonly transactionApi = inject(TransactionApiService);

  readonly disputeId = input.required<string>();
  readonly closed = output<boolean>();
  protected readonly detail = signal<DisputeDetail | null>(null);
  protected readonly transaction = signal<Transaction | null>(null);
  protected readonly isLoading = signal(true);
  protected readonly isSubmitting = signal(false);
  protected readonly error = signal('');
  protected readonly notesError = signal('');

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

  protected resolve(status: 'APPROVED' | 'REJECTED', notes: string): void {
    const trimmedNotes = notes.trim();
    if (!trimmedNotes) {
      this.notesError.set('Resolution notes are required.');
      return;
    }

    this.notesError.set('');
    this.error.set('');
    this.isSubmitting.set(true);
    this.disputeApi.updateStatus(this.disputeId(), status, trimmedNotes).subscribe({
      next: () => {
        this.isSubmitting.set(false);
        this.closed.emit(true);
      },
      error: () => {
        this.isSubmitting.set(false);
        this.error.set('Could not update this case. Please check the status and try again.');
      },
    });
  }

  protected release(): void {
    this.isSubmitting.set(true);
    this.disputeApi.unclaim(this.disputeId()).subscribe({
      next: () => {
        this.isSubmitting.set(false);
        this.closed.emit(true);
      },
      error: () => {
        this.isSubmitting.set(false);
        this.error.set('Could not release this case. Please try again.');
      },
    });
  }

  private loadDetail(): void {
    this.isLoading.set(true);
    this.error.set('');
    this.disputeApi.getDetail(this.disputeId()).subscribe({
      next: (detail) => {
        this.detail.set(detail);
        this.transactionApi.getTransaction(detail.dispute.transactionId).subscribe({
          next: (transaction) => this.transaction.set(transaction),
          error: () => this.error.set('Could not load transaction details for this case.'),
        });
      },
      error: () => {
        this.error.set('Could not load this case. Please try again.');
        this.isLoading.set(false);
      },
      complete: () => this.isLoading.set(false),
    });
  }
}
