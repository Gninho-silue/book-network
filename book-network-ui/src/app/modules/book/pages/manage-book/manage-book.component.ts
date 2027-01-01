import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { BookRequest } from '../../../../services/models/book-request';
import { BookService } from '../../../../services/services/book.service';
import { BookCoverComponent, coverPicture } from '../../../../shared/book-cover/book-cover.component';
import { errorMessage, validationErrors } from '../../../../shared/http-error';
import { LoadStateComponent, LoadStatus } from '../../../../shared/load-state/load-state.component';

type FieldName = 'title' | 'authorName' | 'isbn' | 'synopsis';

/** The API answers with a code per invalid field. */
const FIELD_ERRORS: Record<string, { field: FieldName; message: string }> = {
  '100': { field: 'title', message: 'Enter the title.' },
  '101': { field: 'authorName', message: 'Enter the author’s name.' },
  '102': { field: 'isbn', message: 'Enter the ISBN.' },
  '103': { field: 'synopsis', message: 'Enter a synopsis.' }
};

@Component({
  selector: 'app-manage-book',
  imports: [BookCoverComponent, FormsModule, LoadStateComponent, RouterLink],
  templateUrl: './manage-book.component.html',
  styleUrl: './manage-book.component.scss'
})
export class ManageBookComponent implements OnInit {
  bookRequest: BookRequest = { authorName: '', isbn: '', synopsis: '', title: '', shareable: false };
  fieldErrors: Partial<Record<FieldName, string>> = {};
  error = '';
  fileError = '';
  selectedPicture?: string;
  selectedBookCover?: File;
  submitting = false;
  editing = false;
  status: LoadStatus = 'ready';
  loadError = '';

  constructor(
    private bookService: BookService,
    private router: Router,
    private activatedRoute: ActivatedRoute
  ) {}

  ngOnInit() {
    this.editing = !!this.activatedRoute.snapshot.params['bookId'];
    if (this.editing) {
      this.load();
    }
  }

  load() {
    this.status = 'loading';
    this.bookService.getBookById({ 'book-id': this.activatedRoute.snapshot.params['bookId'] }).subscribe({
      next: book => {
        this.bookRequest = {
          id: book.id,
          title: book.title as string,
          authorName: book.authorName as string,
          isbn: book.isbn as string,
          synopsis: book.synopsis as string,
          shareable: book.shareable
        };
        this.selectedPicture = coverPicture(book.cover);
        this.status = 'ready';
      },
      error: err => {
        this.loadError = errorMessage(err, 'The book could not be loaded.');
        this.status = 'error';
      }
    });
  }

  onFileSelected(event: Event) {
    const file = (event.target as HTMLInputElement).files?.[0];
    this.fileError = '';
    if (!file) {
      return;
    }
    if (!file.type.startsWith('image/')) {
      this.fileError = 'Choose an image file, such as JPG or PNG.';
      return;
    }
    this.selectedBookCover = file;
    const reader = new FileReader();
    reader.onload = () => this.selectedPicture = reader.result as string;
    reader.readAsDataURL(file);
  }

  saveBook() {
    this.fieldErrors = {};
    this.error = '';
    this.submitting = true;
    this.bookService.saveBook({ body: this.bookRequest }).subscribe({
      next: bookId => {
        // Saving again after a failed upload must update this book, not create another one
        this.bookRequest.id = bookId;
        if (this.selectedBookCover) {
          this.uploadCover(bookId, this.selectedBookCover);
        } else {
          this.leave();
        }
      },
      error: err => {
        this.submitting = false;
        const known = validationErrors(err).map(code => FIELD_ERRORS[code]).filter(Boolean);
        known.forEach(({ field, message }) => this.fieldErrors[field] = message);
        if (!known.length) {
          this.error = errorMessage(err, 'The book could not be saved. Try again in a moment.');
        }
      }
    });
  }

  private uploadCover(bookId: number, file: File) {
    this.bookService.uploadBookCoverPicture({ 'book-id': bookId, body: { file } }).subscribe({
      next: () => this.leave(),
      error: () => {
        this.submitting = false;
        this.error = 'The book is saved, but its cover could not be uploaded. Choose a smaller image or try again.';
      }
    });
  }

  private leave() {
    this.router.navigate(['/books/my-books']);
  }
}
