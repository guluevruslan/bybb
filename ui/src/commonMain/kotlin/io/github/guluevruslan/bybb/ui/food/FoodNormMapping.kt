package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.CLASH_DAYS_AHEAD
import io.github.guluevruslan.bybb.core.food.Clash
import io.github.guluevruslan.bybb.core.food.ClashDays
import io.github.guluevruslan.bybb.core.food.LostDays
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.defaultMeals
import io.github.guluevruslan.bybb.core.food.lostDays
import io.github.guluevruslan.bybb.core.food.ownerOf
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.ui.common.russianPlural
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

/** The name of the usual meal list created with the first norm. */
fun defaultMealListName(language: String): String =
    if (isRussian(language)) "Обычный" else "Standard"

/** The title of the nutrition settings board. */
fun settingsTitleText(language: String): String =
    if (isRussian(language)) "Настройка питания" else "Nutrition settings"

/** The title of the nutrition tab. */
fun nutritionTitleText(language: String): String =
    if (isRussian(language)) "Питание" else "Nutrition"

/** The parent title of the norm editor, depending on where it was opened from. */
fun normParentTitle(origin: NormOrigin, language: String): String = when (origin) {
    NormOrigin.SETTINGS -> settingsTitleText(language)
    NormOrigin.SETUP, NormOrigin.SETUP_CHECK, NormOrigin.DAY -> nutritionTitleText(language)
}

/** The accessible names of the five norm colors, aligned with [NORM_COLORS]. */
fun normColorNames(language: String): List<String> =
    if (isRussian(language)) {
        listOf("Синий", "Жёлтый", "Зелёный", "Фиолетовый", "Оранжевый")
    } else {
        listOf("Blue", "Yellow", "Green", "Purple", "Orange")
    }

private fun weekdayShortNames(language: String): List<String> =
    if (isRussian(language)) {
        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    } else {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    }

private fun weekdayFullNames(language: String): List<String> =
    if (isRussian(language)) {
        listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
    } else {
        listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    }

private fun monthNames(language: String): List<String> =
    if (isRussian(language)) {
        listOf(
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
        )
    } else {
        listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        )
    }

private fun monthNamesGenitive(language: String): List<String> =
    if (isRussian(language)) {
        listOf(
            "января", "февраля", "марта", "апреля", "мая", "июня",
            "июля", "августа", "сентября", "октября", "ноября", "декабря",
        )
    } else {
        monthNames(language)
    }

/** "Январь 2027" or "January 2027". */
fun monthTitle(month: YearMonth, language: String): String =
    "${monthNames(language)[month.month - 1]} ${month.year}"

/** "7 января" or "January 7". */
fun dayMonthText(date: LocalDate, language: String): String {
    val months = monthNamesGenitive(language)
    val month = months[date.month.ordinal]
    return if (isRussian(language)) "${date.day} $month" else "$month ${date.day}"
}

/** The short weekdays of [days] in the calendar order, e.g. "Пн, Ср". */
fun weekdayListText(days: Set<DayOfWeek>, language: String): String {
    val names = weekdayShortNames(language)
    return DayOfWeek.entries
        .sortedBy { it.isoDayNumber }
        .filter { it in days }
        .joinToString(", ") { names[it.isoDayNumber - 1] }
}

private fun datesExceptText(count: Int, language: String): String {
    if (isRussian(language)) {
        val word = russianPlural(count, "даты", "дат", "дат")
        return "$count $word"
    }
    return if (count == 1) "1 date" else "$count dates"
}

/**
 * The days rule as a text for the settings and the check step, with the days taken by
 * later norms removed: "каждый день, кроме Пн, Ср".
 */
