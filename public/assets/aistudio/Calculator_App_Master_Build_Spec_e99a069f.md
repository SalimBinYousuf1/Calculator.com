# Calculator App: Master Build Specification

A complete offline calculator for Android (Kotlin, Jetpack Compose) covering Basic and Scientific calculation, Unit and Currency converters, calculation history, and settings. Every key does what its label says, every operation is defined for every input, and the UI matches the three reference images.

This document is the single source of truth. Where a reference image and this document differ, this document wins, and the difference is recorded in Section 2.

---

## 0. Principles

1. **Correct before fast.** Every result is computed with defined precision. A calculator that gives a wrong answer is the worst possible failure.
2. **Every input has a defined result.** Division by zero, invalid roots, overflow, and malformed expressions each show a specific, readable message. Nothing crashes and nothing shows a blank screen.
3. **Offline by default.** Calculation, unit conversion, history, and settings need no network. Currency rates use the last saved rates when offline and say so.
4. **One key, one job.** No hidden gestures are required. Every gesture (such as swipe to delete a digit) has a visible button equivalent.
5. **Calm and exact.** Light and dark themes, one accent colour, no decorative effects, no ads, no tracking.

---

## 1. Non-Negotiable Rules

- Arithmetic (+, −, ×, ÷, %, ±, parentheses, powers, roots) is computed in decimal (BigDecimal), never in binary floating point, so 0.1 + 0.2 shows 0.3.
- The displayed value and the value used in the next operation are identical. What the user sees is what is calculated.
- No result is shown that was not computed from the displayed expression.
- Errors are shown as the word "Error" in the display with a short reason in the expression line (for example "Division by zero"). Pressing any digit or C clears the error.
- The history stores the exact expression and the exact result text, so a saved entry can be reopened and recalculated to the same result.
- Currency rates are never invented. A currency with no rate in the data source is hidden from the picker, not shown with a guessed rate.
- No network request is made by calculation, unit conversion, history, or settings. Only the currency rate refresh makes a request, and only when the user taps Refresh.

---

## 2. Resolved Decisions

| # | Topic | Decision |
|---|---|---|
| D1 | Platform | Specified for Android (Kotlin, Compose). The references use iOS-style visual conventions (status bar, large rounded keys, bottom tab bar). The visual values in this spec are reproduced exactly; platform controls (back gesture, system bars, switch style) follow Android conventions. |
| D2 | Reference size | Comparison at 412 × 915 dp (Pixel 8). |
| D3 | Parentheses and constants | Reference scientific mode has no parentheses, π, or e, and parentheses are required for correct order of operations. The scientific layout keeps the reference grid of 4 columns by 9 rows and adds one strip of four keys ( ), π, and e, and a DEG/RAD toggle directly above the grid. This is the only layout change. |
| D4 | Tabs | Four tabs: Calculator, Converter, History, Settings. Reference 2 shows a Convert, Rates, Favorites, More bar inside Currency; that bar is replaced by a Currency segment inside Converter (Section 8.5), so the top-level tabs stay consistent. |
| D5 | Currency data | The reference says "Live rates, offline". This is implemented as: rates are cached and used offline, with the last-updated time shown. "Live" applies only when the user taps Refresh and the network is available. |
| D6 | Currency flags | Flags are vector flags from an MIT-licensed set (for example `flag-icons`), included in the app. No emoji flags, because they render differently across devices. |
| D7 | Equal sign colour | The "=" key uses the accent colour. Operator keys use the accent colour. Digits and functions use neutral keys. This matches the references. |
| D8 | Accent colour | Reference orange sampled as #FF9500 (iOS system orange). The value is locked after a colour-picker check against the references (Section 5.1). |
| D9 | History filter | "All", "Calculations", "Conversions". Reference 3 shows this filter; it is implemented exactly. |
| D10 | Reset | "Reset Settings" restores defaults and does not clear history. "Clear History" clears history and is separate. |

---

## 3. Platform and Technology

| Area | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 base with a custom theme |
| Architecture | MVVM. One ViewModel per screen. Calculation logic in a pure Kotlin module with no Android dependency. |
| Arithmetic | `java.math.BigDecimal` with `MathContext(34, RoundingMode.HALF_EVEN)` for all operations |
| Persistence | Room for history. DataStore for settings. Room for currency rate cache. |
| Dependency injection | Hilt |
| Navigation | Navigation Compose, type-safe routes |
| Flags | Vector drawables (MIT-licensed set), one per supported currency |
| Min SDK | 26 |
| Target SDK | 35 |
| Testing | JUnit 5, Turbine, Compose UI tests, Paparazzi or Roborazzi for screenshot comparison |

### 3.1 Calculation module boundaries
- `core/expression`: tokenizer, parser, evaluator. Pure functions. No I/O.
- `core/math`: BigDecimal implementations of sqrt, cube root, power, exp, ln, log10, sin, cos, tan, factorial.
- `core/units`: unit definitions and conversion.
- `core/format`: display formatting (grouping, scientific notation, precision).
- `core/currency`: rate lookup and cross-rate conversion.

---

## 4. Calculation Engine (Exact Behaviour)

### 4.1 Number entry
- Digits 0 to 9. Maximum 16 significant digits typed in one number; further digits are ignored and the display does not change (no error).
- Decimal point: only one per number. Pressing it after a number that already has a point does nothing.
- A number typed after "0" replaces the 0 (typing 5 after 0 shows 5, not 05).
- Leading zeros before a decimal are kept: 0.5.
- +/−: toggles the sign of the number being entered. If there is no number being entered, it negates the current result.
- %: see 4.4.
- Backspace (display swipe or the ⌫ control in Scientific landscape): removes the last digit of the number being entered. If the entry becomes empty, shows 0. Does nothing after a completed result.

