import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { BookService } from '../../../../services/services/book.service';
import { FeedbackService } from '../../../../services/services/feedback.service';
import { BookResponse } from '../../../../services/models/book-response';
import { PageResponseFeedbackResponse } from '../../../../services/models/page-response-feedback-response';
import { NgForOf, NgIf } from '@angular/common';
import { RatingComponent } from '../../components/rating/rating.component';

@Component({
    selector: 'app-book-details',
    standalone: true,
    imports: [
        NgIf,
        NgForOf,
        RatingComponent
    ],
    templateUrl: './book-details.component.html',
    styleUrls: ['./book-details.component.scss']
})
export class BookDetailsComponent implements OnInit {

    bookId: number | undefined;
    book: BookResponse = {};
    feedbacks: PageResponseFeedbackResponse = { totalPages: 0, content: [] };
    page = 0;
    size = 5;

    constructor(
        private activatedRoute: ActivatedRoute,
        private bookService: BookService,
        private feedbackService: FeedbackService
    ) {
    }

    ngOnInit(): void {
        this.bookId = this.activatedRoute.snapshot.params['bookId'];
        if (this.bookId) {
            this.fetchBookDetails();
            this.fetchFeedbacks();
        }
    }

    private fetchBookDetails() {
        this.bookService.getBookById({
            'book-id': this.bookId as number
        }).subscribe({
            next: (book) => {
                this.book = book;
            }
        });
    }

    private fetchFeedbacks() {
        this.feedbackService.findAllFeedbackByBook({
            'book-id': this.bookId as number,
            page: this.page,
            size: this.size
        }).subscribe({
            next: (data) => {
                this.feedbacks = data;
            }
        });
    }

    get bookCover(): string {
        return this.book.cover
            ? `data:image/jpg;base64,${this.book.cover}`
            : "https://picsum.photos/200/300";
    }

    goToPage(pageIndex: number) {
        this.page = pageIndex;
        this.fetchFeedbacks();
    }

    goToNextPage() {
        if (this.page < (this.feedbacks.totalPages as number) - 1) {
            this.page++;
            this.fetchFeedbacks();
        }
    }

    goToPreviousPage() {
        if (this.page > 0) {
            this.page--;
            this.fetchFeedbacks();
        }
    }
}
