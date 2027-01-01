import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, provideRouter, Router } from '@angular/router';

import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  let fixture: ComponentFixture<LoginComponent>;
  let backend: HttpTestingController;
  let navigate: jasmine.Spy;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    });
    backend = TestBed.inject(HttpTestingController);
    navigate = spyOn(TestBed.inject(Router), 'navigateByUrl').and.resolveTo(true);
    fixture = TestBed.createComponent(LoginComponent);
    fixture.detectChanges();
  });

  afterEach(() => localStorage.clear());

  const submit = () => {
    fixture.nativeElement.querySelector('button[type=submit]').click();
    fixture.detectChanges();
    return backend.expectOne(req => req.url.endsWith('/auth/authenticate'));
  };
  const text = () => fixture.nativeElement.textContent;

  it('stores the token and opens the books', () => {
    submit().flush({ token: 'jwt' });

    expect(localStorage.getItem('token')).toBe('jwt');
    expect(navigate).toHaveBeenCalledWith('/books');
  });

  it('goes back to the page the reader asked for', () => {
    TestBed.inject(ActivatedRoute).snapshot.queryParams = { returnUrl: '/books/details/3' };
    submit().flush({ token: 'jwt' });

    expect(navigate).toHaveBeenCalledWith('/books/details/3');
  });

  it('shows why the login was refused and allows another attempt', () => {
    submit().flush({ error: 'Login and / or password is incorrect' }, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();

    expect(text()).toContain('Login and / or password is incorrect');
    expect(fixture.nativeElement.querySelector('button[type=submit]').disabled).toBeFalse();
  });

  it('puts validation errors under their field', () => {
    submit().flush({ validationErrors: ['Email should not be blank', 'Email is required'] }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('#email-error').textContent).toBe('Email is required');
    expect(fixture.nativeElement.querySelector('#password-error').textContent).toBe('');
  });

  it('says when the server is unreachable', () => {
    submit().error(new ProgressEvent('error'));
    fixture.detectChanges();

    expect(text()).toContain('The server cannot be reached');
  });
});
