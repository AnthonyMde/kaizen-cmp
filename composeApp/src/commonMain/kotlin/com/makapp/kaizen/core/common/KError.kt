package com.makapp.kaizen.core.common

interface KError

/** What any call can fail with. A feature's own cases are a sealed `XError` in its `domain/`. */
sealed interface CommonError : KError {
    data object NetworkUnreachable : CommonError
    data object SessionMissing : CommonError
    data object Server : CommonError
    data object Unknown : CommonError
}
