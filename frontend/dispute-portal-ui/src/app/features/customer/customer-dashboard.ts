import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { Account, Dispute, Transaction, TransactionMetadata } from '../../core/api.models';
import { DisputeApiService } from '../../core/dispute-api.service';
import { TransactionApiService } from '../../core/transaction-api.service';
import { NavbarComponent } from '../../shared/components/navbar/navbar';
import { TransactionListComponent } from './transaction-list';

@Component({
  selector: 'app-customer-dashboard',
  imports: [CurrencyPipe, NavbarComponent, TransactionListComponent],
  templateUrl: './customer-dashboard.html',
  styleUrl: './customer-dashboard.css',
})
export class CustomerDashboardComponent implements OnInit {
  private readonly transactionApi = inject(TransactionApiService);
  private readonly disputeApi = inject(DisputeApiService);

  protected readonly accounts = signal<Account[]>([]);
  protected readonly accountTypes = signal<TransactionMetadata['accountTypes']>([]);
  protected readonly transactions = signal<Transaction[]>([]);
  protected readonly disputes = signal<Dispute[]>([]);
  protected readonly selectedAccountId = signal<string | null>(null);
  protected readonly isLoading = signal(true);
  protected readonly error = signal('');
  protected readonly showAccountForm = signal(false);

  protected readonly selectedAccount = computed(
    () => this.accounts().find((account) => account.id === this.selectedAccountId()) ?? null,
  );
  protected readonly totalBalance = computed(
    () => this.accounts().reduce((total, account) => total + account.currentBalance, 0),
  );
  protected readonly activeDisputeCount = computed(
    () => this.disputes().filter((dispute) => ['SUBMITTED', 'UNDER_REVIEW'].includes(dispute.status)).length,
  );
  protected readonly recoveredTotal = computed(
    () => this.transactions()
      .filter((transaction) => transaction.status === 'REVERSED')
      .reduce((total, transaction) => total + transaction.amount, 0),
  );

  ngOnInit(): void {
    this.transactionApi.getAccounts().subscribe({
      next: (accounts) => {
        this.accounts.set(accounts);
        this.selectedAccountId.set(accounts[0]?.id ?? null);
      },
      error: () => {
        this.error.set('Could not load your accounts. Please try again.');
        this.isLoading.set(false);
      },
      complete: () => this.isLoading.set(false),
    });
    this.transactionApi.getMetadata().subscribe({
      next: (metadata) => this.accountTypes.set(metadata.accountTypes),
      error: () => this.error.set('Account options are unavailable.'),
    });
    this.transactionApi.getTransactions({ status: 'REVERSED', page: 0, size: 100 }).subscribe({
      next: (response) => this.transactions.set(response.content),
    });
    this.disputeApi.getCustomerDisputes({ page: 0, size: 100 }).subscribe({
      next: (response) => this.disputes.set(response.content),
    });
  }

  protected selectAccount(accountId: string): void {
    this.selectedAccountId.set(accountId);
  }

  protected createAccount(event: SubmitEvent, accountType: string, initialDeposit: string): void {
    event.preventDefault();
    const request = initialDeposit
      ? { accountType, initialDeposit: Number(initialDeposit) }
      : { accountType };

    this.transactionApi.createAccount(request).subscribe({
      next: (account) => {
        this.accounts.update((accounts) => [...accounts, account]);
        this.selectedAccountId.set(account.id);
        this.showAccountForm.set(false);
      },
      error: () => this.error.set('Could not open this account. Please try again.'),
    });
  }
}
