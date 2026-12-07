package com.fstengineering.leasilycrm.core.domain.utils

enum class ApplicationError : BaseError {
    NoInternet,
    Timeout,
    Unauthorized,
    CorretorCancellation,
    NoCredentialsFound,
    Unknown,
}
