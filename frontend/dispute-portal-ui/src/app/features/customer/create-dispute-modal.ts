import { Component, inject, input, output, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { CreateDisputeRequest, Dispute, Transaction } from '../../core/api.models';
import { DisputeApiService } from '../../core/dispute-api.service';

@Component({
  selector: 'app-create-dispute-modal',
  imports: [CurrencyPipe],
  templateUrl: './create-dispute-modal.html',
  styleUrl: './create-dispute-modal.css',
})
export class CreateDisputeModalComponent {
  private readonly disputeApi = inject(DisputeApiService);

  readonly transaction = input.required<Transaction>();
  readonly closed = output<void>();
  readonly created = output<Dispute>();
  protected readonly reasonCodes = signal<{ value: string; label: string }[]>([]);
  protected readonly error = signal('');
  protected readonly isSubmitting = signal(false);

  constructor() {
    this.disputeApi.getMetadata().subscribe({
      next: (metadata) => this.reasonCodes.set(metadata.reasonCodes),
      error: () => this.error.set('Could not load dispute reasons. Please close and try again.'),
    });
  }

  protected submit(
    event: SubmitEvent,
    reasonCode: string,
    description: string,
    disputedAmount: string,
  ): void {
    event.preventDefault();
    const trimmedDescription = description.trim();
    if (trimmedDescription.length < 10) {
      this.error.set('Please provide at least 10 characters describing the dispute.');
      return;
    }

    this.error.set('');
    this.isSubmitting.set(true);
    const request: CreateDisputeRequest = {
      transactionId: this.transaction().id,
      reasonCode,
      description: trimmedDescription,
      ...(disputedAmount ? { disputedAmount: Number(disputedAmount) } : {}),
    };

    this.disputeApi.createDispute(request, crypto.randomUUID()).subscribe({
      next: (dispute) => {
        this.isSubmitting.set(false);
        this.created.emit(dispute);
        this.closed.emit();
      },
      error: () => {
        this.isSubmitting.set(false);
        this.error.set('Could not submit this dispute. Review the details and try again.');
      },
    });
  }
}
