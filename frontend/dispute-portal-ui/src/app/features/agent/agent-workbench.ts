import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Dispute, DisputeFilters, DisputeMetadata, PagedResponse } from '../../core/api.models';
import { DisputeApiService } from '../../core/dispute-api.service';
import { EMPTY, expand, reduce } from 'rxjs';
import { NavbarComponent } from '../../shared/components/navbar/navbar';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge';
import { AgentCaseReviewModalComponent } from './agent-case-review-modal';

type QueueTab = 'unassigned' | 'active' | 'resolved';

const QUEUE_TABS: { value: QueueTab; label: string }[] = [
  { value: 'unassigned', label: 'Unassigned queue' },
  { value: 'active', label: 'My active cases' },
  { value: 'resolved', label: 'Resolved history' },
];

@Component({
  selector: 'app-agent-workbench',
  imports: [CurrencyPipe, DatePipe, NavbarComponent, StatusBadgeComponent, AgentCaseReviewModalComponent],
  templateUrl: './agent-workbench.html',
  styleUrl: './agent-workbench.css',
})
export class AgentWorkbenchComponent implements OnInit {
  private readonly disputeApi = inject(DisputeApiService);

  protected readonly tabs = QUEUE_TABS;
  protected readonly activeTab = signal<QueueTab>('unassigned');
  protected readonly page = signal<PagedResponse<Dispute> | null>(null);
  protected readonly cases = signal<Dispute[]>([]);
  protected readonly metadata = signal<DisputeMetadata | null>(null);
  protected readonly pageIndex = signal(0);
  protected readonly search = signal('');
  protected readonly reasonCode = signal('');
  protected readonly selectedDisputeId = signal('');
  protected readonly isLoading = signal(true);
  protected readonly error = signal('');
  protected readonly metadataError = signal('');
  protected readonly actionError = signal('');
  protected readonly claimingId = signal('');

  ngOnInit(): void {
    this.disputeApi.getMetadata().subscribe({
      next: (metadata) => this.metadata.set(metadata),
      error: () => this.metadataError.set('Dispute filter options are unavailable.'),
    });
    this.loadCases();
  }

  protected selectTab(tab: QueueTab): void {
    this.activeTab.set(tab);
    this.pageIndex.set(0);
    this.loadCases();
  }

  protected applyFilters(event: SubmitEvent, search: string, reasonCode: string): void {
    event.preventDefault();
    this.search.set(search.trim());
    this.reasonCode.set(reasonCode);
    this.pageIndex.set(0);
    this.loadCases();
  }

  protected changePage(page: number): void {
    this.pageIndex.set(page);
    this.loadCases();
  }

  protected claim(dispute: Dispute): void {
    this.claimingId.set(dispute.id);
    this.actionError.set('');
    this.disputeApi.claim(dispute.id).subscribe({
      next: () => {
        this.claimingId.set('');
        this.activeTab.set('active');
        this.loadCases();
      },
      error: () => {
        this.claimingId.set('');
        this.actionError.set(`Could not claim ${dispute.disputeReference}. It may already be assigned.`);
      },
    });
  }

  protected review(disputeId: string): void {
    this.selectedDisputeId.set(disputeId);
  }

  protected closeReview(changed: boolean): void {
    this.selectedDisputeId.set('');
    if (changed) {
      this.loadCases();
    }
  }

  private loadCases(): void {
    this.isLoading.set(true);
    this.error.set('');
    const tab = this.activeTab();
    const filters: DisputeFilters = {
      search: this.search() || undefined,
      reasonCode: this.reasonCode() || undefined,
      page: this.pageIndex(),
      size: 10,
      ...(tab === 'unassigned'
        ? { unassigned: true, status: 'SUBMITTED' }
        : tab === 'active'
          ? { assignedToMe: true, status: 'UNDER_REVIEW' }
          : {}),
    };

    if (tab === 'resolved') {
      this.loadResolvedCases(filters);
      return;
    }

    this.disputeApi.getAgentQueue(filters).subscribe({
      next: (response) => {
        this.page.set(response);
        this.cases.set(response.content);
      },
      error: () => {
        this.error.set('Could not load the work queue. Please try again.');
        this.isLoading.set(false);
      },
      complete: () => this.isLoading.set(false),
    });
  }

  private loadResolvedCases(filters: DisputeFilters): void {
    const query: DisputeFilters = {
      search: filters.search,
      reasonCode: filters.reasonCode,
      assignedToMe: true,
      size: 100,
    };

    this.disputeApi.getAgentQueue({ ...query, page: 0 }).pipe(
      expand((response) => response.last
        ? EMPTY
        : this.disputeApi.getAgentQueue({ ...query, page: response.page + 1 })),
      reduce((resolved, response) => [
        ...resolved,
        ...response.content.filter((dispute) => ['APPROVED', 'REJECTED'].includes(dispute.status)),
      ], [] as Dispute[]),
    ).subscribe({
      next: (resolved) => {
        const pageSize = 10;
        const totalPages = Math.ceil(resolved.length / pageSize);
        const pageIndex = totalPages ? Math.min(this.pageIndex(), totalPages - 1) : 0;
        const content = resolved.slice(pageIndex * pageSize, (pageIndex + 1) * pageSize);
        this.page.set({
          content,
          page: pageIndex,
          size: pageSize,
          totalElements: resolved.length,
          totalPages,
          first: pageIndex === 0,
          last: pageIndex >= totalPages - 1,
        });
        this.cases.set(content);
        this.pageIndex.set(pageIndex);
      },
      error: () => {
        this.error.set('Could not load the work queue. Please try again.');
        this.isLoading.set(false);
      },
      complete: () => this.isLoading.set(false),
    });
  }
}
