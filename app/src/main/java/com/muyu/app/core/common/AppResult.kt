package com.muyu.app.core.common

/**
 * Typed domain errors surfaced across repositories and view models.
 */
sealed interface AppError {
    val message: String

    /** Indicates a failure while reading or writing local storage. */
    data class Storage(override val message: String, val cause: Throwable? = null) : AppError

    /** Indicates a failure during network communication. */
    data class Network(override val message: String, val cause: Throwable? = null) : AppError

    /** Indicates invalid user or external input. */
    data class Validation(override val message: String) : AppError
}

/**
 * Explicit outcome wrapper replacing untyped exceptions across domain boundaries.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

/** Returns the wrapped value when [AppResult.Success], or null on failure. */
fun <T> AppResult<T>.getOrNull(): T? = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> null
}

/** Transforms a successful value while preserving any [AppResult.Failure]. */
inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(value))
    is AppResult.Failure -> this
}

/** Maps both success and failure outcomes into a single target value. */
inline fun <T, R> AppResult<T>.fold(
    onSuccess: (T) -> R,
    onFailure: (AppError) -> R
): R = when (this) {
    is AppResult.Success -> onSuccess(value)
    is AppResult.Failure -> onFailure(error)
}