### 4.2 Operators and order of operations
- Binary operators: + (addition), − (subtraction), × (multiplication), ÷ (division), x^y (power).
- Precedence: parentheses, then power and functions, then unary minus, then × and ÷, then + and −.
- Left to right for equal precedence.
- Operator pressed after an operator replaces the earlier operator, except after a unary function (for example after "sin" the next operator is an error, not a replacement).
- Operator pressed directly after "=" continues with the result.
- Implicit multiplication: a constant or a closing parenthesis followed by a number or "(" multiplies. Example: 2π is 2 × π; (2)(3) is 6.
- Typing a digit directly after "=" starts a new calculation.

### 4.3 Equals and repeat
- "=" evaluates the full expression.
- Pressing "=" again repeats the last operator and operand: 5 + 3 = 8, = 11, = 14.
- Repeat works only for binary arithmetic. After a scientific function it repeats the function.

### 4.4 Percent rules
- A + B% means A + (A × B ÷ 100). Example: 200 + 10% = 220.
- A − B% means A − (A × B ÷ 100). Example: 200 − 10% = 180.
- A × B% means A × (B ÷ 100). Example: 200 × 10% = 20.
- A ÷ B% means A ÷ (B ÷ 100). Example: 200 ÷ 10% = 2000.
- A standalone % divides the entry by 100. Example: 50% = 0.5.
- These rules are shown in the Help screen with the examples above.

### 4.5 Clear
- C: clears the number being entered. If nothing is being entered, clears the expression.
- AC (long press on C, or a second C within 1 second): clears everything, including the expression and any error.
- After an error, C and AC both clear the error.

### 4.6 Errors
| Condition | Display | Expression line |
|---|---|---|
| Division by zero | Error | Division by zero |
| 0 ÷ 0 | Error | Undefined |
| Square root of a negative | Error | Not a real number |
| Logarithm of zero or negative | Error | Logarithm needs a positive number |
| ln of zero or negative | Error | Logarithm needs a positive number |
| tan at 90° + k·180° (DEG) or π/2 + kπ (RAD) | Error | Tangent is undefined here |
| Factorial of a negative, a non-integer, or above 170 | Error | Factorial needs an integer from 0 to 170 |
| Result magnitude above 1e308 | Overflow | Number too large |
| Result magnitude below 1e−308 but not zero | 0 | Number too small, shown as 0 |
| Unbalanced parentheses at "=" | Error | Check parentheses |
| Empty function argument (for example "sin" then "=") | Error | Missing number |
| Power with 0^0 | 1 | Convention: 0^0 = 1 |

Error recovery: any digit, operator after a valid entry, or C clears the error. The history records errors as a separate entry type and does not save them as results.

### 4.7 Scientific functions
- Angle mode: DEG or RAD, toggled by the DEG/RAD key in the strip above the grid. Default DEG. The current mode is always shown as a small label in the display.
- sin, cos, tan: take the current number as the argument, in the chosen angle mode.
- sin⁻¹, cos⁻¹, tan⁻¹: not in the reference grid; not included in v1.
- ln: natural logarithm.
- log: base 10 logarithm.
- eˣ: exponential.
- x²: square.
- xʸ: power. Press xʸ, enter the exponent, then = or an operator.
- √: square root.
- ∛: cube root. Negative inputs give the real cube root (−8 gives −2).
- 1/x: reciprocal.
- n!: factorial, integer 0 to 170.
- π: 3.14159265358979323846264338327950288.
- e: 2.71828182845904523536028747135266250.
- ( and ): standard parentheses.

Function results are shown in the expression line as the function applied to the number, for example "sin(π / 2)".

### 4.8 Precision and rounding
- Internal calculation: 34 significant digits, half-even rounding.
- Display: up to 12 significant digits when the result is not an integer. Integers display in full up to 15 digits.
- Results with more than 12 significant digits are shown with 12 digits. The full value is kept in history.
- Digit grouping uses the locale's grouping separator. In English, 1000 displays as 1,000 (reference 1).
- Scientific notation is used when the magnitude is 1e15 or larger, or below 1e−6 but not zero. Format: 1.23456789012e+15 with the exponent in the display font.
- Settings can change the display precision to 6, 8, 10, or 12 significant digits. Default 12.

### 4.9 Basic test expressions (must pass)
| Expression | Result |
|---|---|
| 125 × 8 | 1,000 |
| 0.1 + 0.2 | 0.3 |
| 1 ÷ 3 × 3 | 1 |
| 2 + 3 × 4 | 14 |
| (2 + 3) × 4 | 20 |
| 200 + 10% | 220 |
| 200 − 10% | 180 |
| 200 × 10% | 20 |
| 200 ÷ 10% | 2,000 |
| 50 % | 0.5 |
| 5 + 3 = = | 11 |
| 7 ÷ 0 | Error |
| 0 ÷ 0 | Error |
| 2 ÷ 0 = then 5 | 5 (the error clears on the digit) |
| −5 + 3 | −2 |
| 9 ± | −9 |

### 4.10 Scientific test expressions (must pass)
| Input | Result |
|---|---|
| sin(π / 2) in DEG with π entered as 90 | 1 |
| sin 30 (DEG) | 0.5 |
| cos 60 (DEG) | 0.5 |
| tan 45 (DEG) | 1 |
| tan 90 (DEG) | Error |
| √144 | 12 |
| √−4 | Error |
| ∛−8 | −2 |
| 2 xʸ 10 | 1,024 |
| 7 n! | 5,040 |
| 0 n! | 1 |
| (−1) n! | Error |
| log 100 | 2 |
| log 0 | Error |
| ln e | 1 |
| eˣ with 1 | 2.71828182846 |
| 1/x with 4 | 0.25 |
| 1/x with 0 | Error |
| x² with 12 | 144 |

Values are checked to 12 significant digits against a reference table generated by a high-precision source and stored in `/test/reference`.

