import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { TokenService } from '../token/token.service';

/**
 * Opens a page only to a logged-in reader; anyone else goes to login, then back to the page.
 * This is for comfort, not security: the API checks the token of every request.
 */
export const authGuard: CanActivateFn = (_route, state) => {
  const tokenService = inject(TokenService);
  if (tokenService.isValid) {
    return true;
  }

  const expired = tokenService.token !== null;
  tokenService.clear();
  return inject(Router).createUrlTree(['/login'], {
    queryParams: { returnUrl: state.url, ...(expired && { expired: true }) }
  });
};
