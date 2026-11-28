package com.fstengineering.leasilycrm.core.domain.utils

fun Int.formatToTwoDigitsDateTime(): String = toString().padStart(2, '0')
