import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Dispute, PagedResponse } from '../../core/api.models';
import { DisputeApiService } from '../../core/dispute-api.service';
import { NavbarComponent } from '../../shared/components/navbar/navbar';
import { DisputeDetailDrawerComponent } from '../../shared/components/dispute-detail-drawer/dispute-detail-drawer';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge';

const STATUS_FILTERS = [
  { value: '', label: 'All' },
  { value: 'SUBMITTED', label: 'Submitted' },
  { value: 'UNDER_REVIEW', label: 'Under review' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'REJECTED', label: 'Rejected' },
];

@Component({
  selector: 'app-my-disputes',
  imports: [CurrencyPipe, DatePipe, NavbarComponent, StatusBadgeComponent, DisputeDetailDrawerComponent],
  templateUrl: './my-disputes.html',
  styleUrl: './my-disputes.css',
})
export class MyDisputesComponent implements OnInit {
  private readonly disputeApi = inject(DisputeApiService);

  protected readonly disputes = signal<Dispute[]>([]);
  protected readonly page = signal<PagedResponse<Dispute> | null>(null);
  protected readonly pageIndex = signal(0);
  protected readonly status = signal('');
  protected readonly statusFilters = STATUS_FILTERS;
  protected readonly selectedDisputeId = signal('');
  protected readonly isLoading = signal(true);
  protected readonly error = signal('');

  ngOnInit(): void {
    this.loadDisputes();
  }

  protected setStatus(status: string): void {
    this.status.set(status);
    this.pageIndex.set(0);
    this.loadDisputes();
  }

  protected changePage(page: number): void {
    this.pageIndex.set(page);
    this.loadDisputes();
  }

  protected openDetail(id: string): void {
    this.selectedDisputeId.set(id);
  }

  private loadDisputes(): void {
    this.isLoading.set(true);
    this.error.set('');
    this.disputeApi.getCustomerDisputes({
      status: this.status() || undefined,
      page: this.pageIndex(),
      size: 10,
    }).subscribe({
      next: (response) => {
        this.page.set(response);
        this.disputes.set(response.content);
      },
      error: () => {
        this.error.set('Could not load your disputes. Please try again.');
        this.isLoading.set(false);
      },
      complete: () => this.isLoading.set(false),
    });
  }
}
