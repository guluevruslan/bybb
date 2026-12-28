# Database

Room database `BybbDatabase`, version 3 (versions 1 and 2 are frozen, phones with their data exist; the released schema and golden files are kept, see "Rules for changes").

Units used below: **epoch day** = days since 1970-01-01 (`LocalDate.toEpochDays()`),
**epoch ms** = milliseconds since 1970-01-01T00:00:00Z,
**minutes of a day** = 0..1439, **tenths** = integer value / 10,
**thousandths** = integer value / 1000, **RGB** = `0xRRGGBB` int,
**bool** = SQLite integer 0 or 1, **mask** = bit set per weekday, bit 0 = Monday .. bit 6 = Sunday.

## Exercise and programs

- **exercise** — own exercises (the catalogue is in code). `id` (TEXT PK, `own:` prefix for own), `name` (TEXT), `section` (TEXT `CatalogSection`: `EXERCISE`, `ACTIVITY`), `muscle_group` (TEXT `MuscleGroup` or null), `kind` (TEXT `SetKind`: `WEIGHT_REPS`, `REPS`, `TIME`, `DISTANCE_TIME`, or null), `figure` (TEXT figure id or null), `color` (INTEGER RGB or null), `archived` (bool). `updated_at` (INTEGER epoch ms of the last change, see below, or null).
- **exercise_note** — note shown on an exercise card. `exercise_id` (TEXT PK, exercise id), `note` (TEXT).
- **program** — workout program. `id` (TEXT PK), `name` (TEXT), `color` (INTEGER RGB), `position` (INTEGER order in the list), `repeat_kind` (TEXT `WEEKLY`, `EVERY_DAYS`, `MONTHLY`, or null for no schedule), `every_days` (INTEGER N for `EVERY_DAYS`), `start_minutes` (INTEGER minutes of a day for `EVERY_DAYS` and `MONTHLY`, null otherwise), `reminder_kind` (TEXT `BEFORE`, `AT`, or null), `reminder_before_minutes` (INTEGER minutes before the start for `BEFORE`, null otherwise), `reminder_at_minutes` (INTEGER minutes of a day for `AT`, null otherwise), `notify_during` (bool, null = the person did not choose, then the notification settings decide), `figure` (TEXT figure key or null = automatic, the figure of the first exercise that has one; an unknown key reads as automatic and is kept until another picture is chosen). `updated_at` (INTEGER epoch ms of the last change, see below, or null).
- **program_weekday** — weekday days of a `WEEKLY` program schedule, PK (`program_id`, `weekday`), FK `program_id` -> `program.id` CASCADE. `weekday` (INTEGER 1..7, Monday..Sunday), `start_minutes` (INTEGER minutes of a day or null for a day-only schedule).
- **program_month_day** — days of a month of a `MONTHLY` program schedule, PK (`program_id`, `month_day`), FK `program_id` -> `program.id` CASCADE. `month_day` (INTEGER 1..31).
- **program_skip** — skipped days of a program, PK (`program_id`, `day`), FK `program_id` -> `program.id` CASCADE. `day` (epoch day).
- **program_item** — exercise in a program. `id` (TEXT PK), `program_id` (TEXT FK -> `program.id` CASCADE), `exercise_id` (TEXT exercise id), `position` (INTEGER order), `rest_seconds` (INTEGER seconds or null), `weight_step_grams` (INTEGER grams or null), `prep_seconds` (INTEGER seconds or null), `planned_minutes` (INTEGER minutes or null).

## Workouts

- **workout** — a running or finished workout. `id` (TEXT PK), `program_id` (TEXT FK -> `program.id` SET NULL, or null), `name` (TEXT), `color` (INTEGER RGB), `started_at` (epoch ms), `offset_seconds` (INTEGER UTC offset at the start in seconds), `finished_at` (epoch ms, null while running), `rest_ends_at` (epoch ms end of the rest timer, or null), `note` (TEXT), `notify_during` (bool, copied from the program when the workout starts, null without a program or without a choice). `updated_at` (INTEGER epoch ms of the last change, see below, or null).
- **workout_item** — exercise of a workout with a snapshot of the program settings and its timers. `id` (TEXT PK), `workout_id` (TEXT FK -> `workout.id` CASCADE), `exercise_id` (TEXT exercise id), `position` (INTEGER order), `rest_seconds` (INTEGER seconds or null), `weight_step_grams` (INTEGER grams or null), `prep_seconds` (INTEGER seconds or null), `planned_minutes` (INTEGER minutes or null), `activity_seconds` (INTEGER elapsed seconds of the activity timer), `activity_running_since` (epoch ms or null, activity timer), `set_timer_started_at` (epoch ms or null when the set timer starts counting), `set_timer_goal_seconds` (INTEGER seconds or null), `set_timer_meters` (INTEGER metres or null), `set_timer_warm_up` (bool), `done` (bool).
- **workout_set** — one logged set. `id` (TEXT PK), `workout_item_id` (TEXT FK -> `workout_item.id` CASCADE), `position` (INTEGER order), `warm_up` (bool), `weight_grams` (INTEGER grams or null), `reps` (INTEGER repetitions or null), `seconds` (INTEGER seconds or null), `meters` (INTEGER metres or null), `logged_at` (epoch ms). Index (`workout_item_id`, `position`).

