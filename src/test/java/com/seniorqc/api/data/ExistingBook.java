package com.seniorqc.api.data;

public record ExistingBook(int id, String title, int pageCount) {

    @Override
    public String toString() {
        return "book id " + id;
    }
}
