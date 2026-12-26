package io.github.guluevruslan.bybb.data

import androidx.room3.Room

fun openDatabaseFile(path: String): BybbDatabase =
    Room.databaseBuilder<BybbDatabase>(name = path)
        .configured()
        .build()
