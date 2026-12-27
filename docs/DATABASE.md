# Database

Room database `BybbDatabase`, version 1 (not released yet; no migrations).

Units used below: **epoch day** = days since 1970-01-01 (`LocalDate.toEpochDays()`),
**epoch ms** = milliseconds since 1970-01-01T00:00:00Z,
**minutes of a day** = 0..1439, **tenths** = integer value / 10,
**thousandths** = integer value / 1000, **RGB** = `0xRRGGBB` int,
**bool** = SQLite integer 0 or 1, **mask** = bit set per weekday, bit 0 = Monday .. bit 6 = Sunday.

## Exercise and programs

- **exercise** — own exercises (the catalogue is in code). `id` (TEXT PK, `own:` prefix for own), `name` (TEXT), `section` (TEXT `CatalogSection`: `EXERCISE`, `ACTIVITY`), `muscle_group` (TEXT `MuscleGroup` or null), `kind` (TEXT `SetKind`: `WEIGHT_REPS`, `REPS`, `TIME`, `DISTANCE_TIME`, or null), `figure` (TEXT figure id or null), `color` (INTEGER RGB or null), `archived` (bool).
- **exercise_note** — note shown on an exercise card. `exercise_id` (TEXT PK, exercise id), `note` (TEXT).
- **program** — workout program. `id` (TEXT PK), `name` (TEXT), `color` (INTEGER RGB), `position` (INTEGER order in the list), `repeat_kind` (TEXT `WEEKLY`, `EVERY_DAYS`, `MONTHLY`, or null for no schedule), `every_days` (INTEGER N for `EVERY_DAYS`), `start_minutes` (INTEGER minutes of a day for `EVERY_DAYS` and `MONTHLY`, null otherwise), `reminder_kind` (TEXT `BEFORE`, `AT`, or null), `reminder_before_minutes` (INTEGER minutes before the start for `BEFORE`, null otherwise), `reminder_at_minutes` (INTEGER minutes of a day for `AT`, null otherwise), `notify_during` (bool, null = the person did not choose, then the notification settings decide), `figure` (TEXT figure key or null = automatic, the figure of the first exercise that has one; an unknown key reads as automatic and is kept until another picture is chosen).
- **program_weekday** — weekday days of a `WEEKLY` program schedule, PK (`program_id`, `weekday`), FK `program_id` -> `program.id` CASCADE. `weekday` (INTEGER 1..7, Monday..Sunday), `start_minutes` (INTEGER minutes of a day or null for a day-only schedule).
- **program_month_day** — days of a month of a `MONTHLY` program schedule, PK (`program_id`, `month_day`), FK `program_id` -> `program.id` CASCADE. `month_day` (INTEGER 1..31).
- **program_skip** — skipped days of a program, PK (`program_id`, `day`), FK `program_id` -> `program.id` CASCADE. `day` (epoch day).
- **program_item** — exercise in a program. `id` (TEXT PK), `program_id` (TEXT FK -> `program.id` CASCADE), `exercise_id` (TEXT exercise id), `position` (INTEGER order), `rest_seconds` (INTEGER seconds or null), `weight_step_grams` (INTEGER grams or null), `prep_seconds` (INTEGER seconds or null), `planned_minutes` (INTEGER minutes or null).

## Workouts

- **workout** — a running or finished workout. `id` (TEXT PK), `program_id` (TEXT FK -> `program.id` SET NULL, or null), `name` (TEXT), `color` (INTEGER RGB), `started_at` (epoch ms), `offset_seconds` (INTEGER UTC offset at the start in seconds), `finished_at` (epoch ms, null while running), `rest_ends_at` (epoch ms end of the rest timer, or null), `note` (TEXT), `notify_during` (bool, copied from the program when the workout starts, null without a program or without a choice).
- **workout_item** — exercise of a workout with a snapshot of the program settings and its timers. `id` (TEXT PK), `workout_id` (TEXT FK -> `workout.id` CASCADE), `exercise_id` (TEXT exercise id), `position` (INTEGER order), `rest_seconds` (INTEGER seconds or null), `weight_step_grams` (INTEGER grams or null), `prep_seconds` (INTEGER seconds or null), `planned_minutes` (INTEGER minutes or null), `activity_seconds` (INTEGER elapsed seconds of the activity timer), `activity_running_since` (epoch ms or null, activity timer), `set_timer_started_at` (epoch ms or null when the set timer starts counting), `set_timer_goal_seconds` (INTEGER seconds or null), `set_timer_meters` (INTEGER metres or null), `set_timer_warm_up` (bool), `done` (bool).
- **workout_set** — one logged set. `id` (TEXT PK), `workout_item_id` (TEXT FK -> `workout_item.id` CASCADE), `position` (INTEGER order), `warm_up` (bool), `weight_grams` (INTEGER grams or null), `reps` (INTEGER repetitions or null), `seconds` (INTEGER seconds or null), `meters` (INTEGER metres or null), `logged_at` (epoch ms). Index (`workout_item_id`, `position`).

