import { TestBed } from '@angular/core/testing';

import { TokenService } from './token.service';

describe('TokenService', () => {
  let service: TokenService;

  beforeEach(() => {
    localStorage.clear();
    service = TestBed.inject(TokenService);
  });

  afterEach(() => localStorage.clear());

  it('reads the full name, accents included, from the token', () => {
    const bytes = new TextEncoder().encode(JSON.stringify({ fullName: 'Zoé Koné' }));
    service.token = `header.${btoa(String.fromCharCode(...bytes))}.signature`;

    expect(service.fullName).toBe('Zoé Koné');
  });

  it('has no name for a missing or unreadable token', () => {
    expect(service.fullName).toBe('');
    service.token = 'garbage';
    expect(service.fullName).toBe('');
    service.token = 'a.%%%.c';
    expect(service.fullName).toBe('');
  });

  it('forgets the token on clear', () => {
    service.token = 'abc';
    service.clear();
    expect(service.token).toBeNull();
  });
});