## Settings and body

- **setting** — key/value application settings, PK `key` (TEXT), `value` (TEXT: decimal numbers, ISO dates, enum names, newline-separated lists). Saved in backups and replaced on restore.
- **device_setting** — key/value settings of the phone, PK `key` (TEXT), `value` (TEXT). Keys: `notifications_asked`, `reminders_checked_at`, `intake_snoozes`, `intake_checked_at`, `workout_snoozes`, `calendar_kind`, `notification_permission_requested`, `migration_copy_days`. A backup does not contain these rows and restore never touches this table.
- **body_record** — body measurements, PK (`metric`, `day`). `metric` (TEXT `BodyMetric`), `day` (epoch day), `value` (INTEGER in the smallest unit of the metric: grams for weights, tenths of a percent for fat and water, millimetres for girths). `updated_at` (INTEGER epoch ms of the last change, see below, or null).

## Food

- **food_product** — own product, nutrients per 100 g: `kcal_tenths` (tenths of a kcal), `protein_dg`, `fat_dg`, `carbs_dg` (tenths of a gram, nullable). `id` (TEXT PK, `own:` prefix), `name` (TEXT), `archived` (bool), `brand` (TEXT or null). `updated_at` (INTEGER epoch ms of the last change, see below, or null).
- **food_dish** — dish. `id` (TEXT PK, `dish:` prefix), `name` (TEXT), `total_weight_dg` (tenths of a gram, null = sum of parts), `servings` (INTEGER parts 1..99 or null), `archived` (bool). `updated_at` (INTEGER epoch ms of the last change, see below, or null).
- **food_dish_part** — part of a dish, PK (`dish_id`, `position`), FK `dish_id` -> `food_dish.id` CASCADE. `position` (INTEGER order), `food_ref` (TEXT product id, indexed), `name` (TEXT product name snapshot), `amount_dg` (tenths of a gram), `kcal_tenths` (tenths of a kcal per 100 g), `protein_dg`, `fat_dg`, `carbs_dg` (tenths of a gram per 100 g, nullable), `unit` (TEXT unit name entered, null for grams).
- **food_entry** — a diary entry. `id` (TEXT PK), `day` (epoch day), `meal` (TEXT meal name), `position` (INTEGER order in the meal), `food_ref` (TEXT product or dish id, null for a numbers entry), `name` (TEXT), `state` (TEXT product variant or null), `amount_dg` (tenths of a gram, null for a numbers entry), `kcal_tenths`, `protein_dg`, `fat_dg`, `carbs_dg` (per 100 g: tenths of a kcal and tenths of a gram, nullable), `total_kcal_tenths`, `total_protein_dg`, `total_fat_dg`, `total_carbs_dg` (totals of an entry typed as numbers in the same tenths, nullable), `meal_kind` (TEXT `MealKind` copied from the meal of the list when the entry is written, or null), `created_at` (epoch ms), `unit` (TEXT unit name entered, null for grams), `unit_amount_dg` (tenths of a gram in one unit for a dish part or whole dish, or null), `unit_weighted` (bool, false when the unit grams are not real). Exactly one group of nutrient columns is set: `kcal_tenths` decides; a row with both kcal columns or with neither is not shown. Indices: (`day`), (`food_ref`, `day`). Recalculation of a product or dish touches only the per 100 g group.
- **food_day** — special settings and a saved snapshot of one diary day. `day` (epoch day PK), `choice` (TEXT null = no choice, `NONE` = without a norm, `NORM` = a norm), `norm_id` (TEXT norm id when `choice` = `NORM`, no foreign key), `own_meals` (bool, true when the day has its own meal list in `food_day_meal`), `saved_name` (TEXT norm name), `saved_color` (INTEGER RGB), `saved_protein_g`, `saved_fat_g`, `saved_carbs_g` (whole grams), `saved` (bool; all saved columns null with `saved` = 1 means no norm).
- **food_day_meal** — own meal of a day, PK (`day`, `position`), FK `day` -> `food_day.day` CASCADE. `name` (TEXT meal name), `kind` (TEXT `MealKind` for the default meals the app creates, null for names typed by the person).
- **food_day_skipped_meal** — skipped meal of a day, PK (`day`, `name`), FK `day` -> `food_day.day` CASCADE.
- **food_norm** — daily norm. `id` (TEXT PK), `name` (TEXT), `color` (INTEGER RGB), `protein_g`, `fat_g`, `carbs_g` (whole grams), `meal_list_id` (TEXT FK -> `meal_list.id`, NO ACTION, deferred, indexed), `rule` (TEXT `EVERY_DAY`, `WEEKDAYS`, `BY_TRAINING`, `DATES`, `NONE`), `weekdays` (INTEGER weekday mask for `WEEKDAYS`), `training`, `rest` (bool flags for `BY_TRAINING`), `priority` (INTEGER, the higher value wins a day), `position` (INTEGER order). `updated_at` (INTEGER epoch ms of the last change, see below, or null).
- **food_norm_date** — dates of a `DATES` norm, PK (`norm_id`, `day`), FK `norm_id` -> `food_norm.id` CASCADE. `day` (epoch day).
- **meal_list** — named list of meals. `id` (TEXT PK), `name` (TEXT), `position` (INTEGER order). The fixed row `id` = `plain` holds the meals of the plain mode; no list of the interface shows it and it cannot be deleted. `updated_at` (INTEGER epoch ms of the last change, see below, or null).
- **meal_list_item** — meal of a meal list, PK (`meal_list_id`, `position`), FK `meal_list_id` -> `meal_list.id` CASCADE. `name` (TEXT meal name), `kind` (TEXT `MealKind` for the default meals the app creates, null for names typed by the person).

