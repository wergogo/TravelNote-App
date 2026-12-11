package com.wergogo.travelnote.data.source.firebase

/** The entry collections under `trips/{id}/days/{date}/`; the security rules accept exactly these. */
internal val ENTRY_KINDS = listOf("events", "expenses", "notes")

/** Firestore's limit on the number of writes in one batch. */
internal const val MAX_WRITES_PER_BATCH = 500
