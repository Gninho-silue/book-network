-- A reader has one review per book. Of several existing ones, the latest is kept,
-- as the application now does when a reader reviews a book again.
delete from feedback older
    using feedback newer
where older.book_id = newer.book_id
  and older.created_by = newer.created_by
  and (older.created_date, older.id) < (newer.created_date, newer.id);

alter table feedback
    add constraint one_review_per_reader unique (book_id, created_by);

-- Covered by the constraint above
drop index feedback_book_idx;
