package com.seniorqc.api.data;

/** Stable values of a book served by the API. Dates and filler text are not listed because they are generated. */
public record ExistingBook(int id, String title, int pageCount) {

    @Override
    public String toString() {
        return "book id " + id;
    }
}
