import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { AuthService } from '../../auth/auth.service';
import { NavbarComponent } from '../../shared/components/navbar/navbar';

@Component({
  selector: 'app-admin-console',
  imports: [NavbarComponent],
  templateUrl: './admin-console.html',
  styleUrl: './admin-console.css',
})
export class AdminConsoleComponent {
  private readonly authService = inject(AuthService);

  protected readonly view = signal<'home' | 'register-agent'>('home');
  protected readonly isSubmitting = signal(false);
  protected readonly error = signal('');
  protected readonly success = signal('');
  protected readonly passwordError = signal('');

  protected onPasswordInput(password: string): void {
    this.passwordError.set(this.validatePassword(password));
  }

  protected openAgentRegistration(): void {
    this.error.set('');
    this.success.set('');
    this.passwordError.set('');
    this.view.set('register-agent');
  }

  protected returnToConsole(): void {
    if (this.isSubmitting()) {
      return;
    }
    this.error.set('');
    this.passwordError.set('');
    this.view.set('home');
  }

  protected registerAgent(
    event: SubmitEvent,
    fullName: string,
    username: string,
    email: string,
    password: string,
    form: HTMLFormElement,
  ): void {
    event.preventDefault();
    const passwordError = this.validatePassword(password);
    this.passwordError.set(passwordError);
    if (passwordError || this.isSubmitting()) {
      return;
    }

    this.error.set('');
    this.success.set('');
    this.isSubmitting.set(true);
    this.authService.register({
      fullName: fullName.trim(),
      username: username.trim(),
      email: email.trim(),
      password,
      role: 'AGENT',
    }).subscribe({
      next: (agent) => {
        this.success.set(`Agent account ${agent.username} was created.`);
        form.reset();
        this.passwordError.set('');
        this.view.set('home');
      },
      error: (error: unknown) => {
        this.isSubmitting.set(false);
        this.error.set(this.registrationError(error));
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

  private registrationError(error: unknown): string {
    if (!(error instanceof HttpErrorResponse)) {
      return 'Agent registration failed. Please try again.';
    }
    if (error.status === 0) {
      return 'Could not connect to the authentication service. Try again when it is available.';
    }
    if (error.status === 403) {
      return 'Only an administrator can register agent accounts.';
    }
    if (error.status === 409) {
      return 'That username or email is already registered.';
    }
    const detail = error.error && typeof error.error.detail === 'string'
      ? error.error.detail
      : '';
    return detail || 'Agent registration failed. Check the details and try again.';
  }
}
