import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { routes } from '../../app.routes';
import { TokenService } from '../token/token.service';
import { authGuard } from './auth.guard';

@Component({ template: 'page' })
class PageComponent {}

describe('authGuard', () => {
  let tokenService: TokenService;

  const tokenExpiringIn = (seconds: number) =>
    `header.${btoa(JSON.stringify({ exp: Math.floor(Date.now() / 1000) + seconds }))}.signature`;

  const open = async (url: string) => {
    await RouterTestingHarness.create(url);
    return TestBed.inject(Router).url;
  };

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([
        { path: 'login', component: PageComponent },
        { path: 'books', canActivate: [authGuard], children: [{ path: '**', component: PageComponent }] }
      ])]
    });
    tokenService = TestBed.inject(TokenService);
  });

  afterEach(() => localStorage.clear());

  it('lets a logged-in reader through', async () => {
    tokenService.token = tokenExpiringIn(60);

    expect(await open('/books/my-books')).toBe('/books/my-books');
  });

  it('sends a visitor to login and remembers the page', async () => {
    expect(await open('/books/details/3')).toBe('/login?returnUrl=%2Fbooks%2Fdetails%2F3');
  });

  it('drops an expired token and says so', async () => {
    tokenService.token = tokenExpiringIn(-1);

    expect(await open('/books/my-books')).toBe('/login?returnUrl=%2Fbooks%2Fmy-books&expired=true');
    expect(tokenService.token).toBeNull();
  });

  it('refuses an unreadable token', async () => {
    tokenService.token = 'garbage';

    expect(await open('/books/my-books')).toContain('/login');
  });

  it('protects every book page of the application', () => {
    expect(routes.find(route => route.path === 'books')?.canActivate).toContain(authGuard);
  });
});
