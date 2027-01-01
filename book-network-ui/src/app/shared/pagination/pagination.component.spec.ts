import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PaginationComponent } from './pagination.component';

describe('PaginationComponent', () => {
  let fixture: ComponentFixture<PaginationComponent>;
  let emitted: number[];

  function render(page: number, totalPages: number) {
    fixture = TestBed.createComponent(PaginationComponent);
    fixture.componentRef.setInput('page', page);
    fixture.componentRef.setInput('totalPages', totalPages);
    emitted = [];
    fixture.componentInstance.pageChange.subscribe(value => emitted.push(value));
    fixture.detectChanges();
  }

  const button = (label: string): HTMLButtonElement =>
    fixture.nativeElement.querySelector(`button[aria-label="${label}"]`);

  it('is hidden for a single page', () => {
    render(0, 1);
    expect(fixture.nativeElement.querySelector('nav')).toBeNull();
  });

  it('can move forward as well as backward', () => {
    render(1, 4);
    button('Page 4').click();
    button('Page 1').click();
    button('Next page').click();
    button('Last page').click();
    expect(emitted).toEqual([3, 0, 2, 3]);
  });

  it('disables the buttons that lead nowhere', () => {
    render(0, 3);
    expect(button('Previous page').disabled).toBeTrue();
    expect(button('Next page').disabled).toBeFalse();
    render(2, 3);
    expect(button('Next page').disabled).toBeTrue();
  });

  it('shows five pages around the current one', () => {
    render(9, 20);
    expect(fixture.componentInstance.visiblePages).toEqual([7, 8, 9, 10, 11]);
    render(19, 20);
    expect(fixture.componentInstance.visiblePages).toEqual([15, 16, 17, 18, 19]);
  });
});
