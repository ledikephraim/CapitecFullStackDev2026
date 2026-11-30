import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { App } from './app';
import { routes } from './app.routes';
import { AUTH_LOGIN_URL, AUTH_REGISTER_URL } from './auth/auth.service';
import { authInterceptor } from './core/auth.interceptor';
import { DisputeApiService } from './core/dispute-api.service';
import { NotificationApiService } from './core/notification-api.service';
import { TransactionApiService } from './core/transaction-api.service';

describe('App', () => {
  let httpTestingController: HttpTestingController;

  const emptyPage = {
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
    first: true,
    last: true,
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter(routes),
        {
          provide: TransactionApiService,
          useValue: {
            getAccounts: () => of([]),
            getMetadata: () => of({ statuses: [], categories: [], accountTypes: [] }),
            getTransactions: () => of(emptyPage),
          },
        },
        {
          provide: DisputeApiService,
          useValue: {
            getCustomerDisputes: () => of(emptyPage),
          },
        },
        {
          provide: NotificationApiService,
          useValue: {
            getUnreadCount: () => of({ unreadCount: 0 }),
            getNotifications: () => of([]),
            markRead: () => of(undefined),
          },
        },
      ],
    })
      .compileComponents();
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('should show the login page on the default route', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    await TestBed.inject(Router).navigateByUrl('/');
    await fixture.whenStable();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h2')?.textContent).toContain('Welcome back');
    expect(TestBed.inject(Router).url).toBe('/login');
  });

  it('posts login credentials and navigates to the dashboard on success', async () => {
    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);
    fixture.detectChanges();
    await router.navigateByUrl('/login');
    await fixture.whenStable();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const username = compiled.querySelector<HTMLInputElement>('#username');
    const password = compiled.querySelector<HTMLInputElement>('#password');
    expect(username).not.toBeNull();
    expect(password).not.toBeNull();
    username!.value = 'test.user';
    password!.value = 'test-password';
    compiled.querySelector('form')?.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));

    const request = httpTestingController.expectOne(AUTH_LOGIN_URL);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      username: 'test.user',
      password: 'test-password',
    });

    request.flush({
      accessToken: 'e30.e30.test-signature',
      tokenType: 'Bearer',
      expiresIn: 900,
      user: {
        id: '00000000-0000-0000-0000-000000000001',
        username: 'test.user',
        email: 'customer@example.com',
        fullName: 'Ledike Customer',
        roles: ['ROLE_CUSTOMER'],
      },
    });

    await fixture.whenStable();
    fixture.detectChanges();
    expect(router.url).toBe('/customer/dashboard');
    expect(compiled.querySelector('h1')?.textContent).toContain('Your accounts and disputes');
  });

  it('redirects admins to the console and registers an agent with the admin token', async () => {
    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);
    fixture.detectChanges();
    await router.navigateByUrl('/login');
    await fixture.whenStable();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    compiled.querySelector<HTMLInputElement>('#username')!.value = 'bootstrap.admin';
    compiled.querySelector<HTMLInputElement>('#password')!.value = 'password123';
    compiled.querySelector('form')!.dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );

    httpTestingController.expectOne(AUTH_LOGIN_URL).flush({
      accessToken: 'e30.e30.test-signature',
      tokenType: 'Bearer',
      expiresIn: 900,
      user: {
        id: '00000000-0000-0000-0000-000000000001',
        username: 'bootstrap.admin',
        email: 'admin@example.com',
        fullName: 'Bootstrap Admin',
        roles: ['ROLE_ADMIN'],
      },
    });

    await fixture.whenStable();
    fixture.detectChanges();
    expect(router.url).toBe('/admin/console');
    expect(compiled.querySelector('h1')?.textContent).toContain('Admin console');
    const registerAgentButton = Array.from(compiled.querySelectorAll('button'))
      .find((button) => button.textContent?.includes('Register an agent'));
    expect(registerAgentButton).toBeDefined();
    registerAgentButton!.click();
    fixture.detectChanges();

    compiled.querySelector<HTMLInputElement>('#agent-full-name')!.value = 'Agent Person';
    compiled.querySelector<HTMLInputElement>('#agent-username')!.value = 'agent.person';
    compiled.querySelector<HTMLInputElement>('#agent-email')!.value = 'agent@example.com';
    compiled.querySelector<HTMLInputElement>('#agent-password')!.value = 'password123';
    compiled.querySelector('form')!.dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );

    const registerRequest = httpTestingController.expectOne(AUTH_REGISTER_URL);
    expect(registerRequest.request.method).toBe('POST');
    expect(registerRequest.request.headers.get('Authorization'))
      .toBe('Bearer e30.e30.test-signature');
    expect(registerRequest.request.body).toEqual({
      fullName: 'Agent Person',
      username: 'agent.person',
      email: 'agent@example.com',
      password: 'password123',
      role: 'AGENT',
    });
    registerRequest.flush({
      id: '00000000-0000-0000-0000-000000000002',
      username: 'agent.person',
      email: 'agent@example.com',
      fullName: 'Agent Person',
      roles: ['ROLE_AGENT'],
    }, { status: 201, statusText: 'Created' });

    await fixture.whenStable();
    fixture.detectChanges();
    expect(compiled.querySelector('#agent-full-name')).toBeNull();
    expect(compiled.querySelector('[role="status"]')?.textContent)
      .toContain('Agent account agent.person was created.');
  });

  it('shows password length errors under the password field and does not submit invalid input', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    await TestBed.inject(Router).navigateByUrl('/login');
    await fixture.whenStable();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const password = compiled.querySelector<HTMLInputElement>('#password');
    expect(password).not.toBeNull();

    password!.value = 'short';
    password!.dispatchEvent(new Event('input', { bubbles: true }));
    fixture.detectChanges();
    expect(compiled.querySelector('#password-error')?.textContent)
      .toContain('at least 8 characters');

    password!.value = '123456789012345678901';
    password!.dispatchEvent(new Event('input', { bubbles: true }));
    fixture.detectChanges();
    expect(compiled.querySelector('#password-error')?.textContent)
      .toContain('no more than 20 characters');

    compiled.querySelector('form')?.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
    httpTestingController.expectNone(AUTH_LOGIN_URL);
  });

  it('shows an unauthorized response under the password field', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.autoDetectChanges();
    const router = TestBed.inject(Router);
    await router.navigateByUrl('/login');
    await fixture.whenStable();

    const compiled = fixture.nativeElement as HTMLElement;
    const username = compiled.querySelector<HTMLInputElement>('#username');
    const password = compiled.querySelector<HTMLInputElement>('#password');
    expect(username).not.toBeNull();
    expect(password).not.toBeNull();
    username!.value = 'test.user';
    password!.value = 'wrong-password';
    compiled.querySelector('form')?.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));

    httpTestingController.expectOne(AUTH_LOGIN_URL).flush(
      { title: 'Unauthorized', detail: 'Invalid username or password.' },
      { status: 401, statusText: 'Unauthorized' },
    );

    await fixture.whenStable();
    expect(compiled.querySelector('#password-error')?.textContent)
      .toContain('Username or password is incorrect.');
    expect(router.url).toBe('/login');
  });
});