fun normDaysText(days: NormDays, lost: LostDays?, language: String): String {
    val ru = isRussian(language)
    val noDays = if (ru) "нет дней" else "no days"
    val everyDay = if (ru) "каждый день" else "every day"
    val except = if (ru) "кроме" else "except"
    fun withExcept(base: String, extras: List<String>): String =
        if (extras.isEmpty()) base else "$base, $except ${extras.joinToString(", ")}"
    return when (days) {
        NormDays.None -> if (ru) "без расписания" else "no schedule"
        NormDays.EveryDay -> {
            if (lost == null) return everyDay
            if (lost.weekdays.size == 7) return noDays
            val extras = mutableListOf<String>()
            if (lost.weekdays.isNotEmpty()) extras += weekdayListText(lost.weekdays, language)
            if (lost.lostToTraining) extras += if (ru) "дней тренировок" else "training days"
            if (lost.lostToRest) extras += if (ru) "дней отдыха" else "rest days"
            if (lost.lostDates > 0) extras += datesExceptText(lost.lostDates, language)
            withExcept(everyDay, extras)
        }
        is NormDays.Weekdays -> {
            val remaining = if (lost == null) days.days else days.days - lost.weekdays
            if (remaining.isEmpty()) return noDays
            val base = if (remaining.size == 7) everyDay else weekdayListText(remaining, language)
            if (lost == null) return base
            val extras = mutableListOf<String>()
            if (lost.lostToTraining) extras += if (ru) "дней тренировок" else "training days"
            if (lost.lostToRest) extras += if (ru) "дней отдыха" else "rest days"
            if (lost.lostDates > 0) extras += datesExceptText(lost.lostDates, language)
            withExcept(base, extras)
        }
        is NormDays.ByTraining -> {
            val training = days.training && lost?.lostToTraining != true
            val rest = days.rest && lost?.lostToRest != true
            when {
                !training && !rest -> noDays
                training && rest -> everyDay
                training -> if (ru) "в дни тренировок" else "on training days"
                else -> if (ru) "в дни отдыха" else "on rest days"
            }
        }
        is NormDays.Dates -> {
            val base = if (ru) "по датам" else "on dates"
            val extras = if (lost != null && lost.lostDates > 0) {
                listOf(datesExceptText(lost.lostDates, language))
            } else {
                emptyList()
            }
            withExcept(base, extras)
        }
    }
}

private fun mealListName(mealListId: String, mealLists: List<MealList>, language: String): String =
    mealLists.firstOrNull { it.id == mealListId }?.name ?: defaultMealListName(language)

private fun quoted(text: String, language: String): String =
    if (isRussian(language)) "«$text»" else "\"$text\""

/** The line of a norm in the check step: "2 110 ккал, «Обычный», каждый день". */
fun normPlanSubtitle(norm: Norm, mealLists: List<MealList>, language: String): String =
    "${kcalText(norm.macros.kcal, language)}, " +
        "${quoted(mealListName(norm.mealListId, mealLists, language), language)}, " +
        normDaysText(norm.days, null, language)

/** The line of a norm in the settings, with the days taken by later norms removed. */
fun normSettingsSubtitle(
    norm: Norm,
    norms: List<Norm>,
    mealLists: List<MealList>,
    today: LocalDate,
    trainingDays: (LocalDate) -> Boolean,
    language: String,
): String {
    val lost = lostDays(norm, norms, today, trainingDays)
    return "${kcalText(norm.macros.kcal, language)}, " +
        "${quoted(mealListName(norm.mealListId, mealLists, language), language)}, " +
        normDaysText(norm.days, lost, language)
}

/** One row of the norms list in the settings. */
data class NormRowView(
    val id: String,
    val title: String,
    val subtitle: String,
    val color: Int,
)

/** The rows of the norms list in the settings. */
fun normRows(
    norms: List<Norm>,
    mealLists: List<MealList>,
    today: LocalDate,
    trainingDays: (LocalDate) -> Boolean,
    language: String,
): List<NormRowView> = norms.map { norm ->
    NormRowView(
        id = norm.id,
        title = norm.name,
        subtitle = normSettingsSubtitle(norm, norms, mealLists, today, trainingDays, language),
        color = norm.color,
    )
}

/** One row of the meal lists in the settings. */
data class MealListRowView(
    val id: String,
    val title: String,
    val subtitle: String,
)

/** The rows of the meal lists in the settings. */
fun mealListRows(lists: List<MealList>): List<MealListRowView> = lists.map { list ->
    MealListRowView(id = list.id, title = list.name, subtitle = list.meals.joinToString(", "))
}

/** The names of the own products and dishes under their row in the settings. */
fun ownFoodSubtitle(products: List<OwnProduct>, dishes: List<Dish>, language: String): String {
    val names = mineRows(products, dishes, language).map { it.title }
    if (names.isEmpty()) return if (isRussian(language)) "Пока ничего" else "Nothing yet"
    return names.joinToString(", ")
}

