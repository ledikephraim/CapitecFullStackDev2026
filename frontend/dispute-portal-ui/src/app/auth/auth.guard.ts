import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authenticatedGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  return authService.session() ? true : inject(Router).createUrlTree(['/']);
};
