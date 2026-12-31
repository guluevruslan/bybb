# Design

Status: workouts, body parameters and the calendar are built; nutrition is designed and being built.

## Goal

bybb (Build Your Beautiful Body) is a training and body diary for Android, published on Google Play, with an iOS
version later. It is the successor of the FitBot Telegram bot and covers more than workouts: body measurements, food,
supplements, the menstrual cycle, activity and sleep.

## Decisions

- **Data stays on the device.** No account, no server of our own. The app works fully offline.
- **Backup is required.** The first release saves everything to a file, with an optional password, and restores from it. Copies in
  the cloud (the user's own Google account, iCloud on iOS) come after the release (user, 26 December 2026).
- **Minimum Android version:** Android 10 (API 29).
- **Kotlin Multiplatform from the first day**, with shared logic and Compose Multiplatform UI.
- **Languages:** Russian and English in the first version, more later. No text is hard-coded.
- **App lock** by fingerprint or face.
- **Light and dark theme** from the first version. The theme follows the system and can be set by hand.
- **Application ID:** `io.github.guluevruslan.bybb`. It cannot change after publication.
- **Exercise illustrations are our own.** Each movement is a small set of joint positions drawn and animated by code,
  with the working muscles highlighted. No GIF files. The images of `free-exercise-db` must not be used: its README
  says their copyright is unclear. Its text data is released under the Unlicense.

## Order of work

Before the first release (set by the user on 25 December 2026):

1. Workouts, body parameters, calendar: built
2. Nutrition with macros
3. Supplements and vitamins: built
4. Backup to a file (built) and the rest that is missing from the base (units, app lock), bugs, a walk through the code, optimisation
5. Quality, when the features above are ready (user, 26 December 2026):
   - review of the design of all elements for consistency, and a guideline of UI elements in a Markdown file;
   - an independent review by fresh reviewers who do not know the app: code, architecture, performance, leaks, tests, builds;
   - a fixed database schema and rules of compatibility: from the first release every change is a migration that keeps the data
     of all earlier versions, and backup files of earlier versions stay readable;
   - linters for the code, a check of test coverage and `CONTRIBUTING.md`
6. Release on Google Play and, in parallel, the iOS version.
   Releases are made from git tags with semantic versions (user, 28 December 2026): `android-1.0.0`, later `ios-1.0.0`. The tag must be on `main`

After the first release: Health Connect and HealthKit (energy, steps, distance, heart rate, sleep), backup to the cloud, export of
workouts to a text file, menstrual cycle, lab results.

Statistics grow with every step. Goals and links between metrics in statistics are planned. The "Today"
screen is under discussion. Water, wellbeing, progress photos and reminders come later.

## Ideas for the later sections

Agreed as plans on 24 December 2026, not designed yet.

- **Phone health data.** Android: Health Connect. iOS: HealthKit, the storage behind the Health and Fitness apps. Read
  steps, distance, heart rate, sleep and weight; write our workouts there. Every kind of data has its own permission and
  the app works without any of them. Shared logic and screens, only the reading is written per platform. Steps come first.
- **Flexible notifications.** The user chooses exactly which notifications to get: each kind (rest timer, workout
  reminders, supplements, water and so on) is switched separately, with its own time and sound where that makes sense.
- **Menstrual cycle, optional.** Off by default, switched on in the settings; while it is off, nothing about it is shown
  anywhere. The app does not ask about sex to decide it: anyone can switch the section on or off at any time. Switching it
  off stops its reminders and hides the section; the records are kept unless the user deletes them.
  - Contraceptive courses were planned here and dropped on 27 December 2026, see "Supplements and vitamins". Before this section
    is designed, check again how the stores classify it.

- **Add a past workout from the calendar.** Agreed on 25 December 2026, to be done after the other sections. A tap on a day
  in the calendar of the history offers to add a workout for that day, for example when the phone was left at home. The user
  picks a program or an empty workout, sets the time and the duration and enters the sets. It counts in the history,
  records and charts by its date, like any other workout. Only past days and
  today, with a time that has already passed: a workout cannot be added in the future. To design: days that already have a
  workout.

## My body and calendars, draft

**My body** ("Моё состояние", named "My parameters" until 26 December 2026) opens from the settings. It has a button for each
of three parts, and every part is a page of its own:
- Basics: sex (optional), date of birth, height, weight. Sex and age are needed only by the calorie formula; when they are
  missing, the calculator asks for them.
- Body composition, optional: fat and water in percent, muscle in kilograms.
- Girths, optional, in centimetres: neck, shoulders, chest, waist, hips, and right and left biceps, thigh and calf.

Rules:
- Beside the buttons "Body composition" and "Girths" stands a small button with a pencil. It opens the entry of the whole part
  at once: its fields are empty, with the last value beside each; only the filled fields are saved. The pages of these two parts
  have the same entry under "Record" on the line of the title.
- The back label names the page below: a part for a measurement, "My body" for a part, and for the entry the page it was
  opened from.
- "Record a measurement" on the page of one measurement opens a sheet for it alone with the last value already filled in, for a
  pair with both sides. Typing replaces the value, plus and minus change it by 0.1 kg or percent and 0.5 cm.
- Both start with today. A tap on the date opens a month calendar where days with such a record have a dot; future days cannot
  be chosen. Values already recorded on the chosen day are
  shown for correction. Numbers outside a sensible range are marked.
- Every measurement has its own page: last value, change, chart for 3 months, a year or all time, a hint how to measure, and
  the list where a record is corrected or deleted. Right and left are two lines of one chart.
- New parameters never change a nutrition norm by themselves.

**Calendar** replaces the name History, also in the bottom bar. A switch on top chooses the calendar: Workouts or Nutrition;
the last choice is remembered. The cycle calendar joins the switch when that section is turned on.
- A tap on a day selects it and shows a card below the month; the card opens the workout or the diary of the day. With several
  workouts on a day every one has its row in the card. The days keep their rings of colors.
- Workouts: done days are filled, planned days are pale. A planned workout of today or a later day can be removed from the plan
  and returned. The schedule itself stays, there is no reminder for that day, and a norm that depends on workouts is chosen
  again at once. For a program repeated every N days a removed day counts as the start of the count.
- Nutrition: calories of each day, colored as within, above or below the norm (5%), with an arrow so that color is not the only
  sign. A dot in the color of the norm stands under every day that has one, also under future days, so that the order of the
  norms can be followed; the names of the norms are under the calendar. The totals of the month are one tap away.

## Menu, feedback, supplements and vitamins

Drawn on 26 December 2026; the user approved the mockups the same day. Medicines were removed on 27 December 2026.
The basic ideas are the user's; points marked (proposal) are ours.

**Menu.** The bottom bar has three places: Menu, Workouts, Nutrition. The menu lists Calendar, Body, Workouts, Nutrition,
Supplements and vitamins, and below them Settings and Feedback.
- The places after Menu are quick access and will be chosen in the settings later. The setting is not built now, but the bar is
  drawn from a stored list of sections, not from fixed tabs. Menu always stays first.
- Workouts, Nutrition and Supplements and vitamins have a calendar icon in the top right corner; it opens the calendar on that
  section. The gear leaves the root screens, because the settings are in the menu (proposal: a fourth icon does not fit on Nutrition).
- My body moves from the settings to the menu.

**Feedback** (proposal). The main way is a letter in the user's own mail app with the app version, phone model and Android version
already in the text. GitHub issues are second: they need an account and are public. Records are never attached. The address is a separate
mailbox made by the user, never a personal one.

**Supplements and vitamins.** A diary of the supplements the person takes besides food.
- **No medicines** (user, 27 December 2026). Medicines, contraceptive pills and the pack of pills were built and then removed, because the
  stores treat medication reminders as a medical feature, which may need an account of an organization. No text of the app, of its
  notifications or of the store page mentions medicines. The person can give an item any name; a cycle such as 21 days on and 7 days off
  is an ordinary repeat with breaks.
- Common supplements are offered by name only, any other name is typed by the person. The app never suggests a supplement or a dose.
- An item has a unit (capsules, tablets, mg, g, ml, drops, IU), one or more times a day with a dose for each, and optionally "before, with or
  after food".
- In the editor, when an item has more than one time, every time has a red trash at the right end of its first line; a tap removes that time
  in the draft at once and without a question, until Save. The last time cannot be removed. The time sheet has no removal.
- Repeat: every day, by weekdays, every N days, or with breaks (N days, weeks or months on, M off). Course: endless, a length in days,
  weeks or months, or until a date. The editor calls the course "How long to take" ("Как долго принимать"). Both sheets are a list with
  radio marks, and the details open inside the card of the selected kind, as in the schedule of a norm (user, 26 December 2026).
- The day lists the intakes by time, each time in its own card, so that it is clear what "Take all" marks; a round button marks one, "Take all" marks a whole time. A tap on the row opens dose, time and
  "Skip". Past days can be corrected.
- My list: now, on a break, finished. The page of an item shows the course and a month. The list, the item page and the editor show the newest plan, the one saved last.
- Changing the time of an intake that already has a mark today at another time starts the new plan tomorrow, so today keeps its old lines and no second line or reminder appears; otherwise the change starts today.
- Finish ends the item today while a line of today is still unmarked, and tomorrow only when every line of today is marked; the marks of today stay as extra lines, and the last day shown names the day of the last mark.
- The calendar has a third switch, Intakes. A day shows whether everything was taken, by colour and by a sign.

**Reminders** (user, 26 December 2026). At the time of an intake a notification comes with "Taken", "In 30 minutes" and "Skip".
- Mode: once (the default for everything) or repeated until marked, every 30 minutes, every hour or an own interval in steps of 15 minutes,
  at least 15. "Taken", "Skip" or the next intake stops the repeats. Every item can override the mode of the settings.
- **In advance** (user, 28 December 2026): every supplement has one choice for all its intakes, to remind at the time of the intake or
  in advance by X minutes (1..1440). An advance reminder comes X minutes before the planned time; the repeats count from that first moment
  and stop before the first moment of the next intake of the item and 24 hours after the first moment. The first moment always comes,
  even at night. A notification that fires before the intake time starts with that time, "В 09:00: " / "At 09:00: " (once at the
  beginning when the slot has several supplements); if the intake day is the next day, "Завтра в 09:00: " / "Tomorrow at 09:00: ";
  at or after the time the text stays as before. On the reminders page of an item, when the reminder is on, the card "Когда напомнить" /
  "When to remind" below the mode card chooses "В момент приёма" / "At the time of the intake" or "Заранее" / "In advance"; the second
  row shows the chosen lead time and opens the sheet "За сколько напомнить" / "How long before" with the chips 5, 10, 15, 30 minutes
  and 1 hour, "Своё время" / "Own time" with the duration wheels (1 minute to 23 h 59 min; stored values up to 1440 minutes are read
  and shown) and one button "Done". The first choice is 15 minutes; closing the sheet without "Done" changes nothing; Back closes the
  wheels and then the sheet. The subtitle under the
  switch names the real reminder times: an intake at 09:00 with 15 minutes gives 08:45, and a reminder that falls on the previous day
  says "Накануне в …" / "The day before at …". The editor shows the chosen lead time on its reminder row.
  A course notice (the last day, or the first day after a break) fires together with the first moment of the first intake of that day,
  keeps that intake day even when the reminder fires the day before, and says "Завтра последний приём" / "The last intake is tomorrow"
  or "Перерыв закончился, завтра снова приём" / "The break is over, intakes start again tomorrow" when it fires on the day before.
- At night, 23:00 to 08:00, repeats are silent unless the person chooses otherwise for the item. The reminder at the planned time itself comes.
- The lock screen shows "Time to take" without a name by default; an item can be set to show its name.
- The relation to food (any time, before, with, after food) belongs to each intake time, not to the whole item, and is chosen inside
  the row of that intake (user's remark, 27 December 2026).
- "On time" (user, 27 December 2026): an optional switch of "Time to take", off by default, because Android may delay an ordinary
  reminder. It uses exact alarms, which the person allows in the phone settings. Without the permission reminders keep coming as
  ordinary ones and the switch says what is missing. Workout reminders stay ordinary.
- A break is silent; a notification comes on the first day after it and on the last day of a course.
- When the phone was off for more than 3 hours, one "Not marked today" / "Сегодня не отмечено" notification lists the intakes of today that became due while it was off and are still unmarked, opens the day of intakes and disappears when they are marked or the item is finished or deleted.

**Notification settings** (user, 26 December 2026): the page Settings, App, Notifications groups all notifications, so that a person can switch off
workouts and keep supplements. The groups are collapsible (user): a heading with a main switch and a state ("1 of 2 on"), inside a switch for each kind.
A group that is off remembers its kinds.
- Workouts have only two kinds (user): workout reminders, and during a workout (rest, timer, activity plan). Supplements and vitamins: time to take, first and last day of intake (the word "course" is not used in the interface: it sounds medical, user 27 December 2026).
- Both groups are off on a new phone, and a new item or program has no reminder (user, 27 December 2026). When a person switches a reminder on
  and the group or the permission of the phone is missing, the app asks at that moment to switch notifications on. "Not now" keeps the choice
  and says next to it that notifications are off. Signals during a workout are offered once, when the first workout starts.
- Switching a group on switches on all its kinds. "Repeat until marked" is not a notification of its own but a mode of it (user): once, or repeated with an
  interval. The mode in the settings applies to all items; an item can have its own mode on its reminders page.
- "On time" (user, 27 December 2026) stands under "Time to take", off by default. It makes the alarms of intakes exact and needs the phone permission
  "Alarms & reminders"; without the permission the reminders come as usual, and the page says what is missing. Workout reminders stay ordinary.
- "During a workout" switched off removes both the countdown notification and the signals; the countdown on the screen stays.
- Each program has its own switch for notifications during its workouts (user, 27 December 2026). A program without a choice follows the
  setting of the group; a group that is off always wins.
- Sound and vibration stay in the phone settings. The channels are grouped there in the same way.

## Nutrition, draft

Discussed on 25 December 2026. The mockups are on the canvas, pages "Питание" and "Питание, тёмная". The main goal is that
logging food is as simple and quick as possible.

Decided by the user:

- Daily norm of protein, fat and carbohydrates: the same every day, a repeating week with different days, or different days
  placed freely over a month. The user enters own numbers or uses a calculator with a choice of formulas.
- The first screen asks how to keep the diary: "With a norm" or "Without a norm" (in Russian "С нормой" and "Без
  нормы"). Later it changes by creating or deleting norms. Without a norm the diary shows the food and its calories: the total of the day and
  the same three bars as with a norm, but without a goal: grams and the share of calories from protein, fat and
  carbohydrates. Products with calories only are counted under the bars, because the shares are then incomplete.
  Protein, fat and carbohydrates of a food, a dish and a meal are shown the same way with and without a norm, everywhere
  (user, 28 December 2026). Only when they are not known calories stand alone, never zeros.
- **Norms** (name, color, protein, fat, carbohydrates) can be created in any number. The main **meal list** and the days are
  chosen right on the screen of the norm. Meal lists are saved with a name and can be shared by several norms.
- The **days belong to the norm**, there is no common schedule screen. A norm works every day, on weekdays, by workouts (on
  training or rest days) or on dates picked in the calendar. Days already taken show the color of the other norm.
- **Schedule of a norm** (user, 26 December 2026): the sheet "When the norm applies" is one list with radio marks: every day, by
  workouts, weekdays, own dates, no schedule. The days are chosen inside the card of the selected kind. Days of another norm
  are named in words ("now 'Bulk'"), not only by a dot.
- **One day has one norm.** When the chosen days overlap with other norms, the app lists them and asks: give the days to this
  norm or choose other days. The other norm then shows "every day, except Mon, Wed". A deleted norm gives its days back.
- Days without a norm are listed under the norms; on these days the diary only counts what was eaten.
- A norm can have **no schedule**: it takes no days and is picked in the diary when needed. This is the default for every norm
  after the first one.
- The button next to "Today" shows the current norm or "Without a norm". It opens a list: without a norm, or any norm with the
  calories that would remain today. The choice changes only this day and can be made at any time, in both diary modes. The app
  never suggests changing the norm when the day goes over it: this is the person's decision, and the overrun stays visible
  so that mistakes can be followed later.
- A recorded meal counts as done: it gets a check mark and is collapsed to its name and total. A tap on it shows the food.
- An empty meal in the diary has a plus, a filled one has a pencil. The pencil opens the same screen with the recorded food
  on top ("Already recorded"): amounts can be changed, food removed or added.
- **Past days** can be opened with the arrows and filled in or corrected. Future days cannot be opened. "As yesterday" becomes
  "as the day before" there, and the summary names the meals that are not recorded.
- Every day keeps the norm that was valid on it. Changed numbers or days of a norm apply from today and never change the past.
- **Training day** means a workout in the plan of this day or a recorded workout. A planned workout can be removed for one day
  (in the diary on the norm of the day, and in the workout calendar) and returned; the norm follows at once.
- A day keeps the training state it had while it was today (user, 28 December 2026): the start day of the running workout
  counts as a training day by its stored offset, and the state of the current day is remembered in the device settings.
- **Totals** for a week or a month: average calories per day over finished days with records, a bar per day with its norm and
  the part over it, numbers of days within the norm (5% to either side), above and below it, average protein, fat and
  carbohydrates, and a list. A tap on a day shows its numbers and opens it. Without a norm the same screen has no norm lines.
- **Own products and dishes** have a list in the nutrition settings: create, correct, delete. Deleted food stays in old records.
  The list (user, 26 December 2026) has a search over own foods, by name and brand, and two blocks, "Products" and "Dishes". Both are
  collapsed when the list is opened; the heading shows the count and a plus that adds a food of this kind. After an edit the list is as
  it was left, and the block of a newly created food is open. A search shows the matches of both blocks at once; without matches it
  offers to add a product or a dish with the typed name.
- **No portions** (user, 26 December 2026): the amount of food is counted in grams, because a person has to know the weight of a
  portion anyway. A food that was never logged starts with 100 g, afterwards with the last amount, first of the same
  meal, then of any meal. Foods with a natural unit (piece, slice, spoon, glass, cup) start in grams too, with the weight
  of one unit (an egg 55 g, a teaspoon of oil 5 g; ten units when one is lighter than 2 g, almonds 12 g), and can be switched to the unit by someone who did not weigh them. The
  switch shows the weight of every unit: "г", "шт, 55 г", "ч. л., 5 г", "ст. л., 14 г". An entry
  keeps the unit it was entered in: it is shown that way, and the next time the food starts with it. Own products and dishes have no portion weight; the nutrients of a dish are shown per 100 g.
- **Switching the unit** (user, 26 December 2026): from one unit to another the number stays (1 teaspoon becomes 1 tablespoon), a unit
  switched to grams shows its weight, grams switched to a unit give 1, unless they are exactly a whole or half number of units.
- **Parts of a dish** (user, 26 December 2026): a product measured in grams is added with an empty amount and the field ready for
  typing, so nothing has to be deleted first. A product with a natural unit starts with one piece or spoon and can be
  switched to grams. A part keeps its unit. A dish with an empty amount cannot be saved, the missing product is named.
- **Cooked dish** (user, 26 December 2026): cooking changes the weight, mostly by water, but hardly the calories of the whole pot. A dish
  has two optional values under "How much came out": the cooked weight without the pot and the number of parts. The first
  entry starts with 1 part when the parts are given, with 100 g when only the weight is given. With neither it starts in
  grams, followed by all, a quarter and a half; in grams a visible line says that the raw weight is used. Afterwards the
  last choice is offered. Old entries keep their text and numbers when the pot turns out different next time.
- **Missing product** (user, 26 December 2026): a product search never ends with "Nothing found": it offers to create an own product with the
  typed name. From a dish the person returns to the dish and the new product is already in it.
- **Side of a new product** (user, 26 December 2026): a new own product opens on macros, with and without norms; calories only are one
  tap away. An existing product opens on the side it was saved with.
- **Brand** (user, 26 December 2026): an own product has an optional brand under its name. It is shown after the name ("Ketchup Heinz")
  and the search finds the product by it. Dishes and the built-in base have no brands.
  Next to the name the brand has the same font and size, but a regular weight and the secondary colour, so the two do not run together.
- **Mark of own foods** (user, 26 December 2026): own products and dishes have a small grey person icon after the name wherever they are
  mixed with the built-in base.
- **Number fields** (user, 26 December 2026, the whole app): a tap selects the whole number, so typing replaces it; a second tap
  places the cursor.
- Amounts can be typed everywhere: "2,5" pieces or 137 g.
- Leaving a norm, meal list, product or dish with changes asks "Save the changes?".
- Over the norm the summary stays calm: "One day changes little, the average of the week matters more."
- **No switch for norms** (user, 26 December 2026): the nutrition settings have no switch "Count by norm", they simply list the saved
  norms. The first norm works at once; without norms the diary shows only what was eaten. For one day the norm is chosen in
  the diary, a norm without a schedule takes no days.
- Without a norm everything stays simple: a checklist of the usual meals plus own ones, the same every day, no schedule.
  The meals can be reordered by dragging. An own product needs only its calories; protein, fat and carbohydrates are optional.
  Its editor has a switch "Calories" / "PFC" (in Russian "Калории" / "БЖУ") that works both ways at any time, in both diary modes;
  what was typed on either side stays until the product is saved.
  It has to cover most days; a special day is edited in the diary.
- In the diary a meal can be skipped or added for this day only; the main list does not change. With nutrients the norm and
  the meal list of today can be changed too.
- First setup with nutrients: the norm (calculated or typed, with its meals and days), then a summary to check, edit and
  confirm. Without a norm: only the checklist of meals. Then the diary opens.
- The name of a norm, meal list, product or dish is typed right in the heading of its screen.
- The calculator takes its data from the future page with body parameters or by hand.
- The calculator counts protein and fat from the goal weight when it is below the current weight, otherwise from the current
  weight, and gives carbohydrates at least 25% of the target calories, reducing protein and fat together when needed
  (user, 28 December 2026).
- Meals: breakfast, lunch, dinner and snack by default; the user can make an own list, for example several lunches. The list
  too can be the same every day, weekly or free over a month. It is a list of meals, not a ready menu.
- Names of the meals in an own list can be changed, and the order is changed by dragging.
- Grams of protein, fat and carbohydrates change by 1 with the buttons; every number can also be typed.
- Foods: a built-in base of simple products, own products, and dishes made of products. A dish is
  logged in grams as one entry and counts with its nutrients.
- When adding to a meal, the foods eaten most often in this same meal come first (oatmeal or omelette for breakfast).
- An entry keeps the nutrients it was logged with. When the nutrients of a product or dish are corrected, the app asks
  whether to recalculate past entries and for how long: not at all, 7 days, 30 days or all time, with the number of entries
  for each choice. Dishes with this product are recalculated for the same period.
- Supplements come later, but their nutrients count too, for example protein powder.
- Later: reading nutrients from a photo of the package, English labels first.

Proposed, to be confirmed on the mockups:

- Formulas: Mifflin-St Jeor by default, Harris-Benedict, Katch-McArdle when body fat is known. The result is never below the
  resting rate and is shown as a guide, not medical advice. Entering data by hand can also update the body parameters.
- The day shows what is left, three bars and what remains for the next meals. Going over the norm is not shown in red.
- Quick entry: one tap adds the last amount, "as yesterday", nutrients only. Raw and cooked are separate products; pieces
  and spoons besides grams; the weight of the cooked dish can be entered.
- Product data: USDA FoodData Central (CC0), 300 to 500 simple products with Russian names, offline.
  For cooking also a few common composed ones: mayonnaise, ketchup, breadcrumbs, beef broth (user, 26 December 2026). Everything else people add
  themselves.
- A third tab "Nutrition" at the bottom, between Workouts and History.

## Workouts, first version

- Programs with an ordered list of exercises. During a workout, exercises are done in any order.
- One open workout at a time. It survives closing the app.
- A set is weight and reps, prefilled from the last time. A weight or distance changed today stays for the next sets of the
  exercise, while reps and time come from the same set of the last time; the user can always correct them. Plus and minus change them by a step; tapping the number opens
  a keypad for an exact value (weight with up to two decimals). Other exercise types: body
  weight, time, distance with time.
- Creating an exercise: name, a similar movement for the picture, muscle group, what is logged in a set, and a color for
  the picture. Creating a program: name, color and exercises. The name
  is typed right in the coloured card, there is no separate field. Later (minor): choosing the picture of
  the program; the person can choose its picture, by default it is the figure of its first exercise. The program color marks its workouts in the calendar
  and fills the card of the workout in progress and the top of the screens for logging a set and an activity.
  Coming days of a schedule are shown in the same color, but pale; a missed day stays empty.
  Every marked day is a ring with the number in the middle, divided by the colors of its workouts; planned ones are pale
  arcs. A tap on a day with several finished workouts opens their list.
  Both forms open empty; the create button works once the required fields are filled (name, and muscle group for an
  exercise). A muscle group chosen in the picker is already marked in the form of an own exercise. The exercise picker opens
  with nothing chosen.
  An exercise added from the list or from its card is marked in the list right away, with its rest and step.
- At most 5 workouts a day. Starting a program that is already done today first offers to edit the finished workout; a
  second one can still be started on purpose.
- A program can have a schedule. It is optional and set in the new program form or on the program screen:
  - on chosen weekdays, every N days (1 to 30, counted from the last workout of the program, so a missed day shifts the
    plan), or on chosen dates of each month (a date missing in a short month means its last day);
  - a day only, or a day and a time; on weekdays the time can differ by day;
  - a reminder, off by default. With a start time the user chooses between a lead time (hours and minutes before the start)
    and a time of the same day before the start; with "any time" only the time of the reminder is chosen. No reminder if
    the program was already done that day.
  The screen stays light: the time is one row with its value, the reminder is a switch in the same card, and its settings
  appear under it only when it is on. With a separate time for each day there is one row per chosen day.
  Time is chosen by scrolling wheels of hours and minutes that open on tap, as is usual on Android, not by plus and minus.
  The home screen shows the next planned day on the program. A schedule never blocks starting a workout on another day.
- Besides exercises a program can hold **activities**: yoga, meditation, stretching, running, walking, cycling, swimming
  and the user's own. An activity has planned minutes instead of sets, rest and weight. During a workout it has a timer
  with start and pause; minutes can be added or removed by 5, so it also works without the timer. The timer keeps
  running when the user leaves the screen. What is logged is the real time. If the workout is finished while an activity
  has time but was not logged, it is logged automatically. Activities do not count as sets, weight or records.
  A signal sounds when the planned minutes are reached and the time goes on. A logged activity can be continued and
  logged again; it always has one result.
- The picker has two parts, Exercises and Activities. Search looks in both.
- Colors: six main ones and a simple palette of 24 more. The text and figure colors on it are chosen automatically so
  that they stay readable.
- Warm-up sets are marked and excluded from statistics and records.
- A set logged by mistake can be deleted during the workout: "Fix the last one" or a tap on any logged set opens it, and
  "Delete set" is there next to saving the correction. There is no extra question, because it already takes two taps.
- Rest timer with a notification. Only logging a new set starts it, and only the user's +10 s or continue changes it.
  The bar has two buttons. The yellow one shows "Rest 0:45" in one font and size with "+10" next to it, and a tap anywhere on it
  adds the time. The dark one (light in the dark theme), "Continue", ends the rest. On narrow phones and with a large font
  the text gets smaller, the two buttons stay in one row. The notification has the same two actions.
  The added time is 10 seconds, one value for all exercises; it can be changed in Settings, Exercises (5, 10, 15, 20, 30 or
  an own value) once the settings are built.
  Correcting a set, typing numbers, leaving the screen or closing the app does not affect it. Deleting the set logged last
  ends the rest it started; deleting an earlier set does not. While the keypad covers
  the timer bar, the remaining rest is shown in the header.
- Rest between sets and the weight step belong to an exercise in a program, so the same exercise can differ between
  programs. Both are asked when the exercise is added, from the picker or from the exercise card, prefilled with the defaults from the settings, and can be changed
  later from the program. Changing a default does not affect exercises already added. Exercises without weight have no step.
  Rest changes by 10 seconds with minus and plus; tapping the number opens wheels of minutes and seconds for an exact
  value from 10 seconds to 10 minutes. A switch "Rest timer" turns the timer off for one exercise: the time row is hidden,
  lists say that there is no rest timer, and logging a set starts no rest. This is stored as a rest of 0 seconds.
  The step is one of 0.5, 1, 1.25, 2.5 and 5 kg or the user's own value from 0.1 to 50 kg with up to two decimals.
- Sets without weight use the same screen. Body weight shows only reps. Time is shown as minutes and seconds; typed digits
  fill it from the right (130 is 1:30) and plus and minus change it by 5 seconds. An exercise on time is done with a
  timer: the value is the goal, prefilled from the last time; start gives some seconds to get ready, then the time counts
  up, a signal sounds at the goal and the count goes on, and stop logs the real time and starts the rest. The timer
  keeps running on other screens. After stop the set is already saved and the
  rest runs, and the time stays open for correction by 1 second or from the keypad, in case the user reached for the phone
  late; leaving the screen keeps the correction. The time can also be logged without the timer. Distance with time shows metres, by 50,
  and time, with an optional timer button under the log button; stop logs the entered distance with the measured time; such sets do not count as weight or records.
- The preparation before the timer is 0 to 60 seconds, 5 by default. The default is in the settings; each exercise on time
  or distance keeps its own value, like rest, changed in its sheet or right on the set screen.
  A change on the set screen during a workout is also saved in the program, so the next workout starts with it.
- While a timer runs, the screen stays on, and Stop and Cancel are always visible at the bottom. Until notifications are
  built, the signal at the goal sounds only while the app is open.
- A tap on any logged set, or the button for the previous one, opens it for correction. The set is replaced in place and
  then the values prepared for the next set return.
- Last result and a note for each exercise.
- An own exercise or activity without a chosen picture shows a neutral barbell icon everywhere, never a figure picked by
  the app. The picture of a program can be chosen (user, 27 December 2026); by default it comes from its first exercise that has one.
- Exercise catalogue with muscle groups and the user's own exercises. It opens on all groups. Search works in every
  app language at once (a Russian interface also finds English names), tolerates typos and the wrong keyboard layout,
  and knows synonyms. The first release has the 120 exercises of `docs/CATALOG.md`.
  Their animations are drawn by code. A figure seen from the side has a grey far arm and leg; a figure seen from the front is
  symmetric, with both arms and legs in the body color. Exercises highlight the working muscles, activities do not.
  Muscle groups: back, chest, legs, glutes, shoulders, arms, abs, cardio. Glutes need their own set of exercises when
  the catalogue is filled (hip thrust, glute bridge, Romanian deadlift, lunges, kickbacks, hip abduction).
- History with a calendar. Past workouts can be deleted and corrected: duration, any set, warm-up mark, new and removed
  sets, a forgotten exercise. Every change is saved at once, and totals and records are recalculated. An exercise with no
  sets is not shown in the summary. The last set cannot be removed; the whole workout is deleted instead.
- A round play button on a program card starts its workout at once; the rest of the card opens the program. The button is
  hidden while a workout runs and for a program without exercises.
- While a workout has no sets, its bottom button is "Cancel workout" and works at once. From the first set it is "Finish
  workout", and cancelling moves to the menu and asks, because it deletes the sets.
- Program cards on Workouts are always square, with any name length and font size. The name takes up to two lines and the
  status one line; their text gets smaller to fit, and the figure takes the space that is left.
- With no programs, Workouts shows one card with "Create program". With no workouts, History shows the calendar and one
  line of explanation, without the export button.
- Summary with records after a workout.
  A record is a working set better than all earlier workouts: the greatest weight, or for body weight the most repetitions,
  or for time the longest one. The first time an exercise is done is not a record; distance and activities have none.
  Records are always calculated from the sets, never stored, so correcting a past workout corrects them too.
- Export (after the first release; until then the app has no buttons for it): one Markdown file for a month, three months or all time, in the same format as FitBot (current programs, then
  workouts from oldest to newest, without the open one). The screen shows the number of workouts, a preview and
  one standard "Share" button, which opens the system share sheet. Not every phone offers saving to a file there, so the
  app adds its own "Save to phone" item to the sheet. With no workouts in the period there is no button. The FitBot
  history is not imported (user's decision).
- App lock is off by default: at every entry, or 5 minutes after leaving. It uses the fingerprint, face or phone code.
  With the lock on, notifications on the phone's lock screen do not show names of exercises and programs, and the picture in the list of
  recent apps is hidden. The setting stays on the phone and is not part of a backup file. The lock hides the diary, it does not encrypt it.
- Notifications are asked for with our own explanation when the first workout starts or the first reminder is switched on,
  then with the system request. A refusal is not repeated; they can be switched on in the settings. During rest a
  notification shows the time left with +10 s and continue; at the end it signals the next set; a reminder offers to start or
  to be reminded in 30 minutes.
  Signals of a workout (end of a rest, goal of a timer, plan of an activity) come from a foreground service of the type
  `health`, which runs only while one of them is ahead; exact alarms are not used, because Android 14 denies them by
  default. With the app open the signal is a sound and a vibration, otherwise a notification of its own channel.
  The processor is kept awake for a signal no longer than one hour: a nearer signal holds a partial wake lock until
  its instant as before, a later one holds none and waits for an ordinary alarm for its instant. Every signal of a
  running workout also has an ordinary alarm (`setAndAllowWhileIdle`, `RTC_WAKEUP`, no exact alarm and no permission)
  as a safety net for a killed process: for a signal within the hour it goes off a minute after the signal, for a
  later one at the signal. A receiver delivers that one signal once, the same way as the service, if it is at most
  15 minutes late and was not delivered yet; the delivered signals are kept in a private file of the app, so the
  signal survives the death of the process. Alarms are replaced or cancelled when a signal changes, is skipped,
  extended or paused, when the workout ends, and when notifications during the workout are off; quiet mode keeps its
  behaviour and no notification comes from an alarm.
  Workout reminders use an ordinary alarm that also works in Doze and may come a few minutes late; it needs no permission.
  One alarm is set for the nearest reminder and set again after a reboot, an app update and a change of time or time zone.
  There is no reminder while a workout is running.
- There are two kinds of notes. A workout note is written during the workout or in its summary. An exercise note belongs
  to the exercise: the same text is shown on the set screen of every workout and on the exercise card.
- A past workout also has an "Edit" button, above the list of what was done; its menu keeps only deleting.
- An "Edit" button under the name opens one edit screen. For a program: name, color and its exercises; nothing changes
  until "Save". For the running workout: start time, note and its exercises; changes apply at once. The schedule keeps
  its own row on the program screen. The menu keeps only rare actions: copy and delete a program, cancel a workout.
- On the edit screen exercises are added, removed, and reordered by dragging a row by the handle on its right. The list
  scrolls when a row is dragged to its edge. For screen readers the handle has "move up" and "move down" actions. During
  a workout an exercise that already has sets cannot be removed. The remove icon is red.
- The start time of the current workout can be corrected on the time wheels, but not into the future.
- Units of weight: kilograms or pounds, one setting in the section App for workouts, my body and the calculator. The database always
  stores grams, only input and display change; a typed number of pounds is always shown again exactly. Weight steps have their own round
  presets in pounds. Food stays in grams, heights and girths in centimetres.
- Backup screen. The first release has only the file. Later the system backup is only described: Android runs it by itself about once a day on Wi-Fi while the phone
  is idle, and an app cannot start it. The time shown is when our backup agent last ran. A file holds the whole diary. By
  default it is saved at once without a password, and the screen says that anyone who gets it can open it. A switch
  "Protect with a password" asks for a password of at least 6 characters, encrypts the file and warns that a forgotten
  password cannot be recovered. Restoring such a file asks for the password first. Restoring compares the file with the phone and replaces everything after a
  confirmation that also offers to save the current data first. It is not possible during a workout. It is offered on the
  first launch too. A wrong or damaged file changes nothing and is reported. A failure that is not the file's fault (a full disk or an input/output error) is reported separately: the file is not damaged, free some space and try again. A restore found during a running workout is reported with the same message as the disabled button. The database opens off the main thread behind a start state: a fast start keeps the empty background, a slow update shows a calm waiting line, and a failure shows a screen with a retry button, mentioning the lack of space only when the disk is full. Receivers and the signal service wait for the same opening and give up quietly when it fails.
  The file is a snapshot of the whole database, so new sections get into it by themselves and an old file is migrated like the
  app itself. A running workout is not included. The language and the marks of asked notifications stay as they are on the phone.

Later: supersets, planned sets and reps, RPE, estimated one-rep maximum, weight suggestions, plate calculator.

## Screens

Workouts, Program, Workout in progress, Set logging, Workout summary, Exercise picker, Exercise card, New
exercise, New program, Schedule, History, Settings.

Settings open three sections, each on its own screen: Exercises (default rest, time added to a rest, default weight step, default preparation before the timer), Data (backup,
export) and App (lock, notifications, language, units of weight, theme).

### Navigation

- The three root screens (Workouts, Nutrition, Calendar) have a large title and no back label: the bottom bar moves
  between them. Each of them has a gear in the top right corner that opens the same Settings. The back label in Settings is
  the screen they were opened from, and back returns there with its state kept.
- Nutrition also keeps the sliders ("Norm and plan") for its own setup. The export of workouts is a text action at the end of
  the workout calendar.
- Two different things with two different names. A **program** is a reusable plan: "New program" creates it, and
  "Add exercises" on its screen changes it. A **workout** is one session: "Start workout" on a program begins it. An
  exercise added during a workout goes only into that workout; the program does not change.
- Back always returns to the screen the user came from, with its state kept. The label next to the arrow is the name of
  that screen. The current screen has its own large title.
- The picker says what it chooses for (a new program, a named program or the current workout) and returns there.
- A new exercise returns to the picker and asks at once for rest and step. A new program opens its own screen, and back
  from there leads to Workouts.
- Starting a workout replaces the program screen: back leads to Workouts, where the workout can be continued.
  While one workout is open, every program offers to continue it instead of starting another.
- The exercise card opened from the picker can add the exercise; opened from a set it only explains the movement.
- Finishing shows the summary, then Workouts. A summary opened from History returns to History.
- An exercise can be removed from a program or a workout, but not from a workout where it already has sets.

The bottom bar has two tabs, Workouts and History. History also has the back row with
"Workouts", like every screen except the home screen; back from History leads home. The exercise catalogue is not a tab: it opens as a picker from a
program or a workout in progress.
The style, the exercise animations, the workout screens and the navigation are approved by the user (24 December 2026).
Only small corrections are expected from here.

## Look

Headings and large numbers: Sofia Sans Extra Condensed 800. Text: Onest. Both are under the SIL Open Font License and are
bundled with the app. Touch targets are at least 44 dp. The accents come from the colors of weight plates.

The original Sofia Sans shows Bulgarian letter forms by default and the Russian ones only for text marked as Russian, which
does not work on every system. The bundled file is changed so that the Russian forms are the default. After an update of the
font run `docs/fonts/russian-letters.py` on the new file.

| Role | Light | Dark |
|---|---|---|
| Background | `#FFFFFF` | `#121315` |
| Sheet | `#FFFFFF` | `#1C1D20` |
| Field, card | `#F1F1EF` | `#222327` |
| Button on a card | `#FFFFFF` | `#33353A` |
| Line | `#DCDCD8` | `#3A3C41` |
| Text; solid neutral button | `#17181A` | `#F4F4F2` |
| Secondary text | `#5C5E63` | `#A7A9AF` |
| Primary fill, white text on it | `#1F3FD6` | `#3352EA` |
| Primary text and outline | `#1F3FD6` | `#93A6FF` |
| Rest timer, summary, dark text on it | `#FFC61A` | `#FFC61A` |
| Destructive fill, white text on it | `#C4232A` | `#C4232A` |
| Destructive text | `#C4232A` | `#FF8A80` |
| Working muscle | `#D8292F` | `#FF5A4F` |

Program and exercise colors: blue `#1F3FD6`, red `#C4232A`, yellow `#FFC61A`, green `#0B7A53`, black `#17181A` (`#54575F`
in the dark theme), light `#E4E4E0`. The database stores the light
theme value; only black is shown differently in the dark theme.

## App icon

`docs/icon.svg`, one color version for themed icons and notifications `docs/icon-mono.svg` (approved 24 December 2026).
A person built from the letters of the name, all turned by the same angle: the head and the body are a turned `b`, the
legs a turned `y`, the arms two more `b`, one raised and one lowered. The shared stroke of `b` and `y` is split along its
length, yellow on the left and white on the right. Background `#1F3FD6`, arms `#8FD0FF` and `#FF8A7A`.
The drawing shows the visible 72 dp of an adaptive icon; the figure stays inside the 66 dp safe circle.
Later: an animation, for example at launch, in which the letters turn back and line up into the name `bybb`, with
`Build Your Beautiful Body` under it. The caption is not a part of the icon: it cannot be read at that size.

## Architecture

| Module | Kind | Contents |
|---|---|---|
| `core` | Kotlin Multiplatform, no UI and no database | model, number input and formatting, workout rules, rest timer, exercise search, export |
| `data` | Kotlin Multiplatform, Room | schema, migrations, repositories, backup file |
| `ui` | Compose Multiplatform | theme, components, exercise figure, screens, view models |
| `app` | Android application | `MainActivity`, notifications, app lock, system backup |

- Package root `io.github.guluevruslan.bybb`, then `.core`, `.data`, `.ui`, `.app`.
- `core`, `data` and `ui` always have the `jvm` target. It is used for development: Compose Desktop and bundled SQLite
  have Linux ARM64 builds, so these modules, UI tests and screenshots are meant to run on the Raspberry Pi. T1 proves this.
- The `android` target and the `app` module are enabled only when `ANDROID_HOME` is set, that is in CI. iOS targets
  exist only with `-Pios=true`. Common code does not use JVM or Android APIs. The plan for iOS is in [IOS.md](IOS.md).
- Versions: Kotlin 2.5.0, Gradle 9.9.4, AGP 9.5.3, KSP 2.3.16, Compose Multiplatform 1.13.0, coroutines 1.11.0,
  kotlinx-datetime 0.9.1, Room 3.0.3 (`androidx.room3`), bundled SQLite 2.7.1.

### Screen sizes

- Every screen is checked on the same set of screenshots: narrow 320x640, normal 390x844 in both themes, large 430x932,
  landscape 844x390, and 390x844 with font scale 1.5. Nothing may be cut or overlap, and every button must be reachable,
  by scrolling if needed. Tablets are added before the Google Play release.
- In landscape the program cards stay square and there are more of them in a row: one column for each 180 dp of width, at
  least two. Forms and single cards are at most 600 dp wide and centered.

### Data rules

- Weight is stored in whole grams, distance in meters, duration in seconds. Input accepts comma and dot.
- Times are stored as UTC instants together with the time zone offset at that moment, so a workout keeps its local date.
- Starting a workout copies the exercises of the program. Later changes to the program do not affect that workout.
- Built-in exercises have stable text ids. The database keeps only the ids. Their names in all app languages are in the
  `core` catalogue, not in the app resources, because search looks in every language at once. The user's own exercises
  live in the database.
- Migrations only add. A published migration is never edited.
- The rest timer is stored as the instant when it ends, so it survives closing the app.

## Explanations

Agreed on 26 December 2026: one common element for explanations in the whole app.

- A small round "i" stands right after the heading or name it explains. A tap opens a bottom sheet: title, one or two sentences,
  and, when the choice has options, a short paragraph for each of them. It closes with a tap outside or with back; there is no
  button, because nothing is chosen in it.
- Behind the "i" goes what explains a term or helps to choose. What is needed to act right now (an error, a warning, what a
  button will do) stays visible on the page.
- First places: activity, pace and formula in the calculator of the norm. New sections use the same element.

## Open questions

- System backup facts (developer.android.com, December 2026): at most 25 MB per app, above that nothing is uploaded, so
  progress photos will need another way; end-to-end encrypted from Android 9 when the phone has a screen lock.
- Behaviour of reminders and workout signals on ColorOS, which limits background work: to check on the phone.
- Before the health sections: a privacy policy and the health data forms of Google Play and the App Store. Apple does not
  allow personal health information in iCloud, so the iOS backup of such data needs another way (check the current rules).
- Main navigation once the other sections exist.

## Sharing and trainers (after the first release)

Decided by the user on 28 December 2026. Nothing of it is built yet; the database is ready for it.

**Sharing** programs, own exercises, products, dishes and norms through a file:
- The file holds the shared record and everything own it refers to. An import keeps the ids, so a record that is already
  there is never added twice, also when the file went through a third person. Exercises and products of the app have the
  same ids on every phone and are not copied.
- The same record in a newer version (`updated_at`): when the receiver did not change it, it is updated, otherwise the
  person is asked. Schedule and reminders of the receiver stay.
- Two people made the same thing themselves: the ids differ, so the import offers to use the own one and remembers it.
- The file also carries name and type of the exercises and products of the app, for a receiver with an older version.
- The meal list with the id `plain` exists on every phone with different meals: it is never shared under this id.

**Trainers** keep a diary for every client:
- Every client gets a separate database file with the same schema, not a column with the person in the shared tables: no
  query can mix clients by mistake, all screens work for a client too, and deleting a client deletes a file.
- Programs, finished workouts and body records go both ways with the same exchange. A workout keeps its id, so sending it
  again updates it. Two recordings of one workout are found by their time, and the person is asked.
- To solve then: a backup of all diaries, a list of clients, timers of several clients at once.
