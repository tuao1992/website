package com.weldrite.app.data.local

import androidx.room.TypeConverter
import com.weldrite.content.ContentJson
import com.weldrite.content.model.PackagingTable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

/** Stores list and table columns as JSON text. */
class Converters {
    private val json = ContentJson.default
    private val strings = ListSerializer(String.serializer())

    @TypeConverter
    fun fromStrings(value: List<String>): String = json.encodeToString(strings, value)

    @TypeConverter
    fun toStrings(value: String): List<String> = if (value.isBlank()) emptyList() else json.decodeFromString(strings, value)

    @TypeConverter
    fun fromTable(value: PackagingTable): String = json.encodeToString(PackagingTable.serializer(), value)

    @TypeConverter
    fun toTable(value: String): PackagingTable =
        if (value.isBlank()) PackagingTable.EMPTY else json.decodeFromString(PackagingTable.serializer(), value)
}
