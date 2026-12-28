package io.github.guluevruslan.bybb.data

import java.io.IOException

internal actual fun isPlatformInputOutputError(error: Throwable): Boolean =
    error is IOException
