package com.makapp.kaizen.core.common

// Not `Result`: it would shadow `kotlin.Result`.
sealed interface KResult<out T> {
    data class Success<out T>(val value: T) : KResult<T>
    data class Failure(val error: KError) : KResult<Nothing>
}
