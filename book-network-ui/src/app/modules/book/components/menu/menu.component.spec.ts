import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { MenuComponent } from './menu.component';

describe('MenuComponent', () => {
  afterEach(() => localStorage.clear());

  it('logs the user out', () => {
    localStorage.setItem('token', `h.${btoa('{"fullName":"Ada Reader"}')}.s`);
    TestBed.configureTestingModule({ imports: [MenuComponent], providers: [provideRouter([])] });
    const navigate = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    const fixture = TestBed.createComponent(MenuComponent);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Ada Reader');

    fixture.nativeElement.querySelector('.user button').click();

    expect(localStorage.getItem('token')).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['login']);
  });
});
