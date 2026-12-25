package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.Sex
import kotlinx.datetime.LocalDate

/** Writes of the body records and the profile from the body screen. */
interface BodyActions {
    suspend fun save(day: LocalDate, values: Map<BodyMetric, Int>, today: LocalDate)
    suspend fun delete(metric: BodyMetric, day: LocalDate)
    suspend fun setSex(sex: Sex?)
    suspend fun setBirthDate(date: LocalDate?)
    suspend fun setHeight(heightMillimetres: Int?)
}

/** The default actions for previews and tests: writes do nothing. */
object NoBodyActions : BodyActions {
    override suspend fun save(day: LocalDate, values: Map<BodyMetric, Int>, today: LocalDate) =
        Unit

    override suspend fun delete(metric: BodyMetric, day: LocalDate) = Unit

    override suspend fun setSex(sex: Sex?) = Unit

    override suspend fun setBirthDate(date: LocalDate?) = Unit

    override suspend fun setHeight(heightMillimetres: Int?) = Unit
}
