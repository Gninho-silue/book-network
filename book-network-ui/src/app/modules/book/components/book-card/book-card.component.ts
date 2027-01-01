import { Component, EventEmitter, Input, Output } from '@angular/core';
import { BookResponse } from '../../../../services/models/book-response';
import { BookCoverComponent, coverPicture } from '../../../../shared/book-cover/book-cover.component';
import { RatingComponent } from '../rating/rating.component';

@Component({
  selector: 'app-book-card',
  imports: [BookCoverComponent, RatingComponent],
  templateUrl: './book-card.component.html',
  styleUrl: './book-card.component.scss'
})
export class BookCardComponent {
  @Input() book: BookResponse = {};
  /** Shows the owner's actions instead of the reader's. */
  @Input() manage = false;

  @Output() readonly details = new EventEmitter<BookResponse>();
  @Output() readonly borrow = new EventEmitter<BookResponse>();
  @Output() readonly edit = new EventEmitter<BookResponse>();
  @Output() readonly share = new EventEmitter<BookResponse>();
  @Output() readonly archived = new EventEmitter<BookResponse>();

  get picture(): string | undefined {
    return coverPicture(this.book.cover);
  }
}
