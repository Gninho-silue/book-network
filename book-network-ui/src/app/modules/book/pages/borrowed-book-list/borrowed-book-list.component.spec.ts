import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

import { BorrowedBookListComponent } from './borrowed-book-list.component';

describe('BorrowedBookListComponent', () => {
  let fixture: ComponentFixture<BorrowedBookListComponent>;
  let component: BorrowedBookListComponent;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [BorrowedBookListComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    });
    backend = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(BorrowedBookListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    backend.expectOne(req => req.url.endsWith('/books/borrowed'))
      .flush({ content: [{ id: 3, title: 'Dune', returned: false }], totalPages: 1 });
    component.selectBook({ id: 3, title: 'Dune' });
  });

  const returnRequest = () => backend.expectOne(req => req.url.endsWith('/books/borrow/return/3'));

  it('needs a rating and a comment to publish a review', () => {
    expect(component.reviewComplete).toBeFalse();
    component.feedbackRequest.note = 4;
    component.feedbackRequest.comment = '   ';
    expect(component.reviewComplete).toBeFalse();
    component.feedbackRequest.comment = 'Great';
    expect(component.reviewComplete).toBeTrue();
  });

  it('returns the book without sending a review', () => {
    component.returnBook(false);
    returnRequest().flush(1);

    backend.expectNone(req => req.url.endsWith('/feedbacks'));
    expect(component.selectedBook).toBeUndefined();
    expect(component.message).toBe('You returned “Dune”.');
  });

  it('does not claim the review is published when it failed', () => {
    component.feedbackRequest.note = 4;
    component.feedbackRequest.comment = 'Great';
    component.returnBook(true);
    returnRequest().flush(1);
    backend.expectOne(req => req.url.endsWith('/feedbacks')).flush({}, { status: 500, statusText: 'Server Error' });

    expect(component.level).toBe('error');
    expect(component.message).toContain('could not be published');
  });
});
