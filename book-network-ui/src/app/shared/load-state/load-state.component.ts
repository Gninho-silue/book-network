import { Component, EventEmitter, Input, Output } from '@angular/core';

export type LoadStatus = 'loading' | 'error' | 'ready';

/** Placeholder while a page loads, and a way to retry when loading fails. */
@Component({
  selector: 'app-load-state',
  template: `
    @if (status === 'loading') {
      <div role="status">
        <span class="visually-hidden">Loading</span>
        <div [class.shelf]="shape === 'books'" aria-hidden="true">
          @for (item of placeholders; track item) {
            <div class="placeholder" [class.book]="shape === 'books'"></div>
          }
        </div>
      </div>
    } @else if (status === 'error') {
      <div class="empty" role="alert">
        <h2>This page did not load</h2>
        <p>{{ message }}</p>
        <button type="button" class="btn" (click)="retry.emit()">Try again</button>
      </div>
    }
  `,
  styleUrl: './load-state.component.scss'
})
export class LoadStateComponent {
  @Input() status: LoadStatus = 'loading';
  @Input() message = '';
  @Input() shape: 'books' | 'rows' = 'rows';
  @Output() readonly retry = new EventEmitter<void>();

  protected readonly placeholders = [1, 2, 3, 4, 5];
}
