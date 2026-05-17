package com.solarscope.core.domain

/**
 * A generic wrapper for async operations representing loading, success, or error states.
 * Use this throughout the app for consistent state handling.
 */
sealed class Resource<out T> {
    data object Loading : Resource<Nothing>()
    data class Success<T>(val data: T) : Resource<T>()
    data class Error(val message: String, val throwable: Throwable? = null) : Resource<Nothing>()
}

/**
 * Helpful inline extension to map only the success value while preserving Loading/Error states.
 */
inline fun <T, R> Resource<T>.map(transform: (T) -> R): Resource<R> = when (this) {
    is Resource.Loading -> Resource.Loading
    is Resource.Success -> Resource.Success(transform(data))
    is Resource.Error -> this
}
