import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';

import { ManageBookComponent } from './manage-book.component';

describe('ManageBookComponent', () => {
  let fixture: ComponentFixture<ManageBookComponent>;
  let component: ManageBookComponent;
  let backend: HttpTestingController;
  let navigate: jasmine.Spy;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [ManageBookComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    });
    backend = TestBed.inject(HttpTestingController);
    navigate = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    fixture = TestBed.createComponent(ManageBookComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  const saveRequest = () => backend.expectOne(req => req.method === 'POST' && req.url.endsWith('/books'));
  const coverRequest = () => backend.expectOne(req => req.url.endsWith('/books/cover/8'));

  it('saves a book without a cover', () => {
    component.saveBook();
    saveRequest().flush(8);

    backend.expectNone(req => req.url.includes('/cover/'));
    expect(navigate).toHaveBeenCalledWith(['/books/my-books']);
  });

  it('updates the same book when the cover upload is retried', () => {
    component.selectedBookCover = new File(['x'], 'cover.png', { type: 'image/png' });
    component.saveBook();
    saveRequest().flush(8);
    coverRequest().flush({ error: 'The file is too large: the limit is 5 MB.' }, { status: 413, statusText: 'Too Large' });
    expect(component.error).toBe('The book is saved, but not its cover. The file is too large: the limit is 5 MB.');
    expect(navigate).not.toHaveBeenCalled();

    component.saveBook();
    expect(saveRequest().request.body.id).toBe(8);
  });

  it('turns the API codes into messages next to the fields', () => {
    component.saveBook();
    saveRequest().flush({ validationErrors: ['100', '103'] }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('#title-error').textContent).toBe('Enter the title.');
    expect(fixture.nativeElement.querySelector('#synopsis-error').textContent).toBe('Enter a synopsis.');
    expect(fixture.nativeElement.querySelector('#isbn-error').textContent).toBe('');
  });
});
