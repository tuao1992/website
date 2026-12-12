package com.weldrite.content

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/** JSON settings shared by the app, the sync tool and the tests. */
@OptIn(ExperimentalSerializationApi::class)
object ContentJson {
    /** Tolerant decoding: unknown fields are ignored and nulls fall back to defaults. */
    val default: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    /** Readable output for the files committed to the repository. */
    val pretty: Json = Json(default) {
        prettyPrint = true
        prettyPrintIndent = "  "
    }
}
