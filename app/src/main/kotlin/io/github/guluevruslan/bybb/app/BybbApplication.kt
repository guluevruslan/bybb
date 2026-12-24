package io.github.guluevruslan.bybb.app

import android.app.Application
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.openDatabase

class BybbApplication : Application() {
    val programs: ProgramRepository by lazy { ProgramRepository(openDatabase(this)) }
}