## Intake

- **intake_item** — supplement or vitamin. `id` (TEXT PK), `name` (TEXT), `unit` (TEXT `DoseUnit`: `CAPSULE`, `TABLET`, `MG`, `G`, `ML`, `DROP`, `IU`), `finished_from_day` (epoch day of the first day without an intake or null), `position` (INTEGER order), `remind` (bool), `remind_every_minutes` (INTEGER minutes between repeats or null), `remind_mode` (TEXT `ONCE`, `REPEAT`, or null = settings mode), `night_repeats` (bool), `show_name` (bool), `remind_before_minutes` (INTEGER minutes before the intake for an advance reminder, null = at the time of the intake; allowed 1..1440, another stored value reads as null and is not deleted or rewritten by reading). Added in version 2 by `ALTER TABLE intake_item ADD COLUMN remind_before_minutes INTEGER` followed by `PRAGMA foreign_key_check`.
- **intake_plan** — plan of an item from a day, PK (`item_id`, `from_day`), FK `item_id` -> `intake_item.id` CASCADE. `from_day`, `start_day` (epoch day), `repeat_kind` (TEXT `EVERY_DAY`, `WEEKDAYS`, `EVERY_DAYS`, `BREAKS`), `weekdays` (INTEGER weekday mask for `WEEKDAYS`), `every_days` (INTEGER N for `EVERY_DAYS`, null otherwise), `breaks_on`, `breaks_off` (INTEGER on and off counts for `BREAKS`, null otherwise), `repeat_unit` (TEXT `PeriodUnit`: `DAY`, `WEEK`, `MONTH`, for `BREAKS`), `end_kind` (TEXT `NEVER`, `LENGTH`, `UNTIL`), `end_count` (INTEGER length count or null), `end_unit` (TEXT `PeriodUnit` or null), `end_day` (epoch day for `UNTIL` or null).
- **intake_time** — planned time of a plan, PK (`item_id`, `from_day`, `time_minutes`), FK (`item_id`, `from_day`) -> `intake_plan` CASCADE. `time_minutes` (minutes of a day), `amount_milli` (thousandths of the item unit), `meal` (TEXT `MealRelation`: `ANY`, `BEFORE`, `WITH`, `AFTER`; an unknown value reads as `ANY`).
- **intake_pause** — pause of an item, PK (`item_id`, `from_day`), FK `item_id` -> `intake_item.id` CASCADE. `from_day` (epoch day first paused day), `to_day` (epoch day last paused day, null while paused).
- **intake_record** — marked intake, PK (`item_id`, `day`, `time_minutes`), FK `item_id` -> `intake_item.id` CASCADE. `day` (epoch day of the planned intake), `time_minutes` (minutes of a day planned time), `status` (TEXT `TAKEN`, `SKIPPED`), `amount_milli` (thousandths of the item unit), `taken_at` (epoch ms when it was taken, null), `taken_offset_seconds` (INTEGER UTC offset of the phone at that moment in seconds, null). `taken_at` and `taken_offset_seconds` are both null or both set; a broken pair reads as no moment and does not hide the record. The moment is read with the stored offset, so the shown time does not change after a journey; a skipped record with a stored moment is read without the moment.

