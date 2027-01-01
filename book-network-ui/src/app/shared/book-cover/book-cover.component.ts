import { Component, Input } from '@angular/core';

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
    @if (picture) {
      <img [src]="picture" alt="">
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
  /** Data URL of the picture. */
  @Input() picture?: string;

  get cloth(): string[] {
    let hash = 0;
    for (const char of this.title) {
      hash = (hash * 31 + char.charCodeAt(0)) >>> 0;
    }
    return CLOTHS[hash % CLOTHS.length];
  }
}

/** The API sends covers as Base64. */
export function coverPicture(cover?: string): string | undefined {
  return cover ? `data:image/jpeg;base64,${cover}` : undefined;
}