/** The percent of the calories of a macro: 4 kcal per gram of protein and carbs, 9 per fat. */
fun macroShare(grams: Int, kcalPerGram: Int, totalKcal: Int): Int {
    if (totalKcal <= 0) return 0
    return (grams * kcalPerGram * 100 + totalKcal / 2) / totalKcal
}

/** The three macro steppers of the norm screen with their share of calories. */
fun normMacroFields(editor: NormEditorState, language: String): List<StepField> {
    val ru = isRussian(language)
    val grams = if (ru) "г" else "g"
    val protein = parseNormGrams(editor.proteinText) ?: 0
    val fat = parseNormGrams(editor.fatText) ?: 0
    val carbs = parseNormGrams(editor.carbsText) ?: 0
    val kcal = 4 * protein + 9 * fat + 4 * carbs
    val shareWord = if (ru) "калорий" else "of calories"
    fun field(label: String, share: Int, value: String): StepField = StepField(
        label = label,
        labelHint = "$share% $shareWord",
        value = value,
        placeholder = "0",
        suffix = grams,
        lessLabel = "$label: ${if (ru) "меньше" else "less"}",
        moreLabel = "$label: ${if (ru) "больше" else "more"}",
        inputLabel = "$label, ${if (ru) "число" else "number"}",
    )
    return listOf(
        field(if (ru) "Белки" else "Protein", macroShare(protein, 4, kcal), editor.proteinText),
        field(if (ru) "Жиры" else "Fat", macroShare(fat, 9, kcal), editor.fatText),
        field(if (ru) "Углеводы" else "Carbs", macroShare(carbs, 4, kcal), editor.carbsText),
    )
}

/** The text of the days rule on the norm screen. */
fun normRuleTitle(days: NormDays, language: String): String {
    val ru = isRussian(language)
    return when (days) {
        NormDays.EveryDay -> if (ru) "Каждый день" else "Every day"
        NormDays.None -> if (ru) "Без расписания" else "No schedule"
        is NormDays.Weekdays -> if (ru) "Дни недели" else "Weekdays"
        is NormDays.ByTraining -> if (ru) "По тренировкам" else "By training days"
        is NormDays.Dates -> if (ru) "Свои даты" else "By dates"
    }
}

/** The line under the days rule on the norm screen, or null when it has none. */
fun normRuleSubtitle(days: NormDays, language: String): String? {
    val ru = isRussian(language)
    return when (days) {
        is NormDays.Weekdays -> weekdayListText(days.days, language)
        is NormDays.ByTraining -> when {
            days.training && days.rest -> if (ru) "тренировки и отдых" else "training and rest"
            days.training -> if (ru) "тренировки" else "training"
            else -> if (ru) "отдых" else "rest"
        }
        is NormDays.Dates -> if (ru) "выбранные даты" else "chosen dates"
        else -> null
    }
}

/** One choice of the schedule sheet of the norm. */
enum class ScheduleOptionKind {
    EVERY_DAY,
    WEEKDAYS,
    BY_TRAINING,
    DATES,
    NONE,
}

data class ScheduleOption(
    val kind: ScheduleOptionKind,
    val title: String,
    val enabled: Boolean,
    val selected: Boolean,
)

/** The kind of the schedule sheet choice for [days]. */
fun scheduleKindOf(days: NormDays): ScheduleOptionKind = when (days) {
    NormDays.EveryDay -> ScheduleOptionKind.EVERY_DAY
    NormDays.None -> ScheduleOptionKind.NONE
    is NormDays.Weekdays -> ScheduleOptionKind.WEEKDAYS
    is NormDays.ByTraining -> ScheduleOptionKind.BY_TRAINING
    is NormDays.Dates -> ScheduleOptionKind.DATES
}

/** The choices of the schedule sheet with [kind] selected. */
fun scheduleOptionsFor(kind: ScheduleOptionKind, language: String): List<ScheduleOption> {
    val ru = isRussian(language)
    return listOf(
        ScheduleOption(
            kind = ScheduleOptionKind.EVERY_DAY,
            title = if (ru) "Каждый день" else "Every day",
            enabled = true,
            selected = kind == ScheduleOptionKind.EVERY_DAY,
        ),
        ScheduleOption(
            kind = ScheduleOptionKind.BY_TRAINING,
            title = if (ru) "По тренировкам" else "By training days",
            enabled = true,
            selected = kind == ScheduleOptionKind.BY_TRAINING,
        ),
        ScheduleOption(
            kind = ScheduleOptionKind.WEEKDAYS,
            title = if (ru) "Дни недели" else "Weekdays",
            enabled = true,
            selected = kind == ScheduleOptionKind.WEEKDAYS,
        ),
        ScheduleOption(
            kind = ScheduleOptionKind.DATES,
            title = if (ru) "Свои даты" else "By dates",
            enabled = true,
            selected = kind == ScheduleOptionKind.DATES,
        ),
        ScheduleOption(
            kind = ScheduleOptionKind.NONE,
            title = if (ru) "Без расписания" else "No schedule",
            enabled = true,
            selected = kind == ScheduleOptionKind.NONE,
        ),
    )
}