### 4.11 Implementation of transcendental functions
- sin, cos, tan, ln, exp, and π are implemented in BigDecimal using argument reduction and Taylor or Maclaurin series, with a precision of 40 digits, then rounded to 34.
- Degree conversion: x × π ÷ 180, using the 40-digit π constant.
- Tests compare every function against the reference table at 12 significant digits and against double precision at 1e−12 relative error across a grid of 1,000 inputs.

---

## 5. Visual Design System

### 5.1 Colours

Light theme:

| Token | Value | Use |
|---|---|---|
| `Background` | #F5F5F7 | Screen background |
| `Surface` | #FFFFFF | Converter cards, settings cards |
| `KeyNeutral` | #FFFFFF with 1dp `KeyBorder` | Digit and function keys |
| `KeyBorder` | #E5E5EA | Key outline |
| `KeyNeutralPressed` | #E5E5EA | Pressed neutral key |
| `Accent` | #FF9500 | Operators, equals, active segment fill, toggles on |
| `AccentPressed` | #E68600 | Pressed operator key |
| `TextPrimary` | #000000 | Display, titles |
| `TextSecondary` | #8E8E93 | Expression line, subtitles, metadata |
| `Divider` | #E5E5EA | Hairlines |
| `SegmentActive` | #1C1C1E | Active segment in Basic/Scientific and Unit/Currency switchers |
| `SegmentActiveText` | #FFFFFF | Text on active segment |
| `ErrorText` | #FF3B30 | Error reason in expression line |

Dark theme:

| Token | Value |
|---|---|
| `Background` | #000000 |
| `Surface` | #1C1C1E |
| `KeyNeutral` | #2C2C2E |
| `KeyBorder` | #3A3A3C |
| `KeyNeutralPressed` | #3A3A3C |
| `Accent` | #FF9F0A |
| `AccentPressed` | #E08900 |
| `TextPrimary` | #FFFFFF |
| `TextSecondary` | #8E8E93 |
| `Divider` | #38383A |
| `SegmentActive` | #FFFFFF |
| `SegmentActiveText` | #000000 |
| `ErrorText` | #FF453A |

Rules: the accent is the only saturated colour in the calculator interface. Flags and the calculator app icon are the only other colours.

### 5.2 Typography (Inter, bundled, OFL)

| Token | Size / line height | Weight | Use |
|---|---|---|---|
| `DisplayMain` | 72sp / 80sp | Light 300 | Current value (reference 1 "1,000") |
| `DisplayMainSmall` | 56sp / 64sp | Light 300 | Automatic size when value exceeds 9 characters |
| `DisplayMainTiny` | 40sp / 48sp | Light 300 | Automatic size when value exceeds 14 characters |
| `Expression` | 24sp / 30sp | Regular 400 | Expression line ("125 × 8") |
| `KeyLabel` | 32sp / 36sp | Regular 400 | Digit and operator keys |
| `KeyLabelFunction` | 18sp / 22sp | Medium 500 | Scientific function keys ("sin", "log") |
| `KeyLabelSmall` | 22sp / 26sp | Medium 500 | Basic-mode function keys |
| `ScreenTitle` | 17sp / 22sp | SemiBold 600 | Top bar titles |
| `SectionHeader` | 13sp / 18sp | Regular 400 | Settings section headers, uppercase not used |
| `RowTitle` | 17sp / 22sp | Regular 400 | Settings and list row titles |
| `RowValue` | 17sp / 22sp | Regular 400, `TextSecondary` | Settings values |
| `Caption` | 13sp / 18sp | Regular 400 | Metadata, timestamps |
| `SegmentLabel` | 15sp / 20sp | Medium 500 | Segmented control labels |
| `AppName` | 22sp / 28sp | SemiBold 600 | Settings app header |

The display font uses tabular figures so digits do not shift while typing.

### 5.3 Shape, spacing, and sizes

| Element | Value |
|---|---|
| Screen horizontal padding | 20dp |
| Top bar height | 56dp |
| Circular icon button (back, settings, info, history actions) | 44dp, `Surface` fill, 1dp `KeyBorder` outline, icon 22dp |
| Segmented control | 40dp height, fully rounded, `KeyNeutral` track, 4dp inner padding, active segment `SegmentActive` |
| Display area (value and expression) | Full width, from below the top bar to the top of the keypad, right-aligned, 20dp end padding, 16dp bottom padding |
| Keypad area | Bottom 58% of the screen, 20dp horizontal padding, 12dp bottom above the navigation inset |
| Key gap (horizontal and vertical) | 12dp |
| Key shape | Rounded rectangle, 28dp corner radius, aspect such that each key is 78dp high in basic mode |
| Key width (basic, 4 columns) | (screen width − 40dp − 3 × 12dp) ÷ 4, about 79dp at 412dp width |
| Wide zero key | Spans 2 columns |
| Scientific key height | 52dp, 16dp corner radius |
| Scientific key width | Same column width as basic keys |
| Scientific strip (D3) | 4 keys, 44dp height, 12dp corner radius, above the scientific grid |
| Bottom tab bar | 64dp content height plus navigation inset, `Surface`, 1dp top `Divider` |
| Converter card | `Surface`, 20dp corner radius, 20dp padding, no shadow |
| Settings card | `Surface`, 20dp corner radius, rows 52dp high, dividers inset 16dp from the start |
| Toggle | 51dp × 31dp, `Accent` when on |
| Currency row | 52dp high, flag 28dp circle clipped, code right-aligned in `Caption` |

### 5.4 Motion
- Key press: scale 0.94 over 80ms, release over 120ms. Background changes to `KeyNeutralPressed` or `AccentPressed`.
- Number change: no animation on digit entry. Value change after "=" fades in over 150ms.
- Segment switch: active fill slides over 200ms, ease-in-out.
- Error: the display shakes horizontally by 6dp twice over 300ms. Disabled when Reduce Motion is on.
- Settings toggles: 200ms.

