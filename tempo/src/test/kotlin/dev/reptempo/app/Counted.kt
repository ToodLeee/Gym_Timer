package dev.reptempo.app

import dev.reptempo.app.domain.catalog

/** The catalog as counted sets of eight. Out of the box every exercise runs until you stop. */
val counted = catalog.map { it.copy(endless = false) }
