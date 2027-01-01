import { ComponentFixture, TestBed } from '@angular/core/testing';

import { BookCardComponent } from './book-card.component';

describe('BookCardComponent', () => {
  let fixture: ComponentFixture<BookCardComponent>;

  function render(inputs: Partial<BookCardComponent>) {
    fixture = TestBed.createComponent(BookCardComponent);
    Object.entries(inputs).forEach(([name, value]) => fixture.componentRef.setInput(name, value));
    fixture.detectChanges();
  }
  const buttons = (): string[] => Array.from<HTMLElement>(fixture.nativeElement.querySelectorAll('.actions button'))
    .map(button => button.textContent!.trim());

  it('lets a reader borrow the book', () => {
    const book = { id: 1, title: 'Dune', owner: 'Ada Reader' };
    render({ book });
    const borrowed = jasmine.createSpy();
    fixture.componentInstance.borrow.subscribe(borrowed);
    fixture.nativeElement.querySelector('.actions button').click();

    expect(buttons()).toEqual(['Borrow']);
    expect(borrowed).toHaveBeenCalledOnceWith(book);
  });

  it('names the owner actions after the state of the book', () => {
    render({ manage: true, book: { title: 'Dune', shareable: true, archived: false } });
    expect(buttons()).toEqual(['Edit', 'Stop sharing', 'Archive']);

    render({ manage: true, book: { title: 'Dune', shareable: false, archived: true } });
    expect(buttons()).toEqual(['Edit', 'Share', 'Restore']);
  });

  it('draws a binding only when there is no picture', () => {
    render({ book: { title: 'Dune' } });
    expect(fixture.nativeElement.querySelector('.cloth').textContent).toContain('Dune');

    render({ book: { title: 'Dune', cover: 'AAAA' } });
    expect(fixture.nativeElement.querySelector('.cloth')).toBeNull();
    expect(fixture.nativeElement.querySelector('img').src).toBe('data:image/jpeg;base64,AAAA');
  });
});
