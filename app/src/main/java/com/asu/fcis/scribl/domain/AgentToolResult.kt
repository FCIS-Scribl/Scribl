package com.asu.fcis.scribl.domain

sealed class AgentToolResult<out T> {
    data class Success<T>(val data: T) : AgentToolResult<T>()
    data class Error(
        val message: String,
        val cause: Throwable? = null
    ) : AgentToolResult<Nothing>()

    fun <R> map(transform: (T) -> R): AgentToolResult<R> = when (this) {
        is Success -> Success(transform(data))
        is Error -> this
    }
}
