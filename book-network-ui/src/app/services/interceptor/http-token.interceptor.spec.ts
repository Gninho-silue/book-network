import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router } from '@angular/router';

import { httpTokenInterceptor } from './http-token.interceptor';
import { TokenService } from '../token/token.service';

describe('httpTokenInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let tokenService: TokenService;
  let router: jasmine.SpyObj<Router>;

  beforeEach(() => {
    localStorage.clear();
    router = jasmine.createSpyObj('Router', ['navigate']);
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([httpTokenInterceptor])),
        provideHttpClientTesting(),
        { provide: Router, useValue: router }
      ]
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    tokenService = TestBed.inject(TokenService);
  });

  afterEach(() => localStorage.clear());

  it('sends the token with API calls', () => {
    tokenService.token = 'abc';
    http.get('/books').subscribe();
    expect(backend.expectOne('/books').request.headers.get('Authorization')).toBe('Bearer abc');
  });

  it('goes back to login and drops the token when it has expired', () => {
    tokenService.token = 'old';
    http.get('/books').subscribe({ error: () => {} });
    backend.expectOne('/books').flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(tokenService.token).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['login'], { queryParams: { expired: true } });
  });

  it('leaves a failed login on the login page', () => {
    http.post('/auth/authenticate', {}).subscribe({ error: () => {} });
    backend.expectOne('/auth/authenticate').flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(router.navigate).not.toHaveBeenCalled();
  });
});