### 5.5 Haptics
- Key press: light haptic (`TextHandleMove` equivalent), on by default, can be turned off.
- Error: error haptic pattern once.

### 5.6 Icons
Outlined, 1.5dp stroke, 22dp in buttons and 24dp in rows. Icons used: back chevron, settings (gear), info, history clock, trash, copy (two overlapping rectangles), chart (currency rates), refresh, swap (two arrows), chevron right, chevron down, star, share, rate (star), about (info circle), reset (circular arrow), theme (palette), display style (sun), font size ("Aa"), dark mode (moon), save history (clock with arrow), tape/area/volume/weight/temperature glyphs, length (ruler), mute.

---

## 6. Screens

### 6.1 Calculator, Basic [Reference 1, left]

Layout top to bottom:

1. Top bar (56dp, transparent over `Background`):
   - Right: settings icon button (gear), 44dp. Tapping opens Settings.
   - Left: empty. Note that the reference has no back button on this screen.
2. Display area:
   - Expression line: right-aligned, `Expression` style, `TextSecondary`, shows the expression being typed or the last calculation (for example "125 × 8"). Empty when no expression.
   - Main value: right-aligned, `DisplayMain`, `TextPrimary`. "1,000" in reference 1.
   - Error reason, when an error is active, replaces the expression line in `ErrorText`.
   - Angle mode label is not shown in Basic mode.
3. Keypad (basic, 5 rows, 4 columns, 12dp gaps):

   | Row | Col 1 | Col 2 | Col 3 | Col 4 |
   |---|---|---|---|---|
   | 1 | C (function) | +/− (function) | % (function) | ÷ (operator) |
   | 2 | 7 | 8 | 9 | × (operator) |
   | 3 | 4 | 5 | 6 | − (operator) |
   | 4 | 1 | 2 | 3 | + (operator) |
   | 5 | 0 (spans 2) | . | = (operator, equals) |

   - Function keys (C, +/−, %): `KeyNeutral`, `KeyLabelSmall`, `TextPrimary`.
   - Digit keys: `KeyNeutral`, `KeyLabel`, `TextPrimary`.
   - Operator and equals keys: `Accent`, white `KeyLabel` text.
   - Decimal key: displays "." at `KeyLabel` size.
   - Long press on C: All Clear (4.5).
   - Long press on "0": inserts "00" is NOT allowed; long press does nothing.
4. Bottom: Calculator tab selected in the bottom tab bar (see 6.7). In reference 1 the bar is absent; in this app the tab bar is shown on Calculator to keep navigation consistent (D4).

Mode switch: Basic and Scientific are reached from a segmented control shown at the top of the Scientific screen (6.2) and from a long press on the settings-gear area? No: Mode is chosen in Settings (Display Style section) and by swiping the display left or right. Default Basic. A visible control is also at the top right of the Calculator screen: a small "Basic / Sci" segmented toggle is NOT in reference 1; it is added as a 44dp icon button left of the gear that toggles mode, labeled "Scientific" in content description. This is a documented addition (D11).

### 6.2 Calculator, Scientific [Reference 1, right]

- Top bar:
  - Left: back chevron, 44dp, returns to Basic mode (it does not leave the app; it is the same calculator screen).
  - Right: segmented control "Basic" | "Scientific", 40dp, width 210dp, "Scientific" active (`SegmentActive`, white text on dark pill as in the reference). Tapping "Basic" returns to Basic mode.
- Display area:
  - Expression line: right-aligned, shows e.g. "sin(π / 2)".
  - Main value: right-aligned, shows "1".
  - Angle mode label: left of the expression line, `Caption`, `TextSecondary`, reads "DEG" or "RAD". Tapping it toggles the mode.
- Keypad:
  - Strip (D3, added): 4 keys across the top of the keypad, 44dp high, `KeyNeutral`, `KeyLabelFunction`: "( )", "π", "e", "DEG/RAD". "( )" inserts an opening parenthesis; long press inserts a closing one. The DEG/RAD key toggles mode.
  - Scientific grid, 4 columns, 52dp keys, 12dp gaps, 9 rows in the order below. Keys are `KeyNeutral` with `KeyLabelFunction` text unless marked as operator.

    | Row | Col 1 | Col 2 | Col 3 | Col 4 |
    |---|---|---|---|---|
    | 1 | sin | cos | tan | ln |
    | 2 | log | eˣ | x² | xʸ |
    | 3 | √ | ∛ | 1/x | n! |
    | 4 | C | +/− | % | ÷ (operator) |
    | 5 | 7 | 8 | 9 | × (operator) |
    | 6 | 4 | 5 | 6 | − (operator) |
    | 7 | 1 | 2 | 3 | + (operator) |
    | 8 | 0 (spans 2) | . | = (operator) |

    Note: the reference shows the digit block at 4 rows and the scientific block at 3 rows. The table above follows the reference layout exactly: scientific rows 1 to 3 and the basic block (C, +/−, %, ÷ row onward). Row 8 in the reference is the last row (0 spanning 2, ".", and "="). Count is 8 grid rows plus the strip.
- Bottom: tab bar, Calculator selected.

### 6.3 Calculator behaviour summary (both modes)

- Long press on the display: copy the displayed value to the clipboard. Toast "Copied".
- Swipe left or right on the display: delete the last digit (4.1).
- Hardware keyboard (tablet and Bluetooth keyboard): digits, + − * / ( ) . Enter and = equal, Backspace deletes, Escape clears, C clears entry, p types π, e types e, and s, c, t, l, r keys map to sin, cos, tan, log, sqrt when Scientific mode is on.
- TalkBack: each key reads its name ("seven", "multiply", "equals", "square root"). The display reads the full value ("one thousand").

### 6.4 Converter, Unit [Reference 2, left]

Layout top to bottom:

