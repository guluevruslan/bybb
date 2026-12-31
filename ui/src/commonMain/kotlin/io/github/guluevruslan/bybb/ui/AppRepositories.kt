package io.github.guluevruslan.bybb.ui

import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.data.BodyRepository
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.ExerciseRepository
import io.github.guluevruslan.bybb.data.FoodRepository
import io.github.guluevruslan.bybb.data.IntakeRepository
import io.github.guluevruslan.bybb.data.NormRepository
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.data.retry.retryOnFailure
import io.github.guluevruslan.bybb.data.trainingDaysRule
import io.github.guluevruslan.bybb.ui.food.BodyWrite
import io.github.guluevruslan.bybb.ui.food.CalendarKind
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.intake.IntakeSource
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * The repositories of an open [database] and the sources the screens read from them.
 * [today] is the calendar day of the phone.
 */
class AppRepositories(database: BybbDatabase, private val today: () -> LocalDate) {
    val programs = ProgramRepository(database)
    val exercises = ExerciseRepository(database)
    val workouts = WorkoutRepository(database)
    val settings = SettingRepository(database)
    val body = BodyRepository(database) { today() }
    val food = FoodRepository(database, today = { today() }, trainingDays = { trainingDays() })
    val intakes = IntakeRepository(database)
    val norms = NormRepository(database, today = { today() }, trainingDays = { trainingDays() })

    private suspend fun trainingDays(): (LocalDate) -> Boolean = trainingDaysRule(
        today = today(),
        programs = programs.programs.first(),
        history = workouts.history.first(),
        running = workouts.running.first(),
    )

    /** Saves the norms of past days whenever the training days change; runs until cancelled. */
    suspend fun keepPastNorms() {
        retryOnFailure { succeeded ->
            combine(
                programs.programs,
                workouts.history,
                workouts.running,
            ) { _, _, _ -> Unit }.collect {
                norms.freezePastDays()
                succeeded()
            }
        }
    }

    fun foodSource(): FoodSource = FoodSource(
        calendarKind = settings.calendarKind.map { CalendarKind.fromStored(it) },
        setCalendarKind = { kind -> settings.setCalendarKind(kind.name) },
        products = food.products,
        dishes = food.dishes,
        history = food::history,
        day = food::day,
        range = food::range,
        previousDay = food::previousDay,
        addItems = { day, meal, items -> food.add(day, meal, items) },
        addItem = { day, meal, item -> food.add(day, meal, item) },
        addNumbers = food::addNumbers,
        updateAmount = food::updateAmount,
        remove = food::remove,
        restore = food::restore,
        copyMeal = food::copyMeal,
        setChoice = food::setChoice,
        setDayMeals = food::setDayMeals,
        setSkipped = food::setSkipped,
        saveProduct = food::saveProduct,
        updateProduct = food::updateProduct,
        archiveProduct = food::archiveProduct,
        saveDish = food::saveDish,
        updateDish = food::updateDish,
        archiveDish = food::archiveDish,
        countEntries = food::countEntries,
        norms = norms.norms,
        mealLists = norms.mealLists,
        trainingDays = combine(
            programs.programs,
            workouts.history,
            workouts.running,
        ) { programList, history, running ->
            trainingDaysRule(today(), programList, history, running)
        },
        mode = norms.mode,
        plainMeals = norms.plainMeals,
        saveNorm = norms::saveNorm,
        deleteNorm = norms::deleteNorm,
        saveMealList = norms::saveMealList,
        deleteMealList = norms::deleteMealList,
        setMode = norms::setMode,
        setPlainMeals = norms::setPlainMeals,
        freezePastDays = norms::freezePastDays,
        bodyProfile = body.profile,
        bodyRecords = body.records,
        saveBody = ::saveBody,
    )

    private suspend fun saveBody(write: BodyWrite) {
        write.sex?.let { body.setSex(it) }
        write.birthDate?.let { body.setBirthDate(it) }
        write.heightMillimetres?.let { body.setHeight(it) }
        val values = buildMap {
            write.weightGrams?.let { put(BodyMetric.WEIGHT, it) }
            write.bodyFatTenthsPercent?.let { put(BodyMetric.FAT, it) }
        }
        if (values.isNotEmpty()) body.save(write.bodyDay ?: today(), values, today())
    }

    fun intakeSource(): IntakeSource = IntakeSource(
        items = intakes.items,
        records = intakes::records,
        mark = intakes::mark,
        markAll = intakes::markAll,
        clearMark = intakes::clearMark,
        saveItem = intakes::saveItem,
        deleteItem = intakes::deleteItem,
    )
}
