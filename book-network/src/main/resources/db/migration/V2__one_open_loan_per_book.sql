-- A copy can only be with one reader at a time, even when two requests arrive together.
-- This fails if a book already has several open loans: approve their returns first.
create unique index one_open_loan_per_book
    on book_transaction_history (book_id)
    where returned_approved = false;

create index book_owner_idx on book (owner_id);
create index loan_user_idx on book_transaction_history (user_id);
create index feedback_book_idx on feedback (book_id);