## Units easy to mix up

- Protein, fat and carbs: tenths of a gram per 100 g in `food_product`, `food_dish_part` and `food_entry` (`*_dg` with `kcal_tenths` set); totals in tenths of a gram in `food_entry` (`total_*_dg`); whole grams in `food_norm` (`protein_g`, `fat_g`, `carbs_g`) and `food_day` (`saved_*_g`). `*_tenths` (kcal) is tenths of a kcal everywhere in food.
- `*_dg` columns (`amount_dg`, `unit_amount_dg`, `total_weight_dg`, `protein_dg`, `fat_dg`, `carbs_dg`, `total_protein_dg`, `total_fat_dg`, `total_carbs_dg`) are tenths of a gram in food tables; `intake_time.amount_milli` and `intake_record.amount_milli` are thousandths of the unit.
- `program_weekday.weekday` is a weekday 1..7 and `program_month_day.month_day` is a day of a month 1..31; `program_skip.day`, `body_record.day`, `food_entry.day`, `food_day.day`, `food_norm_date.day` and `intake_record.day` are epoch days.
- `intake_record.time_minutes`, `intake_time.time_minutes`, `program.start_minutes`, `program_weekday.start_minutes`, `program.reminder_at_minutes` are minutes of a day; `intake_item.remind_every_minutes`, `intake_item.remind_before_minutes` and `program.reminder_before_minutes` are durations in minutes.

## Time of the last change

`updated_at` tells which of two versions of a shared record is newer. It is set by the code that writes the record, not by
a trigger: a trigger disappears silently when a later migration rebuilds the table.

- It is null in rows stored before version 3 and in a running workout.
- A change of a child row is a change of its record: items and schedule of a program, items and sets of a finished workout,
  parts of a dish, dates of a norm, meals of a meal list. A product with new nutrients also changes the dishes that contain it.
- Personal marks do not change it: position in a list, skipped days, notifications during a workout, days taken by another norm.
- Every new way to change one of these records sets it and gets a line in `UpdatedAtTest`.

## Rules for changes

- A released schema file and a released migration are never edited.
- Every change raises the database version, also a new stored enum value or a new meaning without a change of tables.
- Prefer new tables and nullable columns; a new NOT NULL column needs a default in SQL.
- Never reuse a column or change its unit.
- Stored names are never renamed or removed.
- Reading never throws on an unknown value and never deletes it.
- A migration is plain SQL without calls of app code; it is tested from every released version with values, not only the schema, and ends with `PRAGMA foreign_key_check`.
- The database file is copied before a migration: before Room opens an existing file whose `PRAGMA user_version` is lower than the current version, the file and its `-wal` (if present) are copied next to it as `bybb-before-v<new version>.db` (the main file and `-wal` under temporary names first, then renamed; an older copy is replaced only after the copy succeeded). The version is read from the SQLite file header first (4 bytes, big endian, offset 60) through the file interface of the backup code; when it is already the current version or higher, nothing is copied and SQLite is not opened. Only when the header shows a lower version and a `-wal` exists is the version checked through a probe copy, so opening SQLite never checkpoints the live `-wal`; when the probe version cannot be read and the header version is known and lower, the header version is used and the copy is still made, and when no version can be learned the open throws. A failed copy stops the open and the migration with a clear error. A new database, a database of the current version and backup snapshots get no copy. The journal mode is set to WAL explicitly, so the `-wal` copy is complete. Copies of older versions are deleted as soon as a newer copy exists; the newest copy is deleted after the app was opened successfully on at least 7 different days after the migration, the days are kept in `device_setting`.
- No destructive fallback.
- The version of the backup container changes only with the container; readers of all old versions stay; newer files are "too new", never "damaged".
- Each release that raises the version adds a golden folder `data/src/jvmTest/resources/golden/v<version>`.
- Each release that raises the version adds the hash of the current schema to `data/schemas/released-sha256.txt` on the day of the release: add the hash of the current schema on the day of the release, so that a schema that was never released can still be corrected before the release.
- A new table needs a decision how it is restored.
