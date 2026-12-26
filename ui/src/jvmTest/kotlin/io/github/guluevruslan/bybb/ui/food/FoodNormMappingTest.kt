package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.LostDays
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.OwnProduct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class FoodNormMappingTest {
    private val today = LocalDate(2026, 12, 24)

    private val usual = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val carbs = Norm(
        id = "n2",
        name = "Высокие углеводы",
        color = 0xFFC61A,
        macros = Macros(140, 55, 320),
        mealListId = "ml2",
        days = NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)),
        taken = 2L,
    )

    private val fat = Norm(
        id = "n3",
        name = "Высокие жиры",
        color = 0x0B7A4B,
        macros = Macros(140, 85, 175),
        mealListId = "ml1",
        days = NormDays.Weekdays(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)),
        taken = 3L,
    )

    private val mealLists = listOf(
        MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус")),
        MealList("ml2", "Два обеда", listOf("Завтрак", "Обед", "Второй обед", "Ужин", "Перекус")),
    )

    private val noTraining: (LocalDate) -> Boolean = { false }

    @Test
    fun daysTextCoversRulesAndExceptions() {
        assertEquals("каждый день", normDaysText(NormDays.EveryDay, null, "ru"))
        assertEquals("every day", normDaysText(NormDays.EveryDay, null, "en"))
        assertEquals("без расписания", normDaysText(NormDays.None, null, "ru"))
        assertEquals("no schedule", normDaysText(NormDays.None, null, "en"))
        val weekdays = NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
        assertEquals("Пн, Ср", normDaysText(weekdays, null, "ru"))
        assertEquals("Mon, Wed", normDaysText(weekdays, null, "en"))
        val all = DayOfWeek.entries.toSet()
        assertEquals("каждый день", normDaysText(NormDays.Weekdays(all), null, "ru"))
        assertEquals(
            "каждый день, кроме Пн, Ср",
            normDaysText(
                NormDays.EveryDay,
                LostDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), false, false, 0),
                "ru",
            ),
        )
        assertEquals(
            "every day, except Mon, Wed",
            normDaysText(
                NormDays.EveryDay,
                LostDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), false, false, 0),
                "en",
            ),
        )
        assertEquals(
            "нет дней",
            normDaysText(NormDays.EveryDay, LostDays(all, false, false, 0), "ru"),
        )
        assertEquals(
            "каждый день, кроме Пн, Ср, дней тренировок, 2 дат",
            normDaysText(
                NormDays.EveryDay,
                LostDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), true, false, 2),
                "ru",
            ),
        )
        assertEquals("в дни тренировок", normDaysText(NormDays.ByTraining(true, false), null, "ru"))
        assertEquals("on rest days", normDaysText(NormDays.ByTraining(false, true), null, "en"))
        assertEquals("каждый день", normDaysText(NormDays.ByTraining(true, true), null, "ru"))
        assertEquals(
            "в дни отдыха",
            normDaysText(NormDays.ByTraining(true, true), LostDays(emptySet(), true, false, 0), "ru"),
        )
        assertEquals(
            "по датам",
            normDaysText(NormDays.Dates(setOf(today)), null, "ru"),
        )
    }

    @Test
    fun settingsSubtitleShowsCaloriesListAndLostDays() {
        val norms = listOf(usual, carbs, fat)
        assertEquals(
            "2\u00A0110\u00A0ккал, «Обычный», каждый день, кроме Пн, Ср, Сб, Вс",
            normSettingsSubtitle(usual, norms, mealLists, today, noTraining, "ru"),
        )
        assertEquals(
            "2\u00A0335\u00A0ккал, «Два обеда», Пн, Ср",
            normSettingsSubtitle(carbs, norms, mealLists, today, noTraining, "ru"),
        )
        assertEquals(
            "2\u00A0025\u00A0ккал, «Обычный», Сб, Вс",
            normSettingsSubtitle(fat, norms, mealLists, today, noTraining, "ru"),
        )
        assertEquals(
            "2,110\u00A0kcal, \"Обычный\", every day, except Mon, Wed, Sat, Sun",
            normSettingsSubtitle(usual, norms, mealLists, today, noTraining, "en"),
        )
        assertEquals(
            "2\u00A0110\u00A0ккал, «Обычный», каждый день",
            normPlanSubtitle(usual, mealLists, "ru"),
        )
    }

    @Test
    fun settingsRowsHaveColorsAndMeals() {
        val rows = normRows(listOf(usual, carbs), mealLists, today, noTraining, "ru")
        assertEquals(listOf("Обычная", "Высокие углеводы"), rows.map { it.title })
        assertEquals(0x1F3FD6, rows[0].color)
        assertEquals(
            "2\u00A0110\u00A0ккал, «Обычный», каждый день, кроме Пн, Ср",
            rows[0].subtitle,
        )
        assertEquals(
            "2\u00A0335\u00A0ккал, «Два обеда», Пн, Ср",
            rows[1].subtitle,
        )
        val lists = mealListRows(mealLists)
        assertEquals("Обычный", lists[0].title)
        assertEquals("Завтрак, Обед, Второй обед, Ужин, Перекус", lists[1].subtitle)
    }

    @Test
    fun macroSharesAndEditorViewMatchTheMockup() {
        assertEquals(24, macroShare(140, 4, 2335))
        assertEquals(21, macroShare(55, 9, 2335))
        assertEquals(55, macroShare(320, 4, 2335))
        assertEquals(0, macroShare(10, 4, 0))
        val editor = normEditorOf(carbs, NormOrigin.SETTINGS)
        val view = normEditorView(editor, mealLists, "ru")
        assertEquals("Настройка питания", view.parentTitle)
        assertEquals("Название нормы", view.namePlaceholder)
        assertEquals("Высокие углеводы", view.name)
        assertEquals(0xFFC61A, view.selectedColor)
        assertEquals("2\u00A0335", view.kcalNumber)
        assertEquals("ккал в день, считаются из БЖУ", view.kcalLabel)
        assertEquals(listOf("Белки", "Жиры", "Углеводы"), view.macros.map { it.label })
        assertEquals(
            listOf("24% калорий", "21% калорий", "55% калорий"),
            view.macros.map { it.labelHint },
        )
        assertEquals(listOf("140", "55", "320"), view.macros.map { it.value })
        assertEquals("Белки: меньше", view.macros[0].lessLabel)
        assertEquals("Белки: больше", view.macros[0].moreLabel)
        assertEquals("Белки, число", view.macros[0].inputLabel)
        assertEquals(listOf("Обычный", "Два обеда"), view.mealChips.map { it.label })
        assertFalse(view.mealChips[0].selected)
        assertTrue(view.mealChips[1].selected)
        assertEquals("Завтрак, Обед, Второй обед, Ужин, Перекус", view.mealsSubtitle)
        assertEquals("Расписание", view.scheduleTitle)
        assertEquals("Дни недели", view.scheduleRowTitle)
        assertEquals("Пн, Ср", view.scheduleRowSubtitle)
        assertEquals("Удалить норму", view.deleteText)
        assertTrue(view.canSave)

        val english = normEditorView(editor, mealLists, "en")
        assertEquals("Nutrition settings", english.parentTitle)
        assertEquals("Norm name", english.namePlaceholder)
        assertEquals("24% of calories", english.macros[0].labelHint)
        assertEquals("Weekdays", english.scheduleRowTitle)

        val fresh = newNormEditor(NormOrigin.SETUP, "ml1", firstNorm = true, usedColors = emptyList())
        val freshView = normEditorView(fresh, mealLists, "ru")
        assertEquals("Питание", freshView.parentTitle)
        assertEquals("Каждый день", freshView.scheduleRowTitle)
        assertNull(freshView.deleteText)
        assertFalse(freshView.canSave)
        assertEquals("2\u00A0335", normEditorView(editor, mealLists, "ru").kcalNumber)
    }

    @Test
    fun scheduleSheetOffersEveryChoiceAndDraftsEachRule() {
        val options = scheduleOptions(NormDays.EveryDay, "ru")
        assertEquals(
            listOf("Каждый день", "По тренировкам", "Дни недели", "Свои даты", "Без расписания"),
            options.map { it.title },
        )
        assertEquals(listOf(true, true, true, true, true), options.map { it.enabled })
        assertEquals(listOf(true, false, false, false, false), options.map { it.selected })
        val none = scheduleOptions(NormDays.None, "en")
        assertEquals("No schedule", none.last().title)
        assertTrue(none.last().selected)
        assertTrue(none.first().enabled)
        assertEquals(
            listOf("Every day", "By training days", "Weekdays", "By dates", "No schedule"),
            scheduleOptions(NormDays.None, "en").map { it.title },
        )

        val weekdays = NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
        val weekDraft = scheduleDraftOf(weekdays)
        assertEquals(ScheduleOptionKind.WEEKDAYS, weekDraft.kind)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), weekDraft.weekdays)
        assertEquals(weekdays, scheduleDraftDays(weekDraft))
        val training = NormDays.ByTraining(training = true, rest = false)
        val trainingDraft = scheduleDraftOf(training)
        assertEquals(ScheduleOptionKind.BY_TRAINING, trainingDraft.kind)
        assertTrue(trainingDraft.training)
        assertFalse(trainingDraft.rest)
        assertEquals(training, scheduleDraftDays(trainingDraft))
        val dates = NormDays.Dates(setOf(LocalDate(2027, 1, 7)))
        val datesDraft = scheduleDraftOf(dates)
        assertEquals(ScheduleOptionKind.DATES, datesDraft.kind)
        assertEquals(dates, scheduleDraftDays(datesDraft))
        assertEquals(NormDays.EveryDay, scheduleDraftDays(scheduleDraftOf(NormDays.EveryDay)))
        assertEquals(NormDays.None, scheduleDraftDays(scheduleDraftOf(NormDays.None)))
        // Empty choices are not a rule yet.
        assertNull(scheduleDraftDays(ScheduleDraft(ScheduleOptionKind.WEEKDAYS)))
        assertNull(scheduleDraftDays(ScheduleDraft(ScheduleOptionKind.BY_TRAINING)))
        assertNull(scheduleDraftDays(ScheduleDraft(ScheduleOptionKind.DATES)))
    }

    @Test
    fun scheduleCellsShowTakenWeekdaysTrainingAndDates() {
        val norms = listOf(usual, carbs, fat)
        val draft = ScheduleDraft(
            kind = ScheduleOptionKind.WEEKDAYS,
            weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
        )
        val week = weekdayScheduleCells(draft, norms, today, noTraining, carbs.id, "ru")
        assertEquals(listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"), week.map { it.label })
        assertEquals(listOf(true, false, true, false, false, false, false), week.map { it.selected })
        // Monday and Wednesday belong to the norm being edited.
        assertNull(week[0].taken)
        assertEquals("Понедельник", week[0].description)
        assertEquals(usual, week[1].taken)
        assertEquals("Вторник, занят: Обычная", week[1].description)
        assertEquals(fat, week[5].taken)
        assertEquals("Суббота, занят: Высокие жиры", week[5].description)
        assertEquals(listOf(usual, fat), takenNorms(week))

        val englishWeek = weekdayScheduleCells(draft, norms, today, noTraining, carbs.id, "en")
        assertEquals("Mon", englishWeek[0].label)
        assertEquals("Tuesday, taken: Обычная", englishWeek[1].description)

        val trainingDay = trainingScheduleCells(
            draft = ScheduleDraft(kind = ScheduleOptionKind.BY_TRAINING, training = true),
            norms = listOf(usual),
            today = today,
            isTraining = { it == LocalDate(2026, 12, 25) },
            candidateId = carbs.id,
            language = "ru",
        )
        assertEquals(listOf("В дни тренировок", "В дни отдыха"), trainingDay.map { it.label })
        assertEquals(listOf(true, false), trainingDay.map { it.selected })
        assertEquals(usual, trainingDay[0].taken)
        assertEquals("В дни тренировок, занят: Обычная", trainingDay[0].description)
        assertEquals("В дни отдыха, занят: Обычная", trainingDay[1].description)
        assertEquals(listOf(usual), takenNorms(trainingDay))

        val freeTraining = trainingScheduleCells(
            draft = ScheduleDraft(kind = ScheduleOptionKind.BY_TRAINING),
            norms = emptyList(),
            today = today,
            isTraining = noTraining,
            candidateId = null,
            language = "en",
        )
        assertEquals(listOf("On training days", "On rest days"), freeTraining.map { it.label })
        assertEquals(listOf("On training days", "On rest days"), freeTraining.map { it.description })
        assertNull(freeTraining[0].taken)
        assertNull(freeTraining[1].taken)
        assertEquals("свободно", scheduleOwnerText(null, "ru"))
        assertEquals("free", scheduleOwnerText(null, "en"))
        assertEquals("сейчас «Обычная»", scheduleOwnerText(usual, "ru"))
        assertEquals("now “Обычная”", scheduleOwnerText(usual, "en"))
        assertEquals(
            listOf("сейчас «Обычная»", "сейчас «Высокие жиры»"),
            scheduleLegendTexts(takenNorms(week), "ru"),
        )
        assertEquals(
            listOf("now “Обычная”", "now “Высокие жиры”"),
            scheduleLegendTexts(takenNorms(week), "en"),
        )

        val datesDraft = ScheduleDraft(
            kind = ScheduleOptionKind.DATES,
            dates = setOf(LocalDate(2027, 1, 7)),
        )
        val cells = datesScheduleCells(
            draft = datesDraft,
            month = io.github.guluevruslan.bybb.core.history.YearMonth(2027, 1),
            norms = norms,
            today = today,
            isTraining = noTraining,
            candidateId = carbs.id,
            language = "ru",
        )
        assertEquals(35, cells.size)
        assertNull(cells[0])
        val jan1 = cells[4]!!
        assertEquals("1", jan1.label)
        assertEquals("1 января, занят: Обычная", jan1.description)
        assertEquals(usual, jan1.taken)
        val jan4 = cells[7]!!
        assertEquals("4 января", jan4.description)
        assertNull(jan4.taken)
        val jan7 = cells[10]!!
        assertEquals("7 января, занят: Обычная", jan7.description)
        assertTrue(jan7.selected)
        assertEquals("Январь 2027", monthTitle(io.github.guluevruslan.bybb.core.history.YearMonth(2027, 1), "ru"))
        assertEquals("January 2027", monthTitle(io.github.guluevruslan.bybb.core.history.YearMonth(2027, 1), "en"))
        assertEquals("7 января", dayMonthText(LocalDate(2027, 1, 7), "ru"))
        assertEquals("January 7", dayMonthText(LocalDate(2027, 1, 7), "en"))

        // Past dates are disabled, today and later are enabled.
        val december = datesScheduleCells(
            draft = datesDraft,
            month = io.github.guluevruslan.bybb.core.history.YearMonth(2026, 12),
            norms = norms,
            today = today,
            isTraining = noTraining,
            candidateId = carbs.id,
            language = "ru",
        )
        val dec23 = december.filterNotNull().first { it.date == LocalDate(2026, 12, 23) }
        val dec24 = december.filterNotNull().first { it.date == LocalDate(2026, 12, 24) }
        assertFalse(dec23.enabled)
        assertTrue(dec24.enabled)
    }

    @Test
    fun clashRowsAndTextsAreLocalized() {
        val other = usual
        val rows = clashRows(
            listOf(
                io.github.guluevruslan.bybb.core.food.Clash(
                    other,
                    io.github.guluevruslan.bybb.core.food.ClashDays.Weekdays(
                        setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                    ),
                ),
            ),
            "ru",
        )
        assertEquals(1, rows.size)
        assertEquals("Обычная", rows[0].title)
        assertEquals("Пн, Ср", rows[0].subtitle)
        assertEquals(0x1F3FD6, rows[0].color)
        assertEquals(
            "ближайший день: 7 января",
            clashDaysText(
                io.github.guluevruslan.bybb.core.food.ClashDays.SomeDays(LocalDate(2027, 1, 7)),
                "ru",
            ),
        )
        assertEquals(
            "nearest day: January 7",
            clashDaysText(
                io.github.guluevruslan.bybb.core.food.ClashDays.SomeDays(LocalDate(2027, 1, 7)),
                "en",
            ),
        )
        assertEquals(
            "некоторые дни",
            clashDaysText(io.github.guluevruslan.bybb.core.food.ClashDays.SomeDays(null), "ru"),
        )
        assertEquals("some days", clashDaysText(io.github.guluevruslan.bybb.core.food.ClashDays.SomeDays(null), "en"))
        assertEquals("Дни пересекаются", clashTitleText("ru"))
        assertEquals("Days overlap", clashTitleText("en"))
        assertEquals("На один день нужна одна норма. Сейчас заняты:", clashSubtitleText("ru"))
        assertEquals("Отдать норме «Тренировка»", clashGiveText("Тренировка", "ru"))
        assertEquals("Give days to \"Training\"", clashGiveText("Training", "en"))
        assertEquals("Выбрать другие дни", clashOtherText("ru"))
        assertEquals("Choose other days", clashOtherText("en"))
    }

    @Test
    fun colorsAndTitlesAreLocalized() {
        assertEquals(
            listOf("Синий", "Жёлтый", "Зелёный", "Фиолетовый", "Оранжевый"),
            normColorNames("ru"),
        )
        assertEquals(
            listOf("Blue", "Yellow", "Green", "Purple", "Orange"),
            normColorNames("en"),
        )
        assertEquals(5, NORM_COLORS.size)
        assertEquals("Обычный", defaultMealListName("ru"))
        assertEquals("Standard", defaultMealListName("en"))
        assertEquals("Настройка питания", settingsTitleText("ru"))
        assertEquals("Nutrition settings", settingsTitleText("en"))
        assertEquals("Питание", nutritionTitleText("ru"))
        assertEquals("Питание", normParentTitle(NormOrigin.SETUP, "ru"))
        assertEquals("Настройка питания", normParentTitle(NormOrigin.SETTINGS, "ru"))
    }

    @Test
    fun mealListEditorViewAndProblems() {
        val editor = mealListEditorOf(mealLists[1], MealListOrigin.SETTINGS)
        val view = mealListView(editor, "Настройка питания", "ru")
        assertEquals("Настройка питания", view.parentTitle)
        assertEquals("Название списка", view.namePlaceholder)
        assertEquals("Два обеда", view.name)
        assertEquals("Взять за основу", view.presetsTitle)
        assertEquals(listOf("3 раза", "4 раза", "6 раз"), view.presets.map { it.label })
        assertEquals(listOf(3, 4, 6), view.presets.map { it.count })
        assertEquals("Например, второй завтрак", view.mealPlaceholder)
        assertEquals("Удалить список", view.deleteText)
        assertTrue(view.canSave)
        assertNull(view.problem)

        val fresh = newMealListEditor(MealListOrigin.SETTINGS, "ru")
        val freshView = mealListView(fresh, "Настройка питания", "ru")
        assertNull(freshView.deleteText)
        assertFalse(freshView.canSave)
        assertNull(freshView.problem)
        val renamed = fresh.copy(name = "")
        val dirty = mealListWithRowText(renamed, renamed.rows.first().id, "")
        assertEquals("Укажите название", mealListProblem(dirty, "ru"))
        val quoted = mealListView(mealListWithAddedRow(fresh.copy(name = "Мой")), "Настройка питания", "ru")
        assertEquals("Введите названия приёмов пищи", quoted.problem)

        val duplicate = fresh.copy(
            name = "Мой",
            rows = fresh.rows.mapIndexed { index, row ->
                if (index == 1) row.copy(text = "завтрак") else row
            },
        )
        assertEquals("Названия не должны повторяться", mealListProblem(duplicate, "ru"))
        assertEquals(
            "Meal names must be different",
            mealListProblem(duplicate, "en"),
        )
        assertEquals("Meal list: Два обеда", mealListUnsavedSubtitle(editor, "en"))
        assertEquals("Список приёмов: Два обеда", mealListUnsavedSubtitle(editor, "ru"))
        assertEquals("Норма: Обычная", normUnsavedSubtitle(normEditorOf(usual, NormOrigin.SETTINGS), "ru"))
        assertEquals("Удалить норму «Обычная»?", deleteNormQuestion("Обычная", "ru"))
        assertEquals("Её дни вернутся другим нормам.", deleteNormNote("ru"))
        assertEquals("Удалить список «Два обеда»?", deleteMealListQuestion("Два обеда", "ru"))
        assertEquals(
            "Список используют нормы: Обычная, Высокие углеводы",
            mealListUsedMessage(listOf("Обычная", "Высокие углеводы"), "ru"),
        )
        assertEquals(
            "The list is used by norms: Main",
            mealListUsedMessage(listOf("Main"), "en"),
        )
    }

    @Test
    fun ownFoodSubtitleNamesProductsAndDishes() {
        val product = OwnProduct("own:1", "Творог домашний", Nutrients(1490, 140, 90, 30))
        val dish = Dish(
            id = "dish:1",
            name = "Оладьи",
            totalWeight = null,
            parts = listOf(DishPart("egg-boiled", "Яйцо", 500, Nutrients(1550, 126, 106, 11))),
        )
        assertEquals("Оладьи, Творог домашний", ownFoodSubtitle(listOf(product), listOf(dish), "ru"))
        assertEquals("Пока ничего", ownFoodSubtitle(emptyList(), emptyList(), "ru"))
        assertEquals("Nothing yet", ownFoodSubtitle(emptyList(), emptyList(), "en"))
    }
}
