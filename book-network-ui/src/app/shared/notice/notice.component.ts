import { Component, EventEmitter, Input, OnChanges, OnDestroy, Output } from '@angular/core';

const SUCCESS_DURATION_MS = 5000;

/** Result of an action. Successes disappear on their own, errors stay until closed. */
@Component({
  selector: 'app-notice',
  template: `
    @if (message) {
      <div class="notice" [class.error]="level === 'error'" [attr.role]="level === 'error' ? 'alert' : 'status'">
        <span>{{ message }}</span>
        <button type="button" aria-label="Close message" (click)="close()">
          <i class="fas fa-xmark" aria-hidden="true"></i>
        </button>
      </div>
    }
  `,
  styleUrl: './notice.component.scss'
})
export class NoticeComponent implements OnChanges, OnDestroy {
  @Input() message = '';
  @Output() readonly messageChange = new EventEmitter<string>();
  @Input() level: 'success' | 'error' = 'success';

  private timer?: ReturnType<typeof setTimeout>;

  ngOnChanges() {
    clearTimeout(this.timer);
    if (this.message && this.level === 'success') {
      this.timer = setTimeout(() => this.close(), SUCCESS_DURATION_MS);
    }
  }

  ngOnDestroy() {
    clearTimeout(this.timer);
  }

  close() {
    this.message = '';
    this.messageChange.emit('');
  }
}
