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

final class SensitiveData {

    static final Set<String> HEADERS = Set.of(
            "authorization", "proxy-authorization", "cookie", "set-cookie", "x-api-key", "x-auth-token");

    private static final String MASK = "[REDACTED]";
    private static final Pattern COOKIE_PAIR = Pattern.compile("^([^=;]*=)([^;]*)");

    private SensitiveData() {
    }

    static Filter allureReport() {
        return (request, response, context) -> {
            List<String> cookieNames = request.getCookies().asList().stream().map(Cookie::getName).toList();
            return new AllureRestAssured()
                    .configureHttpExchange(exchange -> exchange.redactHeaders(HEADERS).redactCookies(cookieNames))
                    .filter(request, response, context);
        };
    }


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
