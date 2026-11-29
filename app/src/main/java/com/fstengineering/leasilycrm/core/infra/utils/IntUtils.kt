package com.fstengineering.leasilycrm.core.infra.utils

fun Int.formatToTwoDigitsDateTime(): String = toString().padStart(2, '0')
