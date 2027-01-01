package com.example.book_network;

import com.example.book_network.user.User;

import java.util.List;

public final class TestUsers {

    private TestUsers() {
    }

    public static User user(int id, String firstname) {
        return User.builder()
                .id(id).firstname(firstname).lastname("Reader").email(firstname.toLowerCase() + "@example.com")
                .enable(true).roles(List.of())
                .build();
    }
}
