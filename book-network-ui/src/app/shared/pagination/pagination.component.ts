import { Component, EventEmitter, Input, Output } from '@angular/core';

/** Page buttons, counted from 0 like the API. Hidden when there is a single page. */
@Component({
  selector: 'app-pagination',
  template: `
    @if (totalPages > 1) {
      <nav aria-label="Pages">
        <button type="button" aria-label="First page" [disabled]="page === 0" (click)="goTo(0)">
          <i class="fas fa-angles-left" aria-hidden="true"></i>
        </button>
        <button type="button" aria-label="Previous page" [disabled]="page === 0" (click)="goTo(page - 1)">
          <i class="fas fa-angle-left" aria-hidden="true"></i>
        </button>
        @for (index of visiblePages; track index) {
          <button type="button" [attr.aria-label]="'Page ' + (index + 1)"
                  [attr.aria-current]="index === page ? 'page' : null" (click)="goTo(index)">{{ index + 1 }}</button>
        }
        <button type="button" aria-label="Next page" [disabled]="isLast" (click)="goTo(page + 1)">
          <i class="fas fa-angle-right" aria-hidden="true"></i>
        </button>
        <button type="button" aria-label="Last page" [disabled]="isLast" (click)="goTo(totalPages - 1)">
          <i class="fas fa-angles-right" aria-hidden="true"></i>
        </button>
      </nav>
    }
  `,
  styleUrl: './pagination.component.scss'
})
export class PaginationComponent {
  @Input() page = 0;
  @Input() totalPages = 0;
  @Output() readonly pageChange = new EventEmitter<number>();

  get isLast(): boolean {
    return this.page >= this.totalPages - 1;
  }

  /** At most five pages, around the current one. */
  get visiblePages(): number[] {
    const count = Math.min(5, this.totalPages);
    const start = Math.min(Math.max(this.page - 2, 0), this.totalPages - count);
    return Array.from({ length: count }, (_, offset) => start + offset);
  }

  goTo(page: number) {
    if (page !== this.page) {
      this.pageChange.emit(page);
    }
  }
}
