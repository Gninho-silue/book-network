import { RatingComponent } from './rating.component';

describe('RatingComponent', () => {
  function summary(rating: number) {
    const component = new RatingComponent();
    component.rating = rating;
    const count = (icon: string) => component.stars.filter(star => star === icon).length;
    return [count('fas fa-star'), count('fas fa-star-half-stroke'), count('far fa-star')];
  }

  it('shows full, half and empty stars rounded to the nearest half', () => {
    expect(summary(0)).toEqual([0, 0, 5]);
    expect(summary(3.5)).toEqual([3, 1, 1]);
    expect(summary(4.1)).toEqual([4, 0, 1]);
    expect(summary(5)).toEqual([5, 0, 0]);
  });
});
