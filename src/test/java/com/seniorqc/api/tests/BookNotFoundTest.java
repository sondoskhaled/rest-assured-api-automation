package com.seniorqc.api.tests;

import com.seniorqc.api.data.BookDataProviders;
import com.seniorqc.api.services.BooksService;
import com.seniorqc.api.specs.Specs;
import io.qameta.allure.Description;
import org.testng.annotations.Test;

public class BookNotFoundTest {

    private final BooksService books = new BooksService();

    @Test(dataProvider = "missingBookIds", dataProviderClass = BookDataProviders.class,
            description = "GET book outside the data range returns 404")
    @Description("""
            Observed behavior: the OpenAPI document lists only status 200 for this operation.
            The live API answers 404 with a problem details body.""")
    public void bookOutsideDataRangeReturns404(Integer id) {
        books.getById(id).then().spec(Specs.notFound());
    }
}
