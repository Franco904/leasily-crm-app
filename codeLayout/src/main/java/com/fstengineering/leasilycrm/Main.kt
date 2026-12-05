package com.fstengineering.leasilycrm

import com.fstengineering.leasilycrm.jumps.JumpSpacing
import java.io.File

/** Corrige no lugar o layout dos `.kt` de [paths], ignorando os demais; só grava o que muda. */
fun main(paths: Array<String>) {
    paths.map { File(it) }.filter { it.extension == "kt" }.forEach { file ->
        val source = file.readText()
        val fixed = JumpSpacing.fix(source)
        if (fixed != source) file.writeText(fixed)
    }
}
