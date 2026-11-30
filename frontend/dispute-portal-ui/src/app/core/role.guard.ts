import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../auth/auth.service';

export const authGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  return authService.isAuthenticated() ? true : inject(Router).createUrlTree(['/login']);
};

export const roleGuard: CanActivateFn = (route) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const configuredRoles = route.data['roles'];
  const requiredRoles = Array.isArray(configuredRoles)
    ? configuredRoles.filter((role): role is string => typeof role === 'string')
    : [];
  const userRoles = authService.currentUser()?.roles ?? [];

  if (!requiredRoles.length || requiredRoles.some((role) => userRoles.includes(role))) {
    return true;
  }

  if (authService.isCustomer()) {
    return router.createUrlTree(['/customer/dashboard']);
  }

  if (authService.isAgent()) {
    return router.createUrlTree(['/agent/workbench']);
  }

  if (authService.isAdmin()) {
    return router.createUrlTree(['/admin/console']);
  }

  return router.createUrlTree(['/login']);
};
