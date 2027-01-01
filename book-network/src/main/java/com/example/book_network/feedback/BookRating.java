package com.example.book_network.feedback;

/** Average note of a book, computed by the database. */
public record BookRating(Integer bookId, Double average) {

    /** Rounded to one decimal; 0 when no review has a note. */
    public double rounded() {
        return average == null ? 0.0 : Math.round(average * 10.0) / 10.0;
    }
}