/** The choices of the schedule sheet; every choice is open. */
fun scheduleOptions(days: NormDays, language: String): List<ScheduleOption> =
    scheduleOptionsFor(scheduleKindOf(days), language)

/** The working choice of the schedule sheet before "Готово" puts it into the norm draft. */
data class ScheduleDraft(
    val kind: ScheduleOptionKind,
    val weekdays: Set<DayOfWeek> = emptySet(),
    val training: Boolean = false,
    val rest: Boolean = false,
    val dates: Set<LocalDate> = emptySet(),
)

/** The draft of the schedule sheet that starts from [days]. */
fun scheduleDraftOf(days: NormDays): ScheduleDraft = when (days) {
    NormDays.EveryDay -> ScheduleDraft(ScheduleOptionKind.EVERY_DAY)
    NormDays.None -> ScheduleDraft(ScheduleOptionKind.NONE)
    is NormDays.Weekdays -> ScheduleDraft(ScheduleOptionKind.WEEKDAYS, weekdays = days.days)
    is NormDays.ByTraining -> ScheduleDraft(
        kind = ScheduleOptionKind.BY_TRAINING,
        training = days.training,
        rest = days.rest,
    )
    is NormDays.Dates -> ScheduleDraft(ScheduleOptionKind.DATES, dates = days.dates)
}

/** The days rule of [draft], or null when no day is chosen for its kind. */
fun scheduleDraftDays(draft: ScheduleDraft): NormDays? = when (draft.kind) {
    ScheduleOptionKind.EVERY_DAY -> NormDays.EveryDay
    ScheduleOptionKind.NONE -> NormDays.None
    ScheduleOptionKind.WEEKDAYS ->
        if (draft.weekdays.isEmpty()) null else NormDays.Weekdays(draft.weekdays)
    ScheduleOptionKind.BY_TRAINING ->
        if (!draft.training && !draft.rest) null else NormDays.ByTraining(draft.training, draft.rest)
    ScheduleOptionKind.DATES ->
        if (draft.dates.isEmpty()) null else NormDays.Dates(draft.dates)
}

/** One cell of the schedule sheet: a weekday, a training kind or a date. */
data class ScheduleDayCell(
    val id: String,
    val label: String,
    val selected: Boolean,
    val enabled: Boolean,
    val taken: Norm?,
    val description: String,
    val day: DayOfWeek? = null,
    val training: Boolean? = null,
    val date: LocalDate? = null,
)

private fun ownerOn(
    norms: List<Norm>,
    date: LocalDate,
    isTraining: (LocalDate) -> Boolean,
    candidateId: String?,
): Norm? {
    val owner = ownerOf(norms, date, isTraining) ?: return null
    return if (candidateId != null && owner.id == candidateId) null else owner
}

private fun takenDescription(base: String, taken: Norm?, language: String): String = when {
    taken == null -> base
    isRussian(language) -> "$base, занят: ${taken.name}"
    else -> "$base, taken: ${taken.name}"
}

private fun nextWeekdayDate(day: DayOfWeek, today: LocalDate): LocalDate {
    for (offset in 0..6) {
        val date = today.plus(offset, DateTimeUnit.DAY)
        if (date.dayOfWeek == day) return date
    }
    return today
}

private fun nextTrainingDate(
    training: Boolean,
    today: LocalDate,
    isTraining: (LocalDate) -> Boolean,
): LocalDate? {
    for (offset in 0..CLASH_DAYS_AHEAD) {
        val date = today.plus(offset, DateTimeUnit.DAY)
        if (isTraining(date) == training) return date
    }
    return null
}

