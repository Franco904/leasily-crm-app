package com.fstengineering.leasilycrm.core.domain.utils

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Erros de domínio carregados por um erro devolvido por uma factory de domínio: o próprio
 * [DomainError] ou a lista de um [ValidationErrors]. Um [ApplicationError] não carrega erro de
 * domínio: a lista vem vazia.
 */
fun BaseError.toDomainErrors(): ImmutableList<DomainError> = when (this) {
    is DomainError -> persistentListOf(this)
    is ValidationErrors -> errors
    is ApplicationError -> persistentListOf()
}
