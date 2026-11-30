import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { ToastService } from './toast.service';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null;
}

function validationMessage(errors: unknown): string {
  if (!isRecord(errors)) {
    return '';
  }

  return Object.entries(errors)
    .map(([field, messages]) => {
      const values = Array.isArray(messages)
        ? messages.filter((message): message is string => typeof message === 'string')
        : [];
      return values.length ? `${field}: ${values.join(' ')}` : '';
    })
    .filter(Boolean)
    .join(' ');
}

function getErrorMessage(error: HttpErrorResponse): string {
  if (error.status === 0) {
    return 'Could not connect to the service. Check your connection and try again.';
  }

  if (error.status === 503) {
    return 'The service is temporarily unavailable. Please try again shortly.';
  }

  if (isRecord(error.error)) {
    const detail = typeof error.error['detail'] === 'string' ? error.error['detail'] : '';
    const fields = validationMessage(error.error['errors']);
    return [detail, fields].filter(Boolean).join(' ');
  }

  return 'The request could not be completed. Please try again.';
}

export const errorInterceptor: HttpInterceptorFn = (request, next) => {
  const toastService = inject(ToastService);

  return next(request).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status !== 401) {
        toastService.show(getErrorMessage(error));
      }

      return throwError(() => error);
    }),
  );
};
