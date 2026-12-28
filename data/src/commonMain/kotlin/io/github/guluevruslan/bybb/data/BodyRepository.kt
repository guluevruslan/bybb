package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.HEIGHT_MAX_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.HEIGHT_MIN_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.body.isValidBirthDate
import io.github.guluevruslan.bybb.core.body.isValidHeight
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private object BodySettingKeys {
    const val SEX = "sex"
    const val BIRTH_DATE = "birth_date"
    const val HEIGHT_MM = "height_mm"
}

class BodyRepository(
    database: BybbDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val now: () -> Instant = { Clock.System.now() },
    private val today: () -> LocalDate = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    },
) {
    private val bodyDao = database.bodyDao()
    private val settingDao = database.settingDao()

    /**
     * All body records, newest day first, then in the order of [BodyMetric].
     * A row with an unknown metric name is skipped and does not break the flow.
     */
    val records: Flow<List<BodyRecord>> = bodyDao.all()
        .map { rows ->
            rows.mapNotNull { row ->
                val metric = BodyMetric.entries.firstOrNull { it.name == row.metric }
                    ?: return@mapNotNull null
                BodyRecord(
                    metric = metric,
                    day = LocalDate.fromEpochDays(row.day),
                    value = row.value,
                )
            }.sortedWith(compareByDescending<BodyRecord> { it.day }.thenBy { it.metric.ordinal })
        }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /**
     * Saved values of [day]. Replaces the values of the same metric and day,
     * keeps other metrics of the day. Every value must be in the range of its metric.
     */
    suspend fun save(day: LocalDate, values: Map<BodyMetric, Int>, today: LocalDate) {
        require(values.isNotEmpty()) { "At least one body metric value is required" }
        values.forEach { (metric, value) ->
            require(BodyInput.inRange(metric, value)) {
                "Value $value of $metric must be in ${metric.min}..${metric.max}"
            }
        }
        require(day <= today) { "Day $day must not be after $today" }
        val epochDay = day.toEpochDays().toInt()
        val updatedAt = now().toEpochMilliseconds()
        bodyDao.save(
            values.map { (metric, value) ->
                BodyRecordEntity(metric = metric.name, day = epochDay, value = value, updatedAt = updatedAt)
            },
        )
    }

    suspend fun delete(metric: BodyMetric, day: LocalDate) {
        bodyDao.delete(metric.name, day.toEpochDays().toInt())
    }

    /**
     * The stored profile. A missing, broken or invalid stored value reads as null
     * and never throws.
     */
    val profile: Flow<BodyProfile> = settingDao.all()
        .map { rows -> toProfile(rows.associate { it.key to it.value }) }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    suspend fun setSex(sex: Sex?) {
        if (sex == null) {
            settingDao.delete(BodySettingKeys.SEX)
        } else {
            settingDao.put(SettingEntity(BodySettingKeys.SEX, sex.name))
        }
    }

    suspend fun setBirthDate(date: LocalDate?) {
        if (date == null) {
            settingDao.delete(BodySettingKeys.BIRTH_DATE)
        } else {
            require(isValidBirthDate(date, today())) { "Birth date $date is not valid" }
            settingDao.put(SettingEntity(BodySettingKeys.BIRTH_DATE, date.toString()))
        }
    }

    suspend fun setHeight(heightMillimetres: Int?) {
        if (heightMillimetres == null) {
            settingDao.delete(BodySettingKeys.HEIGHT_MM)
        } else {
            require(isValidHeight(heightMillimetres)) {
                "heightMillimetres must be in " +
                    "$HEIGHT_MIN_MILLIMETRES..$HEIGHT_MAX_MILLIMETRES, was $heightMillimetres"
            }
            settingDao.put(SettingEntity(BodySettingKeys.HEIGHT_MM, heightMillimetres.toString()))
        }
    }

    private fun toProfile(values: Map<String, String>): BodyProfile {
        val todayDate = today()
        val sex = values[BodySettingKeys.SEX]?.let { raw ->
            Sex.entries.firstOrNull { it.name == raw }
        }
        val birthDate = values[BodySettingKeys.BIRTH_DATE]?.let { raw ->
            runCatching { LocalDate.parse(raw) }
                .getOrNull()
                ?.takeIf { isValidBirthDate(it, todayDate) }
        }
        val height = values[BodySettingKeys.HEIGHT_MM]
            ?.toIntOrNull()
            ?.takeIf(::isValidHeight)
        return BodyProfile(sex = sex, birthDate = birthDate, heightMillimetres = height)
    }
}
