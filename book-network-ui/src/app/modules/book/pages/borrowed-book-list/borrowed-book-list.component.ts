import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { BorrowedBookResponse } from '../../../../services/models/borrowed-book-response';
import { FeedbackRequest } from '../../../../services/models/feedback-request';
import { PageResponseBorrowedBookResponse } from '../../../../services/models/page-response-borrowed-book-response';
import { BookService } from '../../../../services/services/book.service';
import { FeedbackService } from '../../../../services/services/feedback.service';
import { errorMessage } from '../../../../shared/http-error';
import { LoadStateComponent, LoadStatus } from '../../../../shared/load-state/load-state.component';
import { NoticeComponent } from '../../../../shared/notice/notice.component';
import { PaginationComponent } from '../../../../shared/pagination/pagination.component';
import { RatingComponent } from '../../components/rating/rating.component';

@Component({
  selector: 'app-borrowed-book-list',
  imports: [FormsModule, LoadStateComponent, NoticeComponent, PaginationComponent, RatingComponent, RouterLink],
  templateUrl: './borrowed-book-list.component.html',
  styleUrl: './borrowed-book-list.component.scss'
})
export class BorrowedBookListComponent implements OnInit {
  borrowedBooks: PageResponseBorrowedBookResponse = { totalPages: 0 };
  feedbackRequest: FeedbackRequest = { bookId: 0, comment: '', note: 0 };
  selectedBook?: BorrowedBookResponse;
  submitting = false;
  page = 0;
  readonly size = 10;
  status: LoadStatus = 'loading';
  loadError = '';
  message = '';
  level: 'success' | 'error' = 'success';

  constructor(
    private bookService: BookService,
    private feedbackService: FeedbackService
  ) {}

  ngOnInit() {
    this.load();
  }

  load(page = this.page) {
    this.page = page;
    this.status = 'loading';
    this.bookService.findAllBorrowedBooks({ page, size: this.size }).subscribe({
      next: resp => {
        this.borrowedBooks = resp;
        this.status = 'ready';
      },
      error: err => {
        this.loadError = errorMessage(err, 'The books you borrowed could not be loaded.');
        this.status = 'error';
      }
    });
  }

  selectBook(book: BorrowedBookResponse) {
    this.selectedBook = book;
    this.feedbackRequest = { bookId: book.id as number, comment: '', note: 0 };
  }

  /** The API refuses a review without a rating or a comment. */
  get reviewComplete(): boolean {
    return !!this.feedbackRequest.note && this.feedbackRequest.comment.trim().length > 0;
  }

  returnBook(withReview: boolean) {
    const title = this.selectedBook?.title;
    this.message = '';
    this.submitting = true;
    this.bookService.returnBorrowBook({ 'book-id': this.selectedBook?.id as number }).subscribe({
      next: () => {
        if (withReview) {
          this.sendReview(title);
        } else {
          this.finish('success', `You returned “${title}”.`);
        }
      },
      error: err => {
        this.submitting = false;
        this.level = 'error';
        this.message = errorMessage(err, `“${title}” could not be returned.`);
      }
    });
  }

  private sendReview(title?: string) {
    this.feedbackService.saveFeedback({ body: this.feedbackRequest }).subscribe({
      next: () => this.finish('success', `You returned “${title}”. Your review is published.`),
      error: () => this.finish('error', `You returned “${title}”, but your review could not be published.`)
    });
  }

  private finish(level: 'success' | 'error', message: string) {
    this.submitting = false;
    this.selectedBook = undefined;
    this.level = level;
    this.message = message;
    this.load();
  }
}
