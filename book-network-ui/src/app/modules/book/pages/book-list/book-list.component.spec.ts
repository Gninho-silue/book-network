import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

import { BookListComponent } from './book-list.component';

describe('BookListComponent', () => {
  let fixture: ComponentFixture<BookListComponent>;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [BookListComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    });
    backend = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(BookListComponent);
    fixture.detectChanges();
  });

  const listRequest = () => backend.expectOne(req => req.method === 'GET' && req.url.endsWith('/books'));
  const text = () => {
    fixture.detectChanges();
    return fixture.nativeElement.textContent;
  };

  it('shows a loading state, then the books', () => {
    expect(text()).toContain('Loading');
    listRequest().flush({ content: [{ id: 1, title: 'Dune' }], totalPages: 1 });

    expect(text()).toContain('Dune');
    expect(text()).not.toContain('Loading');
  });

  it('explains an empty list', () => {
    listRequest().flush({ content: [], totalPages: 0 });
    expect(text()).toContain('No books to borrow yet');
  });

  it('offers to retry after an error', () => {
    listRequest().flush({}, { status: 500, statusText: 'Server Error' });
    expect(text()).toContain('The books could not be loaded.');

    fixture.nativeElement.querySelector('app-load-state button').click();
    listRequest().flush({ content: [{ id: 1, title: 'Dune' }], totalPages: 1 });
    expect(text()).toContain('Dune');
  });

  it('shows why a book cannot be borrowed', () => {
    listRequest().flush({ content: [{ id: 1, title: 'Dune' }], totalPages: 1 });
    fixture.detectChanges();
    fixture.nativeElement.querySelector('.actions button').click();
    backend.expectOne(req => req.url.endsWith('/books/borrow/1'))
      .flush({ error: 'The requested book is already borrowed.' }, { status: 400, statusText: 'Bad Request' });

    expect(text()).toContain('The requested book is already borrowed.');
  });
});
