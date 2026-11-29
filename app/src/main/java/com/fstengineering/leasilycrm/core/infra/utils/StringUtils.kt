package com.fstengineering.leasilycrm.core.infra.utils

import java.text.Normalizer

fun String.normalizeEncoding(): String =
    Normalizer.normalize(this, Normalizer.Form.NFC)?.trim() ?: this.trim()
