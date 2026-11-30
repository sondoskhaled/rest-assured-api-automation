package com.seniorqc.api.specs;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.ResponseBuilder;
import io.restassured.filter.Filter;
import io.restassured.http.Cookie;
import io.restassured.http.Cookies;
import io.restassured.http.Header;
import io.restassured.http.Headers;
import io.restassured.response.Response;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Keeps sensitive header and cookie values out of reports, failure messages and logs. */
final class SensitiveData {

    /** Header names whose values are never shown. Add new secret-bearing headers here. */
    static final Set<String> HEADERS = Set.of(
            "authorization", "proxy-authorization", "cookie", "set-cookie", "x-api-key", "x-auth-token");

    private static final String MASK = "[REDACTED]";
    /** Group 1 is the cookie name and "=", group 2 the value. */
    private static final Pattern COOKIE_PAIR = Pattern.compile("^([^=;]*=)([^;]*)");

    private SensitiveData() {
    }

    /**
     * The Allure attachment filter. Header values are redacted through the log configuration; request cookies are
     * recorded separately and can only be redacted by name, so the names are collected for each request.
     */
    static Filter allureReport() {
        return (request, response, context) -> {
            List<String> cookieNames = request.getCookies().asList().stream().map(Cookie::getName).toList();
            return new AllureRestAssured()
                    .configureHttpExchange(exchange -> exchange.redactHeaders(HEADERS).redactCookies(cookieNames))
                    .filter(request, response, context);
        };
    }

    /**
     * Masks sensitive response values before anything else sees the response, because REST Assured failure messages
     * print all response headers and cookies. Names and cookie attributes stay visible for diagnosis, and blank values
     * stay as they are so that a blank value never looks like a real one.
     * Must be the last filter added, so that it runs closest to the server.
     */
    static Filter maskResponse() {
        return (request, response, context) -> {
            Response original = context.next(request, response);
            List<Header> headers = original.getHeaders().asList().stream().map(SensitiveData::mask).toList();
            List<Cookie> cookies = original.getDetailedCookies().asList().stream().map(SensitiveData::mask).toList();
            return new ResponseBuilder()
                    .clone(original)
                    .setHeaders(new Headers(headers))
                    .setCookies(new Cookies(cookies))
                    .build();
        };
    }

    private static Header mask(Header header) {
        String name = header.getName().toLowerCase(Locale.ROOT);
        if (!HEADERS.contains(name) || isBlank(header.getValue())) {
            return header;
        }
        if (name.equals("set-cookie")) {
            Matcher cookie = COOKIE_PAIR.matcher(header.getValue());
            if (cookie.find()) {
                return isBlank(cookie.group(2))
                        ? header
                        : new Header(header.getName(), cookie.replaceFirst("$1" + MASK));
            }
        }
        return new Header(header.getName(), MASK);
    }

    /** Copies every attribute of a response cookie, replacing only a non-blank value. */
    private static Cookie mask(Cookie cookie) {
        if (isBlank(cookie.getValue())) {
            return cookie;
        }
        Cookie.Builder masked = new Cookie.Builder(cookie.getName(), MASK)
                .setSecured(cookie.isSecured())
                .setHttpOnly(cookie.isHttpOnly());
        if (cookie.hasPath()) {
            masked.setPath(cookie.getPath());
        }
        if (cookie.hasDomain()) {
            masked.setDomain(cookie.getDomain());
        }
        if (cookie.hasExpiryDate()) {
            masked.setExpiryDate(cookie.getExpiryDate());
        }
        if (cookie.hasMaxAge()) {
            masked.setMaxAge(cookie.getMaxAge());
        }
        if (cookie.hasSameSite()) {
            masked.setSameSite(cookie.getSameSite());
        }
        if (cookie.hasComment()) {
            masked.setComment(cookie.getComment());
        }
        if (cookie.hasVersion()) {
            masked.setVersion(cookie.getVersion());
        }
        return masked.build();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
