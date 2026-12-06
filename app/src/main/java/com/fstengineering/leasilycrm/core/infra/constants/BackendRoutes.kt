package com.fstengineering.leasilycrm.core.infra.constants

/**
 * As rotas sob `/users` valem até o `leasily-crm-server` publicar as rotas sob `/corretores`:
 * trocar antes quebra o login.
 */
const val SIGN_IN_ROUTE = "/users/sign-in"
const val SIGN_OUT_ROUTE = "/users/sign-out"
const val UPDATE_CORRETOR_ROUTE = "/users/update"