## Settings and body

- **setting** — key/value application settings, PK `key` (TEXT), `value` (TEXT: decimal numbers, ISO dates, enum names, newline-separated lists). Saved in backups and replaced on restore.
- **device_setting** — key/value settings of the phone, PK `key` (TEXT), `value` (TEXT). Keys: `notifications_asked`, `reminders_checked_at`, `intake_snoozes`, `intake_checked_at`, `calendar_kind`, `notification_permission_requested`. A backup does not contain these rows and restore never touches this table.
- **body_record** — body measurements, PK (`metric`, `day`). `metric` (TEXT `BodyMetric`), `day` (epoch day), `value` (INTEGER in the smallest unit of the metric: grams for weights, tenths of a percent for fat and water, millimetres for girths).

## Food

- **food_product** — own product, nutrients per 100 g: `kcal` (tenths of a kcal), `protein`, `fat`, `carbs` (tenths of a gram, nullable). `id` (TEXT PK, `own:` prefix), `name` (TEXT), `archived` (bool), `brand` (TEXT or null).
- **food_dish** — dish. `id` (TEXT PK, `dish:` prefix), `name` (TEXT), `total_weight` (tenths of a gram, null = sum of parts), `servings` (INTEGER parts 1..99 or null), `archived` (bool).
- **food_dish_part** — part of a dish, PK (`dish_id`, `position`), FK `dish_id` -> `food_dish.id` CASCADE. `position` (INTEGER order), `food_ref` (TEXT product id), `name` (TEXT product name snapshot), `amount` (tenths of a gram), `kcal` (tenths of a kcal per 100 g), `protein`, `fat`, `carbs` (tenths of a gram per 100 g, nullable), `unit` (TEXT unit name entered, null for grams).
- **food_entry** — a diary entry. `id` (TEXT PK), `day` (epoch day), `meal` (TEXT meal name), `position` (INTEGER order in the meal), `food_ref` (TEXT product or dish id, null for a numbers entry), `name` (TEXT), `state` (TEXT product variant or null), `amount` (tenths of a gram, null for a numbers entry), `kcal`, `protein`, `fat`, `carbs` (per 100 g: tenths of a kcal and tenths of a gram; when `total` = 1 the totals of the entry in the same tenths, and `amount` is null), `total` (bool numbers entry), `created_at` (epoch ms), `unit` (TEXT unit name entered, null for grams), `unit_amount` (tenths of a gram in one unit for a dish part or whole dish, or null), `unit_weighted` (bool, false when the unit grams are not real).
- **food_day** — special settings and a saved snapshot of one diary day. `day` (epoch day PK), `choice` (TEXT null = no choice, `NONE` = without a norm, else norm id), `meals` (TEXT own meal names one per line, null = norm or mode list), `skipped_meals` (TEXT skipped meal names one per line), `saved_name` (TEXT norm name), `saved_color` (INTEGER RGB), `saved_protein`, `saved_fat`, `saved_carbs` (whole grams), `saved` (bool; all saved columns null with `saved` = 1 means no norm).
- **food_norm** — daily norm. `id` (TEXT PK), `name` (TEXT), `color` (INTEGER RGB), `protein`, `fat`, `carbs` (whole grams), `meal_list_id` (TEXT FK -> `meal_list.id`, NO ACTION, deferred, indexed), `rule` (TEXT `EVERY_DAY`, `WEEKDAYS`, `BY_TRAINING`, `DATES`, `NONE`), `weekdays` (INTEGER weekday mask for `WEEKDAYS`), `training`, `rest` (bool flags for `BY_TRAINING`), `taken` (INTEGER version counter, the higher value wins a day), `position` (INTEGER order).
- **food_norm_date** — dates of a `DATES` norm, PK (`norm_id`, `day`), FK `norm_id` -> `food_norm.id` CASCADE. `day` (epoch day).
- **meal_list** — named list of meals. `id` (TEXT PK), `name` (TEXT), `meals` (TEXT meal names one per line), `position` (INTEGER order).

