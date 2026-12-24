package io.github.guluevruslan.bybb.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

fun openDatabase(context: Context): BybbDatabase =
    Room.databaseBuilder<BybbDatabase>(context.applicationContext, "bybb.db")
        .setDriver(BundledSQLiteDriver())
        .build()
