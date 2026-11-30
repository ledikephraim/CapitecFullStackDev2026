import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { DisputeApiService } from '../../core/dispute-api.service';
import { TransactionApiService } from '../../core/transaction-api.service';
import { TransactionListComponent } from './transaction-list';

describe('TransactionListComponent', () => {
  it('loads disputes on its own route so statuses remain visible after navigation', async () => {
    const transactionId = 'transaction-1';
    const transactionApi = {
      getMetadata: () => of({ statuses: [], categories: [], accountTypes: [] }),
      getTransactions: () => of({
        content: [{
          id: transactionId,
          accountId: 'account-1',
          customerId: 'customer-1',
          referenceNumber: 'TXN-1',
          merchantName: 'Example Store',
          merchantCategory: 'RETAIL',
          merchantCategoryLabel: 'Retail',
          amount: 125,
          currency: 'ZAR',
          status: 'POSTED',
          statusLabel: 'Posted',
          transactionTimestamp: new Date().toISOString(),
        }],
        page: 0,
        size: 10,
        totalElements: 1,
        totalPages: 1,
        first: true,
        last: true,
      }),
    };
    const disputeApi = {
      getCustomerDisputes: () => of({
        content: [{
          id: 'dispute-1',
          disputeReference: 'DSP-1',
          transactionId,
          accountId: 'account-1',
          customerId: 'customer-1',
          merchantName: 'Example Store',
          transactionReference: 'TXN-1',
          disputedAmount: 125,
          currency: 'ZAR',
          reasonCode: 'UNRECOGNIZED',
          reasonCodeLabel: 'Unrecognized transaction',
          description: 'This transaction was not made by me.',
          status: 'UNDER_REVIEW',
          statusLabel: 'Under review',
          assignedAgentId: 'agent-1',
          assignedAgentUsername: 'agent.one',
          resolutionNotes: null,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString(),
        }],
        page: 0,
        size: 100,
        totalElements: 1,
        totalPages: 1,
        first: true,
        last: true,
      }),
    };

    await TestBed.configureTestingModule({
      imports: [TransactionListComponent],
      providers: [
        { provide: TransactionApiService, useValue: transactionApi },
        { provide: DisputeApiService, useValue: disputeApi },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(TransactionListComponent);
    fixture.componentRef.setInput('showNavbar', false);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent)
      .toContain('Disputed · Under review');
  });
});
