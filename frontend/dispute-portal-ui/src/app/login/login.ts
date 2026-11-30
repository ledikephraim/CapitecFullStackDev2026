import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../auth/auth.service';

@Component({
  selector: 'app-login',
  imports: [RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class LoginComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly notice = signal('');
  protected readonly passwordError = signal('');
  protected readonly isSubmitting = signal(false);

  protected onPasswordInput(password: string): void {
    this.passwordError.set(this.validatePassword(password));
  }

  protected onSubmit(event: SubmitEvent, username: string, password: string): void {
    event.preventDefault();
    if (this.isSubmitting()) {
      return;
    }

    const passwordError = this.validatePassword(password);
    this.passwordError.set(passwordError);
    if (passwordError) {
      return;
    }

    this.isSubmitting.set(true);
    this.notice.set('');
    this.authService.login({ username, password }).subscribe({
      next: () => {
        this.isSubmitting.set(false);
        if (this.authService.isCustomer()) {
          void this.router.navigateByUrl('/customer/dashboard');
        } else if (this.authService.isAgent()) {
          void this.router.navigateByUrl('/agent/workbench');
        } else if (this.authService.isAdmin()) {
          void this.router.navigateByUrl('/admin/console');
        } else {
          this.authService.clearSession();
          this.notice.set('This account does not have access to the dispute portal.');
        }
      },
      error: (error: unknown) => {
        this.isSubmitting.set(false);
        if (error instanceof HttpErrorResponse && error.status === 401) {
          this.passwordError.set('Username or password is incorrect.');
          return;
        }

        this.notice.set(this.getErrorMessage(error));
      },
    });
  }

  private validatePassword(password: string): string {
    if (!password) {
      return 'Password is required.';
    }

    if (password.length < 8) {
      return 'Password must be at least 8 characters.';
    }

    if (password.length > 20) {
      return 'Password must be no more than 20 characters.';
    }

    return '';
  }

  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse && error.status === 0) {
      return 'Could not connect to the authentication service. Check that it is running and try again.';
    }

    return 'Sign-in failed. Please try again.';
  }
}