## Intake

- **intake_item** — supplement or vitamin. `id` (TEXT PK), `name` (TEXT), `unit` (TEXT `DoseUnit`: `CAPSULE`, `TABLET`, `MG`, `G`, `ML`, `DROP`, `IU`), `finished_on` (epoch day course end or null), `position` (INTEGER order), `remind` (bool), `remind_every` (INTEGER minutes between repeats or null), `remind_mode` (TEXT `ONCE`, `REPEAT`, or null = settings mode), `night_repeats` (bool), `show_name` (bool).
- **intake_plan** — plan of an item from a day, PK (`item_id`, `from_day`), FK `item_id` -> `intake_item.id` CASCADE. `from_day`, `start_day` (epoch day), `repeat_kind` (TEXT `EVERY_DAY`, `WEEKDAYS`, `EVERY_DAYS`, `BREAKS`), `weekdays` (INTEGER weekday mask for `WEEKDAYS`), `repeat_a`, `repeat_b` (INTEGER: N for `EVERY_DAYS`; on and off counts for `BREAKS`), `repeat_unit` (TEXT `PeriodUnit`: `DAY`, `WEEK`, `MONTH`, for `BREAKS`), `end_kind` (TEXT `NEVER`, `LENGTH`, `UNTIL`), `end_count` (INTEGER length count or null), `end_unit` (TEXT `PeriodUnit` or null), `end_day` (epoch day for `UNTIL` or null).
- **intake_time** — planned time of a plan, PK (`item_id`, `from_day`, `minutes`), FK (`item_id`, `from_day`) -> `intake_plan` CASCADE. `minutes` (minutes of a day), `amount` (thousandths of the item unit), `meal` (TEXT `MealRelation`: `ANY`, `BEFORE`, `WITH`, `AFTER`; an unknown value reads as `ANY`).
- **intake_pause** — pause of an item, PK (`item_id`, `from_day`), FK `item_id` -> `intake_item.id` CASCADE. `from_day` (epoch day first paused day), `to_day` (epoch day last paused day, null while paused).
- **intake_record** — marked intake, PK (`item_id`, `day`, `minutes`), FK `item_id` -> `intake_item.id` CASCADE. `day` (epoch day of the planned intake), `minutes` (minutes of a day planned time), `status` (TEXT `TAKEN`, `SKIPPED`), `amount` (thousandths of the item unit), `taken_day` (epoch day when it was taken, null), `taken_minutes` (minutes of a day when it was taken, null). `taken_day` and `taken_minutes` are both null or both set; a broken pair reads as no taken time and does not hide the record.

## Units easy to mix up

- Protein, fat and carbs: tenths of a gram per 100 g in `food_product`, `food_dish_part` and `food_entry` (`total` = 0); totals in tenths of a gram in `food_entry` (`total` = 1); whole grams in `food_norm` and `food_day.saved_*`. `kcal` is tenths of a kcal everywhere in food.
- `amount` is tenths of a gram in food tables, but thousandths of the unit in `intake_time` and `intake_record`.
- `program_weekday.weekday` is a weekday 1..7 and `program_month_day.month_day` is a day of a month 1..31; `program_skip.day`, `body_record.day`, `food_entry.day`, `food_day.day`, `food_norm_date.day` and `intake_record.day` are epoch days.
- `intake_record.minutes` and `taken_minutes`, `intake_time.minutes`, `program.start_minutes`, `program_weekday.start_minutes`, `program.reminder_at_minutes` are minutes of a day; `intake_item.remind_every` and `program.reminder_before_minutes` are durations in minutes.
