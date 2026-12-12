package com.weldrite.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [ProductEntity::class, CategoryEntity::class, InquiryEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class WeldriteDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun categoryDao(): CategoryDao
    abstract fun inquiryDao(): InquiryDao

    companion object {
        fun create(context: Context): WeldriteDatabase =
            Room.databaseBuilder(context, WeldriteDatabase::class.java, "weldrite.db").build()
    }
}
