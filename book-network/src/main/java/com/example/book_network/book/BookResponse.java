package com.example.book_network.book;

import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BookResponse {

    private Integer id;
    private String title;
    private String authorName;
    private String isbn;
    private String synopsis;
    private  String owner;
    /** Relative to the API root; absent when the book has no picture. */
    private String coverPath;
    private double rate;
    private boolean archived;
    private boolean shareable;
    /** False while the book is on loan. */
    private boolean available;

}
