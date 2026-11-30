import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/role.guard';
import { AdminConsoleComponent } from './features/admin/admin-console';
import { AgentWorkbenchComponent } from './features/agent/agent-workbench';
import { CustomerDashboardComponent } from './features/customer/customer-dashboard';
import { MyDisputesComponent } from './features/customer/my-disputes';
import { TransactionListComponent } from './features/customer/transaction-list';
import { LoginComponent } from './login/login';
import { RegisterComponent } from './register/register';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  {
    path: 'customer',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ROLE_CUSTOMER', 'CUSTOMER'] },
    children: [
      { path: 'dashboard', component: CustomerDashboardComponent },
      { path: 'transactions', component: TransactionListComponent },
      { path: 'disputes', component: MyDisputesComponent },
    ],
  },
  {
    path: 'agent',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ROLE_AGENT', 'AGENT'] },
    children: [{ path: 'workbench', component: AgentWorkbenchComponent }],
  },
  {
    path: 'admin',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ROLE_ADMIN', 'ADMIN'] },
    children: [{ path: 'console', component: AdminConsoleComponent }],
  },
  { path: '**', redirectTo: 'login' },
];
