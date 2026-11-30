package com.seniorqc.api.services;

import com.seniorqc.api.models.Book;
import com.seniorqc.api.specs.Specs;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

public class BooksService {

    private static final String BOOKS = "/api/v1/Books";
    private static final String BOOK_BY_ID = BOOKS + "/{id}";

    public Response getAll() {
        return given().spec(Specs.request()).when().get(BOOKS);
    }

    public Response getById(int id) {
        return given().spec(Specs.request()).when().get(BOOK_BY_ID, id);
    }

    public Response create(Book book) {
        return given().spec(Specs.request()).contentType(ContentType.JSON).body(book).when().post(BOOKS);
    }

    public Response update(int id, Book book) {
        return given().spec(Specs.request()).contentType(ContentType.JSON).body(book).when().put(BOOK_BY_ID, id);
    }

    public Response delete(int id) {
        return given().spec(Specs.request()).when().delete(BOOK_BY_ID, id);
    }
}