/** The seven weekday cells of the schedule sheet. */
fun weekdayScheduleCells(
    draft: ScheduleDraft,
    norms: List<Norm>,
    today: LocalDate,
    isTraining: (LocalDate) -> Boolean,
    candidateId: String?,
    language: String,
): List<ScheduleDayCell> {
    val shorts = weekdayShortNames(language)
    val fulls = weekdayFullNames(language)
    val ordered = DayOfWeek.entries.sortedBy { it.isoDayNumber }
    return ordered.map { day ->
        val index = day.isoDayNumber - 1
        val date = nextWeekdayDate(day, today)
        val taken = ownerOn(norms, date, isTraining, candidateId)
        ScheduleDayCell(
            id = day.name,
            label = shorts[index],
            selected = draft.kind == ScheduleOptionKind.WEEKDAYS && day in draft.weekdays,
            enabled = true,
            taken = taken,
            description = takenDescription(fulls[index], taken, language),
            day = day,
        )
    }
}

/** The training-day and rest-day cells of the schedule sheet. */
fun trainingScheduleCells(
    draft: ScheduleDraft,
    norms: List<Norm>,
    today: LocalDate,
    isTraining: (LocalDate) -> Boolean,
    candidateId: String?,
    language: String,
): List<ScheduleDayCell> {
    val ru = isRussian(language)
    return listOf(true, false).map { training ->
        val date = nextTrainingDate(training, today, isTraining)
        val taken = date?.let { ownerOn(norms, it, isTraining, candidateId) }
        val label = if (training) {
            if (ru) "В дни тренировок" else "On training days"
        } else {
            if (ru) "В дни отдыха" else "On rest days"
        }
        ScheduleDayCell(
            id = if (training) "training" else "rest",
            label = label,
            selected = draft.kind == ScheduleOptionKind.BY_TRAINING &&
                (if (training) draft.training else draft.rest),
            enabled = true,
            taken = taken,
            description = takenDescription(label, taken, language),
            training = training,
        )
    }
}

/** The cells of the month calendar, Monday first, with nulls for empty leading and trailing cells. */
fun datesScheduleCells(
    draft: ScheduleDraft,
    month: YearMonth,
    norms: List<Norm>,
    today: LocalDate,
    isTraining: (LocalDate) -> Boolean,
    candidateId: String?,
    language: String,
): List<ScheduleDayCell?> {
    val grid = monthGrid(month)
    val cells = mutableListOf<ScheduleDayCell?>()
    repeat(grid.leadingEmpty) { cells.add(null) }
    for (dayNumber in 1..grid.days) {
        val date = LocalDate(month.year, month.month, dayNumber)
        val taken = ownerOn(norms, date, isTraining, candidateId)
        val selected = draft.kind == ScheduleOptionKind.DATES && date in draft.dates
        cells.add(
            ScheduleDayCell(
                id = date.toString(),
                label = dayNumber.toString(),
                selected = selected,
                enabled = date >= today,
                taken = taken,
                description = takenDescription(dayMonthText(date, language), taken, language),
                date = date,
            ),
        )
    }
    while (cells.size % 7 != 0) cells.add(null)
    return cells
}

/** The other norms that own a shown cell, in order of appearance. */
fun takenNorms(cells: List<ScheduleDayCell?>): List<Norm> {
    val seen = mutableSetOf<String>()
    val result = mutableListOf<Norm>()
    for (cell in cells) {
        val taken = cell?.taken ?: continue
        if (seen.add(taken.id)) result.add(taken)
    }
    return result
}

/** One row of the clash question: the norm whose days would be taken and those days. */
data class ClashRowView(
    val id: String,
    val title: String,
    val subtitle: String,
    val color: Int,
)

/**
 * The days of a clash as a short text: "Пн, Ср", "ближайший день: 7 января" or
 * "некоторые дни".
 */
fun clashDaysText(days: ClashDays, language: String): String = when (days) {
    is ClashDays.Weekdays -> weekdayListText(days.days, language)
    is ClashDays.SomeDays -> days.nearestDate?.let { date ->
        val shown = dayMonthText(date, language)
        if (isRussian(language)) "ближайший день: $shown" else "nearest day: $shown"
    } ?: if (isRussian(language)) "некоторые дни" else "some days"
}

