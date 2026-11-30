import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnChanges, OnInit, input, output, signal } from '@angular/core';
import {
  Dispute,
  EnumOption,
  PagedResponse,
  Transaction,
  TransactionFilters,
} from '../../core/api.models';
import { EMPTY, expand, reduce } from 'rxjs';
import { DisputeApiService } from '../../core/dispute-api.service';
import { TransactionApiService } from '../../core/transaction-api.service';
import { NavbarComponent } from '../../shared/components/navbar/navbar';
import { DisputeDetailDrawerComponent } from '../../shared/components/dispute-detail-drawer/dispute-detail-drawer';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge';
import { CreateDisputeModalComponent } from './create-dispute-modal';

@Component({
  selector: 'app-transaction-list',
  imports: [CurrencyPipe, DatePipe, NavbarComponent, StatusBadgeComponent, CreateDisputeModalComponent, DisputeDetailDrawerComponent],
  templateUrl: './transaction-list.html',
  styleUrl: './transaction-list.css',
})
export class TransactionListComponent implements OnInit, OnChanges {
  private readonly transactionApi: TransactionApiService;
  private readonly disputeApi: DisputeApiService;

  readonly accountId = input<string | null>(null);
  readonly disputes = input<Dispute[]>([]);
  readonly showNavbar = input(true);
  readonly disputeCreated = output<Dispute>();

  protected readonly transactions = signal<Transaction[]>([]);
  protected readonly metadata = signal<{ statuses: EnumOption[]; categories: EnumOption[] } | null>(null);
  protected readonly page = signal<PagedResponse<Transaction> | null>(null);
  protected readonly pageIndex = signal(0);
  protected readonly selectedTransaction = signal<Transaction | null>(null);
  protected readonly selectedDisputeId = signal('');
  protected readonly search = signal('');
  protected readonly category = signal('');
  protected readonly status = signal('');
  protected readonly fromDate = signal('');
  protected readonly toDate = signal('');
  protected readonly isLoading = signal(false);
  protected readonly error = signal('');
  protected readonly isDisputeLookupLoading = signal(true);
  protected readonly disputeLookupError = signal('');

  private readonly localDisputes = signal<Dispute[]>([]);
  private readonly loadedDisputes = signal<Dispute[]>([]);
  private initialized = false;

  constructor(transactionApi: TransactionApiService, disputeApi: DisputeApiService) {
    this.transactionApi = transactionApi;
    this.disputeApi = disputeApi;
  }

  ngOnInit(): void {
    this.initialized = true;
    this.loadCustomerDisputes();
    this.transactionApi.getMetadata().subscribe({
      next: (metadata) => this.metadata.set(metadata),
      error: () => this.error.set('Transaction filter options are unavailable.'),
    });
    this.loadTransactions();
  }

  ngOnChanges(): void {
    if (this.initialized) {
      this.pageIndex.set(0);
      this.loadTransactions();
    }
  }

  protected applyFilters(
    event: SubmitEvent,
    search: string,
    category: string,
    status: string,
    fromDate: string,
    toDate: string,
  ): void {
    event.preventDefault();
    this.search.set(search.trim());
    this.category.set(category);
    this.status.set(status);
    this.fromDate.set(fromDate);
    this.toDate.set(toDate);
    this.pageIndex.set(0);
    this.loadTransactions();
  }

  protected changePage(page: number): void {
    this.pageIndex.set(page);
    this.loadTransactions();
  }

  protected isDisputable(transaction: Transaction): boolean {
    if (transaction.status !== 'POSTED' || this.hasDispute(transaction.id)) {
      return false;
    }

    const ageInDays = (Date.now() - new Date(transaction.transactionTimestamp).getTime()) / 86_400_000;
    return ageInDays >= 0 && ageInDays <= 60;
  }

  protected hasDispute(transactionId: string): boolean {
    return this.allDisputes()
      .some((dispute) => dispute.transactionId === transactionId);
  }

  protected disputesFor(transactionId: string): Dispute[] {
    return this.allDisputes()
      .filter((dispute) => dispute.transactionId === transactionId);
  }

  protected openDispute(transaction: Transaction): void {
    this.selectedTransaction.set(transaction);
  }

  protected openDisputeDetail(disputeId: string): void {
    this.selectedDisputeId.set(disputeId);
  }

  protected onDisputeCreated(dispute: Dispute): void {
    this.localDisputes.update((disputes) => [...disputes, dispute]);
    this.disputeCreated.emit(dispute);
    this.selectedTransaction.set(null);
    this.loadTransactions();
  }

  private allDisputes(): Dispute[] {
    const disputesById = new Map<string, Dispute>();
    for (const dispute of [...this.disputes(), ...this.loadedDisputes(), ...this.localDisputes()]) {
      disputesById.set(dispute.id, dispute);
    }
    return [...disputesById.values()];
  }

  private loadCustomerDisputes(): void {
    const filters = { size: 100 };
    this.disputeApi.getCustomerDisputes({ ...filters, page: 0 }).pipe(
      expand((response) => response.last
        ? EMPTY
        : this.disputeApi.getCustomerDisputes({ ...filters, page: response.page + 1 })),
      reduce((disputes, response) => [...disputes, ...response.content], [] as Dispute[]),
    ).subscribe({
      next: (disputes) => this.loadedDisputes.set(disputes),
      error: () => {
        this.disputeLookupError.set('Dispute status could not be loaded. Dispute actions are unavailable.');
        this.isDisputeLookupLoading.set(false);
      },
      complete: () => this.isDisputeLookupLoading.set(false),
    });
  }

  private loadTransactions(): void {
    this.isLoading.set(true);
    this.error.set('');
    const filters: TransactionFilters = {
      accountId: this.accountId() ?? undefined,
      search: this.search() || undefined,
      category: this.category() || undefined,
      status: this.status() || undefined,
      fromDate: this.fromDate() ? `${this.fromDate()}T00:00:00.000Z` : undefined,
      toDate: this.toDate() ? `${this.toDate()}T23:59:59.999Z` : undefined,
      page: this.pageIndex(),
      size: 10,
    };

    this.transactionApi.getTransactions(filters).subscribe({
      next: (response) => {
        this.page.set(response);
        this.transactions.set(response.content);
      },
      error: () => this.error.set('Could not load transactions. Please try again.'),
      complete: () => this.isLoading.set(false),
    });
  }
}
