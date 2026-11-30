package com.seniorqc.api.tests;

import com.seniorqc.api.services.BooksService;
import com.seniorqc.api.specs.Specs;
import io.qameta.allure.Description;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;

public class BookListTest {

    private final BooksService books = new BooksService();

    @Test(description = "GET all books returns a non-empty collection of books")
    @Description("""
            Status, content type and the structure of each book follow the OpenAPI document.
            A non-empty collection is behavior observed on the live API. The number of books is not checked.""")
    public void listBooksReturnsBookCollection() {
        books.getAll().then()
                .spec(Specs.okJson())
                .body(matchesJsonSchemaInClasspath("schemas/books.json"))
                .body("$", not(empty()));
    }
}