/** The rows of the clash question. */
fun clashRows(clashes: List<Clash>, language: String): List<ClashRowView> = clashes.map { clash ->
    ClashRowView(
        id = clash.norm.id,
        title = clash.norm.name,
        subtitle = clashDaysText(clash.days, language),
        color = clash.norm.color,
    )
}

/** The title of the clash question. */
fun clashTitleText(language: String): String =
    if (isRussian(language)) "Дни пересекаются" else "Days overlap"

/** The subtitle of the clash question. */
fun clashSubtitleText(language: String): String =
    if (isRussian(language)) {
        "На один день нужна одна норма. Сейчас заняты:"
    } else {
        "One day needs one norm. Currently taken:"
    }

/** The primary action of the clash question. */
fun clashGiveText(name: String, language: String): String {
    val shown = name.trim()
    return if (isRussian(language)) {
        "Отдать норме «$shown»"
    } else {
        "Give days to \"$shown\""
    }
}

/** The secondary action of the clash question. */
fun clashOtherText(language: String): String =
    if (isRussian(language)) "Выбрать другие дни" else "Choose other days"

/** The owner of the days as words: "сейчас «Bulk»" or "свободно" when nobody owns them. */
fun scheduleOwnerText(taken: Norm?, language: String): String =
    if (taken == null) {
        if (isRussian(language)) "свободно" else "free"
    } else {
        scheduleNowText(taken.name, language)
    }

/** One legend item text of the schedule sheet: "сейчас «Bulk»" / "now “Bulk”". */
fun scheduleNowText(name: String, language: String): String =
    if (isRussian(language)) "сейчас «$name»" else "now “$name”"

/** The legend texts of the other norms that own shown days. */
fun scheduleLegendTexts(norms: List<Norm>, language: String): List<String> =
    norms.map { scheduleNowText(it.name, language) }

/** Everything the norm editor shows. */
data class NormEditorView(
    val parentTitle: String,
    val namePlaceholder: String,
    val name: String,
    val colorNames: List<String>,
    val selectedColor: Int,
    val kcalNumber: String,
    val kcalLabel: String,
    val calculateText: String,
    val macros: List<StepField>,
    val mealsTitle: String,
    val mealChips: List<NormChipView>,
    val newMealText: String,
    val mealsSubtitle: String,
    val scheduleTitle: String,
    val scheduleRowTitle: String,
    val scheduleRowSubtitle: String?,
    val deleteText: String?,
    val saveText: String,
    val canSave: Boolean,
)

data class NormChipView(
    val id: String,
    val label: String,
    val selected: Boolean,
)

/** The norm editor as its screen shows it. */
fun normEditorView(
    editor: NormEditorState,
    mealLists: List<MealList>,
    language: String,
): NormEditorView {
    val ru = isRussian(language)
    val macros = normMacros(editor)
    val kcal = macros?.kcal ?: 0
    val selectedList = mealLists.firstOrNull { it.id == editor.mealListId }
    val meals = when {
        selectedList != null -> selectedList.meals
        mealLists.isEmpty() -> defaultMeals(language)
        else -> emptyList()
    }
    return NormEditorView(
        parentTitle = normParentTitle(editor.origin, language),
        namePlaceholder = if (ru) "Название нормы" else "Norm name",
        name = editor.name,
        colorNames = normColorNames(language),
        selectedColor = editor.color,
        kcalNumber = numberText(kcal, language),
        kcalLabel = if (ru) "ккал в день, считаются из БЖУ" else "kcal per day, from P/F/C",
        calculateText = if (ru) "Рассчитать" else "Calculate",
        macros = normMacroFields(editor, language),
        mealsTitle = if (ru) "Приёмы пищи" else "Meals",
        mealChips = mealLists.map { list ->
            NormChipView(id = list.id, label = list.name, selected = list.id == editor.mealListId)
        },
        newMealText = if (ru) "Новый" else "New",
        mealsSubtitle = meals.joinToString(", "),
        scheduleTitle = if (ru) "Расписание" else "Schedule",
        scheduleRowTitle = normRuleTitle(editor.days, language),
        scheduleRowSubtitle = normRuleSubtitle(editor.days, language),
        deleteText = if (editor.editId != null) {
            if (ru) "Удалить норму" else "Delete norm"
        } else {
            null
        },
        saveText = if (ru) "Сохранить" else "Save",
        canSave = normProblem(editor, language) == null,
    )
}

/** One preset chip of the meal list editor. */
data class MealPresetView(
    val count: Int,
    val label: String,
)

