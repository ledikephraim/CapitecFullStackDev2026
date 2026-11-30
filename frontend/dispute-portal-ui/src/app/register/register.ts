import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { ToastService } from '../core/toast.service';

@Component({
  selector: 'app-register',
  imports: [RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.css',
})
export class RegisterComponent {
  private readonly authService = inject(AuthService);
  private readonly toastService = inject(ToastService);
  private readonly router = inject(Router);

  protected readonly isSubmitting = signal(false);
  protected readonly error = signal('');
  protected readonly passwordError = signal('');

  protected onPasswordInput(password: string): void {
    this.passwordError.set(this.validatePassword(password));
  }

  protected submit(
    event: SubmitEvent,
    fullName: string,
    username: string,
    email: string,
    password: string,
  ): void {
    event.preventDefault();
    const passwordError = this.validatePassword(password);
    this.passwordError.set(passwordError);
    if (passwordError || this.isSubmitting()) {
      return;
    }

    this.error.set('');
    this.isSubmitting.set(true);
    this.authService.register({
      fullName,
      username,
      email,
      password,
      role: 'CUSTOMER',
    }).subscribe({
      next: () => {
        this.toastService.show('Your account has been created. Sign in to continue.');
        void this.router.navigateByUrl('/login');
      },
      error: () => {
        this.isSubmitting.set(false);
        this.error.set('Account registration failed. Check your details and try again.');
      },
      complete: () => this.isSubmitting.set(false),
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
}
