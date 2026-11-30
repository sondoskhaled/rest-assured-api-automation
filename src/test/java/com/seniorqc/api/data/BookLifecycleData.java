package com.seniorqc.api.data;

import com.seniorqc.api.models.Book;

/** One lifecycle record: a single ID shared by the create and update bodies. */
public record BookLifecycleData(int id, Book create, Book update) {

    public Book bookToCreate() {
        return create.withId(id);
    }

    public Book bookToUpdate() {
        return update.withId(id);
    }

    @Override
    public String toString() {
        return "book id " + id;
    }
}
