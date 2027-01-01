import { Component, inject, Input } from '@angular/core';
import { ApiConfiguration } from '../../services/api-configuration';

/** Cloth colours of the bindings drawn for books without a picture: [cloth, lettering]. */
const CLOTHS = [
  ['#7a2f3b', '#f6dfa4'],
  ['#1f4e6b', '#e6eef2'],
  ['#3f5b2c', '#f3e9b8'],
  ['#c98a1b', '#2b1d05'],
  ['#4a3a63', '#eadff5'],
  ['#2b6f6a', '#e3f4ef']
];

/** The book's picture or, without one, a binding whose colour always matches the same title. */
@Component({
  selector: 'app-book-cover',
  template: `
    @if (source && source !== failedSource) {
      <img [src]="source" alt="" loading="lazy" (error)="failedSource = source">
    } @else {
      <div class="cloth" [style.background-color]="cloth[0]" [style.color]="cloth[1]" aria-hidden="true">
        <span class="title">{{ title || 'Untitled' }}</span>
        <span class="author">{{ author }}</span>
      </div>
    }
  `,
  styleUrl: './book-cover.component.scss'
})
export class BookCoverComponent {
  @Input() title = '';
  @Input() author = '';
  /** Path given by the API. */
  @Input() coverPath?: string;
  /** Data URL of a picture that is not uploaded yet; it replaces the stored one. */
  @Input() preview?: string;

  /** A picture that cannot be loaded gives way to the binding. */
  protected failedSource?: string;
  private readonly api = inject(ApiConfiguration);

  get source(): string | undefined {
    return this.preview ?? (this.coverPath && `${this.api.rootUrl}/${this.coverPath}`);
  }

  get cloth(): string[] {
    let hash = 0;
    for (const char of this.title) {
      hash = (hash * 31 + char.charCodeAt(0)) >>> 0;
    }
    return CLOTHS[hash % CLOTHS.length];
  }
}
