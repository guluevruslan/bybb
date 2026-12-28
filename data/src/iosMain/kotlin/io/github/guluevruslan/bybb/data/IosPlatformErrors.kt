package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.data.backup.IosFileException

internal actual fun isPlatformInputOutputError(error: Throwable): Boolean =
    error is IosFileException