1. Top bar: back chevron (44dp, left), title "Converter" `ScreenTitle` centred, settings gear (44dp, right). Settings gear opens Settings; in reference 2 the gear is in this bar.
2. Segmented control, full width minus 20dp padding, 40dp: "Unit Converter" (active, `SegmentActive`) and "Currency Converter". Width of each segment is half the control.
3. Header card (`Surface`, 20dp radius, 88dp height, 16dp padding):
   - Left: 56dp rounded square tile (`KeyNeutral`) with the ruler glyph in `TextPrimary`, 32dp.
   - Right: title "Unit Converter" in `RowTitle`, subtitle "Convert anything, instantly" in `Caption`, `TextSecondary`.
4. Category chips (horizontal scroll, 36dp height, 8dp gap, pill):
   - "Length", "Weight", "Temperature", "Area", "Volume", "Speed", "Time", "Data".
   - Selected chip: `SegmentActive` fill, `SegmentActiveText` text. Unselected: `KeyNeutral`, `TextPrimary` text.
   - The row scrolls horizontally; the partially visible chip at the right edge is intentional (reference shows "Volu" cut off).
5. Conversion card "From" (`Surface`, 20dp radius, 20dp padding, 96dp height):
   - Label "From" in `Caption`, `TextSecondary`, top-left.
   - Value field, `DisplayMainSmall`-sized (48sp / 56sp), left-aligned, with a 2dp blinking cursor bar on the left edge of the field (as in the reference).
   - Unit picker at the right: pill, 40dp height, `KeyNeutral`, unit name in `RowTitle` ("Meter"), with a down chevron. Opens a unit list sheet.
6. Swap button: 44dp circle, `Surface`, 1dp `KeyBorder` border, centred on the boundary between the two cards, overlapping them by 22dp. Icon: two arrows (swap). Tapping swaps units and keeps the converted value as the new input.
7. Conversion card "To" (same size as "From"):
   - Label "To".
   - Result value, `DisplayMainSmall`, read-only, selectable text.
   - Unit picker at the right, same as above.
8. Equivalence list card (`Surface`, 20dp radius):
   - Rows, 48dp each, divider between rows, showing the base conversions for the chosen unit, for example "1 Meter = 3.28084 Feet", "1 Meter = 1.09361 Yards", "1 Meter = 0.001 Kilometers", "1 Meter = 100 Centimeters".
   - Each row ends with a copy icon button (44dp), which copies that line.
   - The rows are the chosen unit compared with the other units in the category, in a fixed order, showing up to 4 rows. Rows are generated from the unit table; they are never typed by hand.
9. Quick category bar at the bottom (above the tab bar): four 80dp × 64dp tiles, `Surface`, 16dp radius: "Area", "Volume", "Weight", "Temp". Each tile has an outlined icon 24dp and label `Caption`. Tapping selects that category. These are shortcuts to the chips above; they do not add categories.

Rules:
- Input accepts digits, decimal point, and a leading minus sign only.
- Conversion precision: 6 significant digits by default, set by Display precision in Settings (4.8). Input is never rounded; only the displayed result is rounded.
- Empty input shows an empty result, not 0.
- Temperature conversions use the exact formulas: C to F = C × 9/5 + 32, F to C = (F − 32) × 5/9, C to K = C + 273.15, K to C = K − 273.15 (computed in BigDecimal).
- Changing category resets the units to the first two units in that category and keeps the input.

### 6.5 Converter, Currency [Reference 2, right]

Layout top to bottom:

1. Top bar: back chevron (44dp, left), title "Currency" centred, right: a 44dp icon button with a bar-chart glyph, which opens the Rates list (6.6).
2. Segmented control, same as 6.4, with "Currency Converter" active.
3. Header card: left, a 56dp tile with "$ €" glyphs in `TextPrimary` (the glyph is drawn text, not an image), right: "Currency Converter" in `RowTitle`, subtitle "Live rates, offline" in `Caption`.
4. "From" card:
   - Label "From", value field "100" (`DisplayMainSmall`), with the same blinking cursor as 6.4.
   - Currency picker at right: flag 28dp circle, code "USD" in `RowTitle`, down chevron. Opens the currency picker (6.5.1).
5. Swap button (same as 6.4).
6. "To" card:
   - Label "To", result value "8,376.50" (`DisplayMainSmall`, read-only), with thousands grouping and 2 decimal places.
   - Currency picker at right: flag and code "INR".
7. Rate strip (`KeyNeutral`, 16dp radius, 48dp height, centred text):
   - Line 1: "1 USD = 83.7650 INR" in `RowValue`.
   - Line 2: "Last updated: {date and time}" in `Caption`, `TextSecondary`, using device locale.
   - Right: refresh icon button (44dp). Tapping requests fresh rates. While refreshing, the icon rotates. On failure: a Snackbar "Could not update rates. Showing last saved rates from {date}." No rate is changed.
8. "Popular Currencies" section header in `SectionHeader`.
9. Popular list card (`Surface`, 20dp radius, rows 52dp, dividers inset):
   - Rows: US Dollar (USD), Euro (EUR), British Pound (GBP), UAE Dirham (AED), Saudi Riyal (SAR), then more in the same style as needed.
   - Row: flag 28dp at left, currency name `RowTitle`, code in `RowValue` at right.
   - Tapping a row sets it as the "To" currency. Long press sets it as "From".
10. Bottom: tab bar, Calculator/Converter selection — Converter selected.

#### 6.5.1 Currency picker
- Full-screen sheet with search field (56dp, `KeyNeutral` fill, 16dp radius, placeholder "Search currency").
- List of all supported currencies, sorted by name, with the favourites (star) at top.
- Each row: flag, name, code. Star at right toggles favourite.
- Only currencies with a rate in the data source are listed. A currency with no rate is not shown.

