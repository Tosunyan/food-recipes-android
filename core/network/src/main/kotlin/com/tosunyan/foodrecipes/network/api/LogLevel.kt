package com.tosunyan.foodrecipes.network.api

/**
 * How much [LoggingInterceptor] logs:
 * - [None]: nothing.
 * - [Basic]: method, endpoint, status, duration and, if the server sends it, the transferred
 *   (possibly compressed) body size.
 * - [Body]: everything in [Basic] plus the whole response body, with the size of the decoded body
 *   instead. The body is read into memory, so use it in debug builds only.
 */
enum class LogLevel {
    None,
    Basic,
    Body,
}
