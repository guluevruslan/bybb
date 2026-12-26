package io.github.guluevruslan.bybb.data

import android.content.Context
import androidx.room3.Room

fun openDatabase(context: Context): BybbDatabase =
    openDatabaseFile(context, "bybb.db")

fun openDatabaseFile(context: Context, path: String): BybbDatabase =
    Room.databaseBuilder<BybbDatabase>(context.applicationContext, path)
        .configured()
        .build()