#### 6.5.2 Currency rules
- Cross-rate conversion: amount × (rate to target) ÷ (rate to source), using the base currency of the data source (EUR for ECB data). All cross-rates use BigDecimal.
- Result rounding: 2 decimal places for most currencies; currencies with 0 minor units (JPY, KRW) show 0 decimal places; 3 for BHD, KWD, OMR, JOD, TND, LYD (ISO 4217 minor units).
- Rates are stored with the time they were fetched. Stale rates (older than 24 hours) show a note in the rate strip: "Rates are older than 24 hours."

### 6.6 Rates list (from the currency screen bar icon)
- Top bar: back chevron, title "Rates", right: refresh icon.
- List of all currencies with a rate, each row showing flag, code, name, and rate to the base currency in `RowValue`. Sorted by code.
- Tapping a row shows a small detail card: rate history for the last 7 days if stored, otherwise only today's rate with the date. No chart is invented if history is not stored.

### 6.7 Tab bar (all top-level screens)
- Four items, equal width: Calculator (keypad glyph), Converter (swap glyph), History (clock glyph), Settings (gear glyph).
- Labels `Caption`, 11sp in the icon's colour; active item uses `Accent`.
- Selected indicator: the icon and label take `Accent`, plus a 3dp rounded underline under the label, 24dp wide.
- The bar is hidden only while the currency picker sheet or the unit list sheet is open.

### 6.8 Unit picker sheet
- Bottom sheet, 24dp top radius, drag handle 36dp × 5dp in `Divider`.
- Title: category name, `SectionHeader`.
- Search field (same style as 6.5.1).
- List of units in the category, each row with name, symbol in `Caption`, and a check mark on the selected unit.
- Units per category (exact conversion factors in the unit table, stored in base units):
  - Length: Meter (base), Kilometer, Centimeter, Millimeter, Mile, Yard, Foot, Inch, Nautical mile.
  - Weight: Kilogram (base), Gram, Milligram, Tonne, Pound, Ounce, Stone.
  - Temperature: Celsius, Fahrenheit, Kelvin.
  - Area: Square meter (base), Square kilometer, Square centimeter, Hectare, Acre, Square foot, Square inch, Square mile.
  - Volume: Cubic meter (base), Liter, Milliliter, US gallon, US fluid ounce, Cubic foot, Cubic inch.
  - Speed: Meter per second (base), Kilometer per hour, Mile per hour, Knot, Foot per second.
  - Time: Second (base), Millisecond, Minute, Hour, Day, Week, Year (365 days).
  - Data: Byte (base), Kilobyte, Megabyte, Gigabyte, Terabyte (decimal SI), Kibibyte, Mebibyte, Gibibyte (binary).

### 6.9 History [Reference 3, right]

Layout top to bottom:

1. Top bar: back chevron (44dp, left), title "History" centred, right: trash icon button (44dp). Tapping trash asks: "Clear all history? This cannot be undone." with Cancel and Clear (Clear in `ErrorText`).
2. Segmented control (full width, 40dp): "All" (active, `SegmentActive`), "Calculations", "Conversions". Filters the list.
3. List card (`Surface`, 20dp radius, 16dp padding inside rows):
   - Each row, minimum 72dp:
     - Left: expression in `KeyLabelSmall`-scale text (24sp), `TextPrimary`. For example "125 × 8".
     - Below expression: result line in `Caption`, `TextSecondary`, with "= 1,000".
     - Right: time of the entry in `Caption` ("9:32 AM") and a chevron.
   - Converter entries show "1 Meter = 3.28084 Feet" style text with the same layout.
   - Error entries are not saved. Only successful results are saved.
   - Dividers between rows, inset 16dp from start.
   - Entries are grouped by day with a `SectionHeader` ("Today", "Yesterday", or the full date).
4. Bottom: "Clear History" button, full width, 52dp, `KeyNeutral` fill, pill, `TextPrimary` text, with trash icon. Confirms before clearing.

Behaviour:
- Tap an entry: opens the Calculator with the expression loaded in the display and the result shown. Pressing "=" recalculates; the result must match the stored result, otherwise the stored result is shown with a note "This result was calculated with different settings."
- Swipe left on an entry: Delete, with undo for 4 seconds.
- Long press: Copy result, Copy expression, Delete.
- Save History setting off: no new entries are added. Existing entries stay until cleared.
- Empty state: "No history yet" with body "Calculations and conversions you make appear here." No button.
- Filter empty state: "No calculations yet" or "No conversions yet" with the same body style.
- Maximum entries: 10,000. Oldest entries are removed beyond that, and the user is told in Settings.

### 6.10 Settings [Reference 3, left]

Layout top to bottom:

1. Top bar: back chevron (44dp, left), title "Settings" centred, right: info icon button (44dp). Tapping opens About (6.11).
2. App header (`Surface` card, 20dp radius, 96dp height, 16dp padding):
   - Left: 64dp rounded square app icon (four keys: three dark keys and one orange equals key, drawn as vector on a white rounded square with shadow of 4dp). This is the app icon, reused in launcher.
   - Right: "Calculator" in `AppName`, "Version 1.0.0" in `Caption`, "Offline • No Ads" in `Caption`, `TextSecondary`.

Sections below. Section header in `SectionHeader` above each card. Cards: `Surface`, 20dp radius, rows 52dp, dividers inset 16dp from start of text.

**Appearance**
- Theme: System (default), Light, Dark. Row value shows the current choice. Opens a picker with three options.
- Display Style: Modern (default), Classic. Modern: keys as in 5.3. Classic: square keys with 4dp corner radius, same layout. Row value shows the choice.
- Font Size: Small, Medium, Large (default), Extra Large. Scales the display and key labels by 0.85, 1.0, 1.15, and 1.3 respectively, on top of system font scaling. Row value shows the choice.
- Dark Mode: switch. Only shown when Theme is System. When Theme is Light or Dark, the row is hidden. (This avoids a switch that contradicts the theme picker.) Reference 3 shows the switch, which is the System case.

