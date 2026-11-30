package com.seniorqc.api.specs;

import com.seniorqc.api.config.Config;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;

import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

public final class Specs {

    private static final Logger LOG = LoggerFactory.getLogger(Specs.class);

    private Specs() {
    }

    public static RequestSpecification request() {
        return new RequestSpecBuilder()
                .setBaseUri(Config.baseUrl())
                .setAccept(ContentType.JSON)
                .setConfig(RestAssuredConfig.config().httpClient(HttpClientConfig.httpClientConfig()
                        .connectTimeout(Config.connectTimeout())
                        .readTimeout(Config.readTimeout()))
                        .logConfig(LogConfig.logConfig().blacklistHeaders(SensitiveData.HEADERS)))
                .addFilter(SensitiveData.allureReport())
                .addFilter(executionLog())
                .addFilter(SensitiveData.maskResponse())
                .build();
    }

    public static ResponseSpecification okJson() {
        return new ResponseSpecBuilder()
                .expectStatusCode(200)
                .expectContentType(ContentType.JSON)
                .build();
    }

    public static ResponseSpecification okEmpty() {
        return new ResponseSpecBuilder()
                .expectStatusCode(200)
                .expectBody(emptyString())
                .build();
    }

    public static ResponseSpecification notFound() {
        return new ResponseSpecBuilder()
                .expectStatusCode(404)
                .expectHeader("Content-Type", startsWith("application/problem+json"))
                .expectBody("status", equalTo(404))
                .expectBody("title", equalTo("Not Found"))
                .build();
    }

    private static Filter executionLog() {
        return (request, response, context) -> {
            String call = request.getMethod() + " " + URI.create(request.getURI()).getPath();
            try {
                Response result = context.next(request, response);
                LOG.info("{} -> {} in {} ms", call, result.statusCode(), result.time());
                return result;
            } catch (Exception e) {
                LOG.error("{} failed: {}", call, e.getClass().getSimpleName());
                throw e;
            }
        };
    }
}
