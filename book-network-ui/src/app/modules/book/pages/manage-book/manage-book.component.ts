import {Component, OnInit} from '@angular/core';
import {NgForOf, NgIf} from '@angular/common';
import {BookRequest} from '../../../../services/models/book-request';
import {FormsModule} from '@angular/forms';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {BookService} from '../../../../services/services/book.service';

@Component({
  selector: 'app-manage-book',
  standalone: true,
  imports: [NgIf, NgForOf, FormsModule, RouterLink],
  templateUrl: './manage-book.component.html',
  styleUrls: ['./manage-book.component.scss'],
})
export class ManageBookComponent implements OnInit {
  bookRequest: BookRequest = { authorName: '', isbn: '', synopsis: '', title: '' };
  errorMsg: Array<string> = [];
  selectedPicture: string | undefined;
  selectedBookCover: any;

  constructor(
    private bookService: BookService,
    private router: Router,
    private activatedRoute: ActivatedRoute
  ) {
  }

  ngOnInit(): void {
    const bookId = this.activatedRoute.snapshot.params['bookId'];
    if (bookId) {
      this.bookService.getBookById({
        'book-id': bookId,
      }).subscribe({
        next: (book) => {
          this.bookRequest = {
            id: book.id,
            title: book.title as string,
            authorName: book.authorName as string,
            isbn: book.isbn as string,
            synopsis: book.synopsis as string,
            shareable: book.shareable
          }
           if (book.cover) {
            this.selectedPicture = `data:image/jpg;base64,${book.cover}`
          }
        }
      })
    }
  }

  onFileSelected(event: Event) {

    const input = event.target as HTMLInputElement;
    if (!input.files || input.files.length === 0) {
      this.errorMsg.push("No file selected.");
      return;
    }

    const file = input.files[0];

    if (!file.type.startsWith('image/')) {
      this.errorMsg.push("Invalid file type. Please select an image.");
      return;
    }

    this.selectedBookCover = file;

    const reader: FileReader = new FileReader();
    reader.onload = () => {
      this.selectedPicture = reader.result as string;
    };
    reader.readAsDataURL(file);
  }

  saveBook(){
    this.bookService.saveBook({
      body: this.bookRequest
    }).subscribe({
      next: (bookIk) => {
        this.bookService.uploadBookCoverPicture({
          'book-id': bookIk,
          body: {
            file: this.selectedBookCover
          }
        }).subscribe({
          next: () => {
            this.router.navigate(['/books/my-books']);
          }
        })
      },
      error: err => {
        this.errorMsg = err.error.validationErrors;
      }
    })
  }
}
