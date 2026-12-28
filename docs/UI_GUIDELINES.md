# UI guidelines

One meaning has one look. Decided with the owner on 28 December 2026 after an audit of all main
screens. `docs/DESIGN.md` says what the app does; this file says how its elements look. When the
two disagree about a look, this file wins.

Before drawing an element, look for it in `ui/components/`. A new variant needs a decision here first.

## Bases
- Colors and fonts come only from `BybbTheme`. `buttonOnCard` is the tile color on a gray card,
  `field` the tile color on the page and in a sheet.
- The condensed heading font is for screen titles and large numbers. Everything else uses the body font.
- Section headings inside a screen have one size: body font, 700, 20 sp.
- A touch target is at least 48 dp. Every icon button has a description for screen readers.
- Every screen works at 320, 360, 390 and 430 dp, in landscape, in the dark theme and with a large font.

## Buttons
- The main button is blue (`primaryFill`), white text, one per screen or sheet. The only black main
  button is "Finish workout". A button that confirms a deletion is red (`destructiveFill`).
- Any other action beside it is a gray button of the same height.
- Edit is a pencil. The sliders icon only opens the settings of a section.
- Add is a black plus in a gray tile; on a gray card the tile is white.
- Minus and plus beside a number stand in the same tiles.

## Sheets
- The title is in the body font, 700, 20 sp, at the left.
- A sheet to choose or enter something has one main button: "Done" for a choice, "Save" for typed
  data. There is no "Cancel": tapping the dimmed area or Back closes it.
- A sheet that asks a question has two full-width buttons, one above the other: the action on top,
  the way back below.
- A second action, such as "Clear", is a gray button. A deletion is red centered text at the bottom.

## Choosing
- Switching what a screen shows, two or three parts: a shared gray track, the chosen part is black.
- One value of several short ones: oval chips.
- One of several lines: rows with a dark radio ring and a divider between rows.
- On or off: a row with a switch at the right; the whole row is the touch target. There are no checkboxes.

## Lists and rows
- Main sections are cards. Long lists and settings are rows with dividers.
- Rows that lead further end with the same chevron: same size, weight and color everywhere.
- Removing a row: a red trash icon.
- Dragging a row: a handle of three lines at the right.
- Deleting the subject of a page: a red row at the left with a trash icon, at the bottom of the page.
- Content never touches the divider above it: at least 12 dp.

## Fields
- A name is large text with a line below, in the place of the title.
- Other text is typed in a gray field.
- A number is typed in an outlined field.

## Calendars
- Month and year at the left, both arrows at the right, the count in its own line below.
- The chosen day has a black outline in every calendar (light outline in the dark theme).
- Today is the blue bold number in every calendar, without an outline of its own.
- "Open day" is a link at the right of the date.

## States
- Done is green everywhere: workout, food, supplements.
