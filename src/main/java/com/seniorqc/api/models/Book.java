package com.seniorqc.api.models;


public record Book(int id, String title, String description, int pageCount, String excerpt, String publishDate) {

    public Book withId(int newId) {
        return new Book(newId, title, description, pageCount, excerpt, publishDate);
    }
}
