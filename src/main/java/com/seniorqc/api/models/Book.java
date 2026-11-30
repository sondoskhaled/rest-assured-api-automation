package com.seniorqc.api.models;

/**
 * Book request and response body, as defined by the {@code Book} schema of the OpenAPI document.
 * {@code publishDate} stays a String so that echoed values are compared exactly as sent.
 */
public record Book(int id, String title, String description, int pageCount, String excerpt, String publishDate) {

    public Book withId(int newId) {
        return new Book(newId, title, description, pageCount, excerpt, publishDate);
    }
}
