import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { BookResponse } from '../../../../services/models/book-response';
import { PageResponseFeedbackResponse } from '../../../../services/models/page-response-feedback-response';
import { BookService } from '../../../../services/services/book.service';
import { FeedbackService } from '../../../../services/services/feedback.service';
import { BookCoverComponent, coverPicture } from '../../../../shared/book-cover/book-cover.component';
import { errorMessage } from '../../../../shared/http-error';
import { LoadStateComponent, LoadStatus } from '../../../../shared/load-state/load-state.component';
import { PaginationComponent } from '../../../../shared/pagination/pagination.component';
import { RatingComponent } from '../../components/rating/rating.component';

@Component({
  selector: 'app-book-details',
  imports: [BookCoverComponent, LoadStateComponent, PaginationComponent, RatingComponent],
  templateUrl: './book-details.component.html',
  styleUrl: './book-details.component.scss'
})
export class BookDetailsComponent implements OnInit {
  book: BookResponse = {};
  status: LoadStatus = 'loading';
  loadError = '';

  feedbacks: PageResponseFeedbackResponse = { totalPages: 0, content: [] };
  page = 0;
  readonly size = 5;
  reviewsStatus: LoadStatus = 'loading';
  reviewsError = '';

  constructor(
    private activatedRoute: ActivatedRoute,
    private bookService: BookService,
    private feedbackService: FeedbackService
  ) {}

  ngOnInit() {
    this.loadBook();
    this.loadReviews();
  }

  loadBook() {
    this.status = 'loading';
    this.bookService.getBookById({ 'book-id': this.bookId }).subscribe({
      next: book => {
        this.book = book;
        this.status = 'ready';
      },
      error: err => {
        this.loadError = err.status === 404
          ? 'This book does not exist or has been removed.'
          : errorMessage(err, 'The book could not be loaded.');
        this.status = 'error';
      }
    });
  }

  loadReviews(page = this.page) {
    this.page = page;
    this.reviewsStatus = 'loading';
    this.feedbackService.findAllFeedbackByBook({ 'book-id': this.bookId, page, size: this.size }).subscribe({
      next: data => {
        this.feedbacks = data;
        this.reviewsStatus = 'ready';
      },
      error: err => {
        this.reviewsError = errorMessage(err, 'The reviews could not be loaded.');
        this.reviewsStatus = 'error';
      }
    });
  }

  get picture(): string | undefined {
    return coverPicture(this.book.cover);
  }

  private get bookId(): number {
    return this.activatedRoute.snapshot.params['bookId'];
  }
}
