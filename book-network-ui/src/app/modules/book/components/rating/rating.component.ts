import { Component, Input } from '@angular/core';

const MAX_RATING = 5;

@Component({
  selector: 'app-rating',
  templateUrl: './rating.component.html',
  styleUrl: './rating.component.scss'
})
export class RatingComponent {
  @Input() rating = 0;

  /** One icon per star, the rating being rounded to the nearest half. */
  get stars(): string[] {
    const halves = Math.round(this.rating * 2);
    return Array.from({ length: MAX_RATING }, (_, index) => {
      const filled = halves - index * 2;
      return filled >= 2 ? 'fas fa-star' : filled === 1 ? 'fas fa-star-half-stroke' : 'far fa-star';
    });
  }
}