**Calculation**
- Save History: switch, default on.
- Clear History: row with chevron. Confirms (6.9).
- Angle Mode: DEG (default) or RAD. Row value shows the current mode.
- Display Precision: 6, 8, 10, or 12 significant digits. Default 12.
- Digit Grouping: On (default) or Off. "1,000" or "1000".
- Haptic Feedback: switch, default on.
- Keep Mode on Restart: switch, default on. Keeps Basic or Scientific after the app closes.

**Converter**
- Default Category: Length (default) or the last used.
- Currency Rates: "Refresh now" row with the last-updated time as value. Triggers a refresh.
- Auto Refresh Rates: Never (default), Daily, or When Opened. "When Opened" fetches rates on app open if rates are older than 24 hours and the network is available.

**About**
- Rate App: opens the Play Store listing. Row chevron.
- Share App: system share sheet with the store link.
- About: opens About (6.11). Row chevron.

**Reset**
- Reset Settings: full-width button, 52dp, `KeyNeutral` pill with reset icon. Confirms with "Restore default settings? Your history is not affected." Restores all values in this screen to defaults.

### 6.11 About
- Top bar: back chevron, title "About".
- App icon, name, version, build date.
- "Offline. No ads. No tracking. No account." in `Body`.
- Data sources: currency rates (source name and licence, as configured), flag icons (MIT), Inter (OFL).
- Open-source licences screen.
- Privacy policy row (opens URL in strings).
- Feedback row: opens email draft to the developer address in strings.

---

## 7. Offline and Network Behaviour

| Feature | Offline | Network needed |
|---|---|---|
| Basic and Scientific calculation | Yes | No |
| Unit conversion | Yes | No |
| Currency conversion | Yes, using saved rates with date shown | No, except Refresh |
| History | Yes | No |
| Settings | Yes | No |
| Refresh currency rates | No | Yes |
| Rate, share, feedback | Opens external app | Depends on that app |

- Currency rates are stored in Room with fetch time and source.
- If no rates have ever been fetched, the currency screen shows the built-in rates bundled with the app at build date, labelled "Built-in rates from {date}. Refresh when online to update." Built-in rates are taken from the same licensed source at build time, and the build script refuses to build if that source is missing.

---

## 8. Data Model

### 8.1 Room: `history`
- `id` (Long, autoincrement)
- `type` (CALCULATION, CONVERSION)
- `expression` (String, exact text)
- `result` (String, exact result text, full precision)
- `displayResult` (String, as shown)
- `angleMode` (DEG or RAD at time of calculation, for scientific entries)
- `createdAt` (Long, epoch milliseconds)

Index on `createdAt`. Retention limit 10,000 rows.

### 8.2 Room: `currency_rate`
- `code` (String, ISO 4217, primary key)
- `name` (String)
- `rateToBase` (String, BigDecimal text)
- `base` (String, for example "EUR")
- `fetchedAt` (Long)
- `source` (String)

### 8.3 DataStore: settings
Keys: `theme`, `display_style`, `font_size`, `dark_mode_override` (only used when theme is System), `save_history`, `angle_mode`, `precision`, `digit_grouping`, `haptics`, `keep_mode`, `default_category`, `auto_refresh`, `last_mode`, `last_category`, `favourite_currencies` (set of codes), `last_from_currency`, `last_to_currency`.

### 8.4 Unit table
Stored in code as a Kotlin object list, each unit: `id`, `category`, `nameKey` (string resource), `symbol`, `toBase` (BigDecimal factor) or formula for temperature. Tests check each factor against published values.

---

## 9. Architecture

```
com.calculator.app
├── App.kt
├── MainActivity.kt
├── ui/
│   ├── theme/                 // Colour tokens, Type, Shape, Dimens, Theme (light and dark)
│   ├── components/            // CalcKey, Display, SegmentedControl, SettingsRow,
│   │                          // SettingsCard, CurrencyRow, UnitRow, HistoryRow,
│   │                          // BottomTabBar, UnitPickerSheet, CurrencyPickerSheet,
│   │                          // ConfirmDialog, FlagIcon, SwapButton, RateStrip
│   ├── calculator/            // CalculatorScreen (Basic and Scientific), CalculatorViewModel
│   ├── converter/             // ConverterScreen, UnitConverter, CurrencyConverter, RatesScreen
│   ├── history/
│   ├── settings/
│   └── about/
├── navigation/
├── core/
│   ├── expression/            // Tokenizer, Parser, Evaluator, ErrorType
│   ├── math/                  // BigDecimal sqrt, cbrt, pow, exp, ln, log10, sin, cos, tan, fact
│   ├── units/                 // UnitTable, Converter
│   ├── format/                // NumberFormatter (grouping, scientific notation, precision)
│   └── currency/              // CrossRate, RateRules (minor units)
├── data/
│   ├── local/                 // AppDatabase, HistoryDao, CurrencyRateDao
│   ├── prefs/                 // SettingsStore
│   ├── remote/                // RateSource (HTTPS, only on user Refresh or When Opened)
│   └── built-in/              // Bundled rates asset with build-time check
└── di/
```

Rules:
- `core` has no Android imports. It is tested on the JVM.
- The ViewModel for the calculator holds the expression as a list of tokens, not a string, so editing and undo are exact.
- Nothing in `core` performs I/O.

---

## 10. Testing

### 10.1 Core unit tests (JVM)
- Parser: every basic and scientific expression in 4.9 and 4.10 returns the listed result.
- Precedence: 200 generated expressions compared with a reference evaluator (for example a second implementation using a different algorithm), with random operands and operators.
- Percent rules: all four cases of 4.4 plus edge cases (zero, negatives, decimals).
- Repeat rule: "=" repeat in 4.3 for addition, subtraction, multiplication, division, and functions.
- Error table: every row in 4.6 produces the listed error message.
- Precision: rounding half-even on 1,000 random values, and 12-digit display for values from 1e−6 to 1e15.
- Scientific notation: thresholds at 1e15 and 1e−6.
- Functions: sin, cos, tan, ln, log, exp, sqrt, cbrt, pow, factorial, each compared with reference values to 12 significant digits across 1,000 inputs, with special values (0, 1, π/2 in RAD, 90 and 270 in DEG, negative cube roots).
- Units: every factor and temperature formula checked against published values; round-trip conversion error below 1e−12 relative.
- Currency: cross-rate correctness with three rate sets, minor-unit rounding for JPY, KRW, BHD, KWD.
- History: entry round-trip: save, reload, recalculate, same result.