/** Everything the meal list editor shows. */
data class MealListEditorView(
    val parentTitle: String,
    val namePlaceholder: String,
    val name: String,
    val presetsTitle: String,
    val presets: List<MealPresetView>,
    val mealPlaceholder: String,
    val mealEditDescription: String,
    val rowFallback: String,
    val addText: String,
    val hint: String,
    val deleteText: String?,
    val saveText: String,
    val problem: String?,
    val canSave: Boolean,
)

/** The meal list editor as its screen shows it. */
fun mealListView(
    editor: MealListEditorState,
    parentTitle: String,
    language: String,
): MealListEditorView {
    val ru = isRussian(language)
    val problem = mealListProblem(editor, language)
    val visibleProblem = if (mealListDirty(editor)) problem else null
    return MealListEditorView(
        parentTitle = parentTitle,
        namePlaceholder = if (ru) "Название списка" else "List name",
        name = editor.name,
        presetsTitle = if (ru) "Взять за основу" else "Start from",
        presets = listOf(
            MealPresetView(3, if (ru) "3 раза" else "3 meals"),
            MealPresetView(4, if (ru) "4 раза" else "4 meals"),
            MealPresetView(6, if (ru) "6 раз" else "6 meals"),
        ),
        mealPlaceholder = if (ru) "Например, второй завтрак" else "For example, second breakfast",
        mealEditDescription = if (ru) "Название приёма пищи" else "Meal name",
        rowFallback = if (ru) "Приём пищи" else "Meal",
        addText = if (ru) "Приём пищи" else "Meal",
        hint = if (ru) "Порядок меняется за значок справа." else "Drag the handle on the right to reorder.",
        deleteText = if (editor.editId != null) {
            if (ru) "Удалить список" else "Delete list"
        } else {
            null
        },
        saveText = if (ru) "Сохранить" else "Save",
        problem = visibleProblem,
        canSave = problem == null,
    )
}

/** The subtitle of the unsaved changes sheet of the norm editor. */
fun normUnsavedSubtitle(editor: NormEditorState, language: String): String {
    val ru = isRussian(language)
    val kind = if (ru) "Норма" else "Norm"
    val name = editor.name.trim().ifEmpty { if (ru) "Без названия" else "Unnamed" }
    return "$kind: $name"
}

/** The subtitle of the unsaved changes sheet of the meal list editor. */
fun mealListUnsavedSubtitle(editor: MealListEditorState, language: String): String {
    val ru = isRussian(language)
    val kind = if (ru) "Список приёмов" else "Meal list"
    val name = editor.name.trim().ifEmpty { if (ru) "Без названия" else "Unnamed" }
    return "$kind: $name"
}

/** The question of the delete confirmation of a norm. */
fun deleteNormQuestion(name: String, language: String): String {
    val ru = isRussian(language)
    val shown = name.trim().ifEmpty { if (ru) "Без названия" else "Unnamed" }
    return if (ru) "Удалить норму «$shown»?" else "Delete norm \"$shown\"?"
}

/** The note of the delete confirmation of a norm. */
fun deleteNormNote(language: String): String =
    if (isRussian(language)) "Её дни вернутся другим нормам." else "Its days go back to other norms."

/** The question of the delete confirmation of a meal list. */
fun deleteMealListQuestion(name: String, language: String): String {
    val ru = isRussian(language)
    val shown = name.trim().ifEmpty { if (ru) "Без названия" else "Unnamed" }
    return if (ru) "Удалить список «$shown»?" else "Delete list \"$shown\"?"
}

/** The note of the delete confirmation of a meal list. */
fun deleteMealListNote(language: String): String =
    if (isRussian(language)) "Список исчезнет из настроек." else "The list disappears from settings."

/** The message when a meal list cannot be deleted because norms use it. */
fun mealListUsedMessage(names: List<String>, language: String): String =
    if (isRussian(language)) {
        "Список используют нормы: ${names.joinToString(", ")}"
    } else {
        "The list is used by norms: ${names.joinToString(", ")}"
    }

/** The macros of a norm as the text inputs show them. */
fun normEditorWithMacros(editor: NormEditorState, macros: Macros): NormEditorState =
    editor.copy(
        proteinText = macros.protein.toString(),
        fatText = macros.fat.toString(),
        carbsText = macros.carbs.toString(),
    )
