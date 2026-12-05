package com.fstengineering.leasilycrm.sources

import org.jetbrains.kotlin.psi.KtElement

/** Linha, como o editor mostra, em que o elemento está: a do seu nome, se ele declara um. */
fun KtElement.line(): Int = containingKtFile.text.take(textOffset).count { it == '\n' } + 1