### 10.2 UI tests (Compose)
- Basic mode: type "125 × 8 =" and check display "1,000" and expression "125 × 8".
- Scientific mode: type "sin", "(", "π", "/", "2", ")", "=" and check display "1".
- Error: type "7 ÷ 0 =" and check "Error" and "Division by zero". Then type "5" and check "5".
- Long press C clears all.
- Swipe on display deletes a digit.
- Converter: change unit, swap, copy equivalence line, check clipboard.
- Currency: offline with saved rates shows date; refresh failure shows snackbar and keeps rates.
- History: save, reopen, filter, delete with undo, clear with confirmation.
- Settings: each toggle persists after app restart; Theme and Dark Mode row visibility rule (6.10).
- Keep Mode on Restart restores Scientific mode after restart.

### 10.3 Screenshot comparison
- Basic, Scientific, Unit Converter, Currency, History, Settings, About, each at 412 × 915 dp, light and dark, compared with the references after excluding the status bar and navigation areas.
- Pass: 99% pixel match after exclusions. Differences are reviewed and either fixed or recorded in Section 2.

### 10.4 Device matrix
- Android 8.0 (API 26) through Android 15 (API 35).
- Phone: 360 × 780 dp and 412 × 915 dp. Tablet: 600 dp and wider uses a two-column layout for Calculator and Converter.
- Font scale 1.0×, 1.3×, 2.0×.
- Offline pass in airplane mode for all features except Refresh.

---

## 11. Accessibility

- Every key has a content description with its name. Operators read as "plus", "minus", "times", "divided by", "equals". Functions read as "sine", "cosine", "tangent", "natural log", "log base 10", "square root", "cube root", "reciprocal", "factorial", "e to the x", "power".
- The display announces the new value after each key press, with a polite live region, and announces errors assertively.
- Touch targets at least 48dp. Keys are 52dp minimum in Scientific and about 78dp in Basic.
- Text scales to 200%. Keys grow in height with font scale; the grid never clips.
- Colour is not the only cue: operators have symbols, errors have text, and the selected segment has its label in bold.
- Reduce Motion turns off shake and slide animations.
- Hardware keyboard navigation with Tab and Enter works on every screen.

---

## 12. Localisation

- Interface strings in `strings.xml` with plurals where needed.
- Launch languages: English, Arabic (full right-to-left layout, with Arabic-Indic digits when the device language is Arabic and the Digit Grouping setting is on), Spanish, French, German, Hindi, Portuguese, Indonesian, Japanese, Simplified Chinese.
- Decimal separator follows the locale: "." in English, "," in German and French. The display respects this; the expression parser accepts the locale's separator and the "." always.
- Currency names follow the device locale where ISO data provides them.

---

## 13. Privacy and Store Compliance

- No account, no advertising identifier, no analytics that transmit calculation content.
- Network use: only the currency rate source, only on Refresh or When Opened (if the user chose it). The request carries no personal identifier.
- Permissions: `INTERNET` (rates only), `ACCESS_NETWORK_STATE`, and `VIBRATE` (haptics). No storage, location, contacts, or camera permissions.
- Backup: history and settings may be included in device backup. Currency rates are excluded because they are refreshed.
- Data Safety form: no data collected, no data shared, currency rate requests are not linked to the user.

---

## 14. Roadmap

### 14.1 v1.0 (scope of this document)
Everything in Sections 4 to 10.

### 14.2 v1.1
- Date calculator (difference between dates, add or subtract days).
- Tip and split bill calculator.
- Additional unit categories: fuel economy, pressure, energy, angle.

### 14.3 v1.2
- Graphing of a single expression with a pinch-to-zoom plot, offline.
- Calculation tape view with editable past lines.
- Widget for the home screen with a basic calculator and last result.

---

## 15. Acceptance Checklist

- [ ] Every key on Basic and Scientific layouts (Sections 6.1 and 6.2) produces the behaviour in Section 4.
- [ ] Every test expression in 4.9 and 4.10 passes.
- [ ] Every error in 4.6 shows the listed message and clears correctly.
- [ ] Percent rules in 4.4 pass in all four operator cases.
- [ ] Precision and scientific notation rules in 4.8 pass at the listed thresholds.
- [ ] All unit factors and temperature formulas pass against published values.
- [ ] Currency conversion uses saved rates offline, shows the fetch time, and never invents a rate.
- [ ] History saves, reopens, recalculates, filters, deletes with undo, and clears with confirmation.
- [ ] Settings persist after restart; Theme and Dark Mode row rule works.
- [ ] Screenshot comparison passes at 412 × 915 dp in light and dark themes.
- [ ] Accessibility and font scaling checks pass.
- [ ] Offline pass in airplane mode passes for all features except Refresh.
- [ ] Release build is signed, minified, and passes Play policy checks.

---

## 16. Honest Limits

- The currency rates depend on the chosen data source. Currencies it does not publish are not offered, and the app says so rather than estimating them.
- Offline rates are only as current as the last refresh. The app shows the date so users can judge them.
- Scientific functions are exact to 12 significant digits as displayed, and internally to 34 digits. Results at the extreme limits of the number range follow the rules in 4.6 rather than returning approximate values.
- Some reference visuals (such as the flag set and app icon) must be produced under a licence the team holds; the spec requires licence records for each.

