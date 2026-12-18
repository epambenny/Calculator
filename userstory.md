# SDLC Notes: Add sin function

| Item | Value |
| --- | --- |
| Repository | epambenny/Calculator (https://github.com/epambenny/Calculator.git) |
| Ref | master |
| Resolved SHA | 2a459a169330e06d93548a7520e9dc6a2c93d1b1 |
| Planned branch | feature/add-sin-function (not yet created) |
| Task | "add sin function" to the calculator |

## Requirements

### Story

As a user of the Scientific calculator mode, I want a `sin` button so that I can
compute the sine of the number on the display without leaving the calculator.

### Problem

The Scientific mode currently offers only three extra functions: square root,
power (`pow`) and natural log (`ln`). There is no trigonometric support, so users
must use another tool to get sin(x).

### Repository findings (read from the local checkout at the SHA above)

- All logic is in one Swing class, `src/main/java/com/houarizegai/calculator/ui/CalculatorUI.java`.
  There is no expression parser. The calculator is a classic immediate-execution
  design driven by fields `selectedOperator`, `typedValue`, `go` and `addToDisplay`.
- The display is `inputScreen`, a non-editable `JTextField` about 350 px wide with
  a 33 pt font.
- Scientific-only buttons are `btnRoot` ("√"), `btnPower` ("pow") and `btnLog`
  ("ln"). They sit in column index 4, rows 1 to 3, are created hidden, and are
  shown or hidden in `initCalculatorTypeSelector()`. Column 4, rows 4 and 5 are
  free. Switching to Scientific widens the window by 80 px.
- `applyTheme()` sets foreground and background on every button explicitly, so a
  new button must be added there or it will be unthemed.
- Unary functions (`√`, `ln`) are inline in a button listener. They guard with
  `Pattern.matches(DOUBLE_OR_NUMBER_REGEX, display)` and `go`, compute with
  `Math.*`, format with an inline regex (whole numbers shown as int, otherwise
  `String.valueOf(double)`), set `selectedOperator` to a marker char
  (`'√'`, `'l'`) and set `addToDisplay = false`.
- Only `calculate(double, double, char)` is public and unit-tested
  (`src/test/java/com/houarizegai/calculator/CalculatorUITest.java`, JUnit 5
  `@ParameterizedTest`). Its `default` branch returns `secondNumber`.
- Findings that affect this feature:
  - F1. `DOUBLE_OR_NUMBER_REGEX` accepts only plain decimals. Any result that
    `String.valueOf(double)` renders in scientific notation (for example
    `1.2246467991473532E-16`, which is `Math.sin(Math.PI)`) or `NaN`/`Infinity`
    makes every operator, `=` and function button silently do nothing until `C`
    is pressed. An unrounded sin result would hit this for common inputs.
  - F2. Existing `√` and `ln` overwrite `typedValue` and `selectedOperator`, so a
    pending operation is lost. For example `2 + 9 √ =` gives 3, not 5. Copying
    that pattern for sin would reproduce the flaw.
  - F3. `C` resets display, operator and `typedValue` but not `go` or
    `addToDisplay`.
  - F4. The existing test constructs `new CalculatorUI()`, which creates a
    visible `JFrame`. It fails with `HeadlessException` on a headless machine.
  - F5. `pom.xml` pins no `maven-surefire-plugin` version. An old default may not
    discover JUnit 5 tests. The Verification phase must check that tests actually
    execute, not only that the build is green.
  - F6. No `sin`/`cos`/`tan`/`sqrt` code exists beyond `Math.sqrt`, `Math.log`
    and `Math.pow` in the UI class.

### Actors

- End user (primary): uses the Swing app in Scientific mode.
- Developer or maintainer: extends the calculator and runs the Maven unit tests.
- No external systems, network, persistence or authentication are involved.

### Functional requirements

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-1 | A button labelled `sin` is added to the calculator UI. | Must |
| FR-2 | The `sin` button is visible only in Scientific mode and hidden in Standard mode, following the `btnRoot`/`btnPower`/`btnLog` show/hide pattern. Switching modes back and forth keeps this rule. | Must |
| FR-3 | The button is placed in the free grid slot (column index 4, row index 4), under `ln`, without overlapping or moving any existing control. The Scientific-mode window must show it fully (no clipping). | Must |
| FR-4 | The button uses the same font, size, cursor and focus behaviour as the other buttons. Theme colours are applied like the other scientific function buttons (text colour and operator background), for every theme in `application.yaml`, including after a theme switch. | Must |
| FR-5 | Pressing `sin` when the display holds a valid plain number (matches `DOUBLE_OR_NUMBER_REGEX`) and `go` is true replaces the display with sin of that number. | Must |
| FR-6 | Angle unit is radians (see OQ-1). The computation is `Math.sin(double)` of the displayed value, with no extra unit conversion. The unit is stated to the user, in the tooltip of the `sin` button at minimum (for example "sin (radians)"). | Must |
| FR-7 | The result is rounded to at most 10 decimal places (HALF_UP), trailing zeros are removed, and the output never uses scientific notation (see OQ-3). Whole-number results show without a decimal point (existing convention). A result that rounds to zero, including negative zero, shows as `0`, never `-0`, `-0.0` or `0.0`. | Must |
| FR-8 | A sin result is always a string accepted by `DOUBLE_OR_NUMBER_REGEX`, so the user can keep working: typing another operator, `=`, `sin`, `√` or `ln` all work on it. | Must |
| FR-9 | After `sin`, the next digit or `.` starts a new number (`addToDisplay = false`), the same as after `√` and `ln`. `sin` pressed again applies to the displayed result (nested sin). | Must |
| FR-10 | A pending binary operation survives `sin` (see OQ-4). `2 + 1 sin =` evaluates 2 + sin(1). `sin` applies only to the number currently shown, never to the whole running result. | Must |
| FR-11 | If the display is not a plain number (empty, `NaN`, `Infinity`, `-Infinity`, or any scientific-notation text such as `1.0E30`), pressing `sin` does nothing: the display and internal state are unchanged and there is no exception. This matches `√` and `ln`. | Must |
| FR-12 | If `go` is false (an operator was just pressed and no new number typed), `sin` is ignored, matching `√` and `ln`. | Should |
| FR-13 | `C` after a sin result resets to `0` and the next sin is computed fresh. Backspace (`<-`) after a sin result behaves as it does after other results (no new behaviour). | Must |
| FR-14 | Existing behaviour of all other buttons, `calculate(double,double,char)` and the themes is unchanged. `sin` does not add a case to the binary `calculate` method (it is unary). | Must |
| FR-15 | The sin computation and its formatting are placed in a unit-testable method that needs no visible window (for example a public or package-visible method taking a double and returning a String or double). The exact shape is left to Architecture. | Must |

### Acceptance criteria (Gherkin)

```gherkin
Feature: sin function in Scientific mode

  Background:
    Given the calculator is started and "Scientific" is selected

  Scenario: sin button visibility follows calculator type
    Then the "sin" button is visible
    When I select "Standard"
    Then the "sin" button is not visible
    When I select "Scientific"
    Then the "sin" button is visible

  Scenario: sin button does not overlap other controls
    Then the "sin" button bounds do not intersect any other visible button or the display
    And the button lies fully inside the window content area

  Scenario Outline: sin of a typed number (radians)
    Given the display shows "<input>"
    When I press "sin"
    Then the display shows "<result>"

    Examples:
      | input    | result        | note                               |
      | 0        | 0             | exact zero, no decimal point       |
      | 1        | 0.8414709848  | rounded to 10 decimals             |
      | 0.5      | 0.4794255386  |                                    |
      | 3.141592653589793 | 0                  | sin(pi) is 1.2e-16, rounds to 0, not "1.22E-16" |
      | 1.5707963267948966| 1                  | sin(pi/2)                         |
      | -1       | -0.8414709848 | odd function, sign kept            |
      | -0       | 0             | no "-0"                            |
      | 30       | -0.9880316241 | radians, not 0.5                   |
      | 100      | -0.5063656411 |                                    |
      | 1000000  | -0.3499935022 | large angle, exact Math.sin value rounded |

  Scenario: sin of a very large angle stays valid
    Given the display shows "1000000000000"
    When I press "sin"
    Then the display shows a plain decimal number between -1 and 1 with at most 10 decimals
    And the display does not contain "E"

  Scenario: sin result can be used in further calculation
    Given the display shows "1"
    When I press "sin"
    And I press "+"
    And I type "1"
    And I press "="
    Then the display shows "1.8414709848"

  Scenario: sin keeps a pending operation
    Given I typed "2", pressed "+", typed "1"
    When I press "sin"
    And I press "="
    Then the display shows "2.8414709848"

  Scenario: sin on a number typed after a multiplication
    Given I typed "3", pressed "*", typed "0"
    When I press "sin"
    And I press "="
    Then the display shows "0"

  Scenario: nested sin
    Given the display shows "1"
    When I press "sin"
    And I press "sin"
    Then the display shows "0.7456241417"

  Scenario: typing after sin starts a new number
    Given I pressed "sin" with "1" on the display
    When I type "5"
    Then the display shows "5"

  Scenario: sin on a result produced by "="
    Given I computed "3 + 4 =" so the display shows "7"
    When I press "sin"
    Then the display shows "0.6569865987"

  Scenario: sin is ignored right after an operator
    Given I typed "5" and pressed "+"
    When I press "sin"
    Then the display and the pending operation are unchanged

  Scenario Outline: sin is ignored when the display is not a plain number
    Given the display shows "<text>"
    When I press "sin"
    Then the display still shows "<text>"
    And no exception is thrown

    Examples:
      | text      |
      | Infinity  |
      | NaN       |
      | 1.0E30    |

  Scenario: sin after division by zero does not crash
    Given I computed "1 / 0 =" so the display shows "Infinity"
    When I press "sin"
    Then the display still shows "Infinity"
    When I press "C"
    Then the display shows "0"

  Scenario: C clears a sin result
    Given I pressed "sin" with "1" on the display
    When I press "C"
    Then the display shows "0"

  Scenario Outline: sin button is themed
    Given the theme "<theme>" is selected
    Then the "sin" button text colour equals the theme text colour
    And the "sin" button background equals the theme operator background

    Examples:
      | theme                          |
      | each theme in application.yaml |

  Scenario: existing scientific buttons are unaffected
    Given the display shows "9"
    When I press "√"
    Then the display shows "3"
```

The sample values above are rounded `Math.sin` results (radians) and must be
re-verified against the JVM during Verification. Values were computed by hand
or reasoned from known sines and are indicative, not authoritative.

### Edge cases and boundary conditions

- Zero, negative zero, negative numbers and numbers with a trailing `.` (such as
  `5.`, which matches the regex) all work. `5.` is treated as 5.
- Angles that are exact multiples of pi cannot be represented exactly. Rounding
  to 10 decimals is what makes sin(pi) show `0` (FR-7).
- Very large angles: `Math.sin` is defined for all finite doubles, so no error
  occurs. Accuracy for huge inputs is limited by the double input itself. This
  is documented, not "fixed".
- Very long typed inputs: the display has no length limit on typing. Sin handles
  long numeric strings through `Double.parseDouble`. The output is at most about
  13 characters, which fits the display.
- Results in scientific notation from earlier operations (for example `pow`
  giving `1.0E30`) make the display fail the regex. Sin does nothing then (FR-11).
  Changing this existing behaviour is out of scope.
- Repeated rapid clicks must not corrupt state (single-threaded Swing event
  thread, no new threads are introduced).
- Mode switch while a sin result is displayed: the result stays on the display
  and the sin button hides or shows with the mode.

### Non-functional and operational requirements

- NFR-1 Compatibility: Java 11, Maven, no new runtime dependencies. No change to
  `pom.xml` except, if needed, pinning the surefire plugin so tests run (F5); that
  would need user approval.
- NFR-2 Consistency: follow the code style of the existing class (4-space indent,
  `btnXxx` field naming, `createButton`, listener lambdas). Prefer extracting the
  new logic into a small helper rather than copy-pasting the long inline block;
  do not refactor other buttons.
- NFR-3 Testability and coverage: add unit tests for the sin logic (FR-15) using
  JUnit 5 `@ParameterizedTest` like the existing test, covering zero, negative,
  radians reference values, pi and pi/2 rounding, large angles, formatting (no `E`,
  no `-0`), and the not-a-plain-number cases. Existing tests must still pass. UI
  tests that need a display must either be skipped when headless or avoided
  (F4). Record the exact commands and results in Verification.
- NFR-4 Performance: a sin press completes within a single UI event with no
  perceptible delay (single `Math.sin` call).
- NFR-5 Documentation: README gets a one-line mention of sin only if the
  README lists features (it currently does not), so likely no README change.
- NFR-6 Accessibility: tooltip on the button states the angle unit. No new
  accessibility framework work.
- NFR-7 Repository hygiene: work on `feature/add-sin-function`. No commit or
  push without explicit user authorisation. The PR is created later through the
  GitHub MCP tool.

### Security and privacy requirements

- SEC-1 Input is parsed with `Double.parseDouble` only after the regex check.
  A parse failure must not leave the app in an inconsistent state or throw to the
  Swing event thread.
- SEC-2 No `eval`, script engine, reflection, file, network or process access is
  introduced. No new dependencies, so no new supply-chain exposure.
- SEC-3 No logging of user input and no persistence. No secrets or personal data
  are involved or recorded in notes, code or tests.
- SEC-4 No new theme or config file fields are read. The existing YAML loading
  is untouched.

### Assumptions

- A1. "sin" means the mathematical sine of the displayed number, a unary function
  like `√` and `ln`, in the Scientific mode only.
- A2. Only `sin` is requested. `cos`, `tan`, inverse functions, `pi` and a
  degree/radian toggle are not part of this task unless the user says otherwise.
- A3. The grid slot column 4 / row 4 is the intended place and the 80 px window
  widening already allows it.
- A4. The behaviour of the existing buttons is not changed, including their
  known flaws (F2, F3).
- A5. Standard mode keeps its current look.

### Out of scope

- `cos`, `tan`, `asin`/`acos`/`atan`, hyperbolic functions, `pi`/`e` constants,
  factorial, parentheses or any expression parser.
- A degree/radian mode switch (unless OQ-1 is answered otherwise).
- Fixing F1 (scientific-notation display blocking), F2 (lost pending operation
  for `√`/`ln`) or F3 for existing buttons.
- Keyboard input support (the app has none today).
- Redesigning the layout, changing themes, localisation, new screenshots.
- Build or CI changes beyond what is needed for the tests to run.

### Open questions for the user (with proposed defaults)

| ID | Question | Proposed default |
| --- | --- | --- |
| OQ-1 | Should sin take its angle in radians or degrees? `sin(30)` is -0.9880 in radians but 0.5 in degrees. | Radians, matching `Math.sin`, no mode toggle, with the unit shown in the button tooltip. Degrees or a DEG/RAD toggle button would add UI, state and tests and could be a follow-up. |
| OQ-2 | Where should the button go and what label? | Label `sin`, column 4 / row 4 (under `ln`), Scientific mode only. |
| OQ-3 | How should results be displayed? Raw `double` (for example `0.8414709848078965`, `1.2246467991473532E-16` for sin(pi)) or rounded? | Round to 10 decimals, strip trailing zeros, never scientific notation, so sin(pi) shows `0`. Raw output can block the calculator (F1) and is wider than the display for negatives. Applies to sin only. |
| OQ-4 | Should sin keep a pending operation (`2 + 1 sin =` gives 2.8414709848), or behave exactly like `√`/`ln`, which drop it (`2 + 1 sin =` would give 0.8414709848)? | Keep the pending operation (correct maths). Existing `√`/`ln` stay unchanged. Say so if you prefer strict consistency with `√`/`ln`. |
| OQ-5 | Should sin work when an operator was just pressed and no new number typed (for example `5 + sin`)? | No, ignore it, as `√` and `ln` do. |
| OQ-6 | Is it acceptable to pin the maven-surefire plugin version in `pom.xml` if the tests do not run under the default Maven setup (F5)? | Only if tests are found not to run, and only after asking you. |
| OQ-7 | Do UI-level tests that open a `JFrame` need to run in your environment, or are logic-level unit tests enough? | Logic-level unit tests for the sin helper plus the existing test. UI-level tests added only if they skip safely when headless. |

## Architecture

### Approved inputs

The user approved the Requirements and answered the open questions:

| ID | Decision |
| --- | --- |
| Requirements | Approved. |
| OQ-1 | Radians. No DEG/RAD toggle. The unit is stated in the button tooltip. |
| OQ-2 | Label `sin`, column index 4 / row index 4 (under `ln`), Scientific mode only (default accepted). |
| OQ-3 | Round to 10 decimals HALF_UP, strip trailing zeros, no scientific notation, never `-0` (default accepted). |
| OQ-4 | `sin` KEEPS a pending binary operation (`2 + 1 sin =` gives `2.8414709848`). Existing `√` and `ln` stay unchanged. |
| OQ-5 | `sin` is ignored when `go` is false (default accepted). |
| OQ-6 | Pin surefire in `pom.xml` only if tests are found not to run, and only after asking the user (default accepted). |
| OQ-7 | Logic-level unit tests. UI tests only if they skip safely when headless (default accepted). |
| Git / GitHub | The MCP token has no write permission. The user creates and pushes `feature/add-sin-function` himself. This phase creates no branch, commit or push. |

### Overview and design principles

The change is deliberately small: one new pure helper class, one new button wired
into the existing class, and one new test class. The tricky part is not the maths,
it is (a) keeping the pending operation alive and (b) always producing a display
string the existing regex accepts. Both are solved by making `sin` touch the
smallest possible slice of state.

Principles: minimal change, no new dependencies, no refactor of existing buttons,
no new threads or I/O, the new logic testable without a `JFrame`.

### Components and responsibilities

| Component | Status | Responsibility |
| --- | --- | --- |
| `util/MathUtil` (new, `src/main/java/com/houarizegai/calculator/util/MathUtil.java`) | New | Pure, stateless, headless-safe. Computes sin of a double (radians) and formats a double as a plain decimal string. Knows nothing about Swing, the display or the regex. |
| `ui/CalculatorUI` | Modified | Owns the `sin` button, its visibility, theme and listener. The listener does the guard (regex and `go`), calls `MathUtil.sin`, and writes the display and `addToDisplay`. |
| `CalculatorUI.calculate(double,double,char)` | Unchanged | Binary operations only. `sin` is unary and gets no case here (FR-14). |
| `theme/*`, `ThemeLoader`, `application.yaml` | Unchanged | Themes already expose `textColor` and `operatorBackground`. No new theme field (SEC-4). |
| `pom.xml` | Unchanged (conditional) | Only touched under OQ-6 and only after asking the user. |
| `util/MathUtilTest` (new, under `src/test/java/com/houarizegai/calculator/util/`) | New | Headless unit tests for the helper. A separate class from `CalculatorUITest` because that class builds a `JFrame` in `@BeforeEach` and would fail on a headless machine (F4). |
| `CalculatorUISinTest` (new, optional) | New, optional | Guarded UI-flow tests (see Test strategy). Skipped when headless. |

Why a new `MathUtil` class and not a static method on `CalculatorUI`: the util
package already holds `ColorUtil` (final-style utility with a private constructor
that throws `AssertionError`), so the convention exists. A new class keeps the
helper free of Swing imports and lets its tests live in their own class without a
`JFrame` (F4). `ColorUtil` already uses `Optional`, so the return type matches the
code style.

#### Component diagram

```mermaid
flowchart LR
    User([User]) -->|click sin| BtnSin

    subgraph UI["CalculatorUI (Swing, existing class)"]
        BtnSin["btnSin (new)\ncol 4 / row 4, hidden by default"]
        Screen["inputScreen (JTextField)"]
        State["State: typedValue, selectedOperator,\ngo, addToDisplay"]
        TypeSel["initCalculatorTypeSelector()\nshow / hide scientific buttons"]
        Theme["applyTheme(Theme)\nforeground and background"]
        Calc["calculate(double,double,char)\nunchanged, binary only"]
        Others["btnRoot, btnLog, btnPower and other buttons\nunchanged"]
    end

    subgraph Util["util package"]
        MathUtil["MathUtil (new)\nsin(double): Optional of String\nformatDecimal(double): String"]
        ColorUtil["ColorUtil (existing)"]
    end

    Themes[("application.yaml\nThemeLoader (unchanged)")]

    BtnSin -->|"read text, check regex and go"| Screen
    BtnSin -->|"parsed double"| MathUtil
    MathUtil -->|"formatted string or empty"| BtnSin
    BtnSin -->|"setText(result)"| Screen
    BtnSin -->|"addToDisplay = false only"| State
    TypeSel -->|"setVisible(true/false)"| BtnSin
    Theme -->|"setForeground, setBackground"| BtnSin
    Theme --> ColorUtil
    Themes --> Theme
    State -->|"read by = and operators"| Calc
    Others -.->|"not touched"| State
```

### Interfaces and contracts

#### `MathUtil` (public API)

```java
public final class MathUtil {              // same shape as ColorUtil: private ctor throws AssertionError
    public static Optional<String> sin(double radians);
    public static String formatDecimal(double value);
}
```

| Method | Input | Output | Errors |
| --- | --- | --- | --- |
| `sin(double radians)` | Any double. | `Optional.of(text)` where `text = formatDecimal(Math.sin(radians))`. `Optional.empty()` when `radians` is `NaN` or infinite. | Never throws. |
| `formatDecimal(double value)` | A finite double. | Plain decimal string, see Formatting. | Throws `IllegalArgumentException` for `NaN` or infinite (programming error, the only caller `sin` checks first). |

Constant: `private static final int RESULT_SCALE = 10;`

Postconditions of `sin` when present (these are the invariants the tests assert):

- I-1. The text matches `DOUBLE_OR_NUMBER_REGEX` (`([-]?\d+[.]\d*)|(\d+)|(-\d+)`), so every existing button accepts it (FR-8). The actual outputs are `0`, `1`, `-1`, or a form like `0.8414709848` / `-0.0000000001`.
- I-2. The text never contains `E`, `e`, `NaN` or `Infinity` (FR-7).
- I-3. The text is never `-0` or `-0.0` and never has a trailing `.` or trailing zero after the decimal point (FR-7).
- I-4. At most 10 digits after the decimal point, and the value is in [-1, 1].

Decision: the helper takes a `double`, not the display string. The regex guard and
`Double.parseDouble` stay in `CalculatorUI`, because the regex is a private
constant there and the existing buttons all guard in the UI. This keeps the helper
free of UI knowledge and avoids moving or duplicating the regex in production code.

#### Button contract (`CalculatorUI`)

- New field `private JButton btnSin;` declared after `btnLog`.
- Created in `initButtons` after the `btnLog` block: `createButton("sin", columns[4], rows[4])`. Same font (28 pt Comic Sans), cursor and non-focusable behaviour as every other button, because `createButton` applies them (FR-4).
- Tooltip: `btnSin.setToolTipText("sin (radians)")` (FR-6, NFR-6). This is the same mechanism `createComboBox` uses for its tooltips.
- `btnSin.setVisible(false)` at creation, as for `btnRoot`/`btnPower`/`btnLog`.
- No data contract beyond Swing: no network, files, persistence or config.

### Layout, visibility and theme integration points

| Concern | Where | Change |
| --- | --- | --- |
| Position | `initButtons` | Bounds are x = `columns[4]` = 380, y = `rows[4]` = 400, size 80 x 70, so it spans x 380..460, y 400..470. `btnAdd` ends at x 370 (same row, 10 px gap). `ln` is at row 3 (y 320..390), so there is no vertical overlap. Row 5 is y 480+, free. The Scientific window is 490 px wide (content area about 474 px), and the existing column-4 buttons already end at 460, so the new button is not clipped (FR-3). No existing control moves. |
| Visibility | `initCalculatorTypeSelector` | Add `btnSin.setVisible(false);` to the `"Standard"` case and `btnSin.setVisible(true);` to the `"Scientific"` case, next to the other three (FR-2). The initial state is hidden because the combo starts on `Standard`. |
| Theme foreground | `applyTheme` | Add `btnSin.setForeground(hex2Color(theme.getTextColor()));` in the foreground block next to `btnLog`. |
| Theme background | `applyTheme` | Add `btnSin.setBackground(hex2Color(theme.getOperatorBackground()));` in the background block next to `btnLog`. |
| Null safety | Construction order | `initButtons` runs before `initThemeSelector` (which calls `applyTheme`), so `btnSin` is non-null when themed. `applyTheme` also runs on every theme switch, so the new button follows theme changes. Both themes in `application.yaml` (Light, Dark) are covered by the same two lines. |
| Font | `createButton` | Default 28 pt is kept (FR-4). `pow` was shrunk to 24 pt by the original author, but "sin" is narrower than "pow". If Verification shows the text is truncated ("si..."), fall back to `setFont(... 24)` as `btnPower` does. Recorded as a risk, not a decision. |

### State-handling design (pending operation survives `sin`)

#### The existing model

The calculator is an immediate-execution machine with four fields:

| Field | Meaning |
| --- | --- |
| `typedValue` | The left operand, or the running result. |
| `selectedOperator` | The pending operator (`' '` none, `+ - * / % ^`, `=`, or the markers `'√'`, `'l'`). |
| `go` | True once a number has been typed since the last operator. Operators and `=` only act when `go` is true. |
| `addToDisplay` | True means typing a digit appends to the display. False means the next digit replaces the display. |

A binary operator or `=` does: `typedValue = calculate(typedValue, display, selectedOperator)`, shows it, then sets the new operator. Because a fresh state has operator `' '`, `calculate` hits its `default` branch and returns the second number, which is how the first number gets into `typedValue`.

#### How `√` and `ln` differ (finding F2)

They do `typedValue = f(display); selectedOperator = marker;`. This overwrites both the left operand and the pending operator, so `2 + 9 √ =` gives 3 (the `2 +` is lost).

#### The `sin` design

`sin` writes only two things: `inputScreen` (the text) and `addToDisplay = false`. It does not read or write `typedValue` or `selectedOperator`, and it does not change `go`.

```java
btnSin.addActionListener(event -> {
    if (!Pattern.matches(DOUBLE_OR_NUMBER_REGEX, inputScreen.getText()) || !go)
        return;

    MathUtil.sin(Double.parseDouble(inputScreen.getText())).ifPresent(result -> {
        inputScreen.setText(result);
        addToDisplay = false;
    });
});
```

(Illustrative shape for the planner. The exact code belongs to Implementation.)

Reasoning for each field:

| Field | Behaviour in `sin` | Why |
| --- | --- | --- |
| `typedValue` | Untouched | It holds the left operand of the pending operation (`2` in `2 + 1 sin`). Keeping it is what FR-10 means. |
| `selectedOperator` | Untouched | Keeps `+` (or `*`, `^`, `=`, a stale marker). `calculate` then combines the old left operand with the sin result. With `' '`, `'='`, `'√'`, `'l'` the `default` branch returns the second number, which is the sin result, so the no-pending-operation cases still work. |
| `go` | Untouched (stays true, guaranteed true by the guard) | The next operator or `=` must still be allowed to consume the display. |
| `addToDisplay` | Set to false | Next digit or `.` starts a new number (FR-9). Same as `√`/`ln`. |
| `inputScreen` | Replaced with the formatted result | The only visible effect. |

The guard is the same as `√`/`ln` (regex then `go`), so FR-11 (non-numeric display) and FR-12 (right after an operator) are no-ops with no state change. `MathUtil.sin` returning empty (non-finite parsed value, for example a typed 400-digit number that parses to `Infinity`) is also a no-op, because `ifPresent` writes nothing.

#### Trace: `2 + 1 sin =`

| Step | display | typedValue | selectedOperator | go | addToDisplay |
| --- | --- | --- | --- | --- | --- |
| initial | `0` | 0 | `' '` | true | true |
| press `2` | `2` | 0 | `' '` | true | true |
| press `+` | `2` | 2 | `+` | false | false |
| press `1` | `1` | 2 | `+` | true | true |
| press `sin` | `0.8414709848` | 2 | `+` | true | false |
| press `=` | `2.8414709848` | 2.8414709848 | `=` | true | false |

#### Trace: `1 sin + 1 =` (sin first, then an operator)

| Step | display | typedValue | selectedOperator | go | addToDisplay |
| --- | --- | --- | --- | --- | --- |
| display `1` typed | `1` | 0 | `' '` | true | true |
| press `sin` | `0.8414709848` | 0 | `' '` | true | false |
| press `+` | `0.8414709848` | 0.8414709848 | `+` | false | false |
| press `1` | `1` | 0.8414709848 | `+` | true | true |
| press `=` | `1.8414709848` | 1.8414709848 | `=` | true | false |

Other flows follow from the same rule: `3 * 0 sin =` gives `3 * 0` = `0`; nested `1 sin sin` re-reads the display, which is a valid number, and gives `0.7456241417`; `3 + 4 = sin` reads `7` and gives `0.6569865987` (typedValue stays 7 with operator `=`, and a following `+` or `=` hits the `default` branch so it uses the display); `5 + sin` is ignored because `go` is false.

#### How the existing buttons stay unchanged

- The `sin` listener is a separate lambda. No code is shared with, extracted from, or moved out of the `√`, `ln`, `pow` or operator listeners.
- No change to `calculate`, `C`, `<-`, the digit listeners, or the regex.
- The only edits to existing methods are one added line in each of two `initCalculatorTypeSelector` cases and two added lines in `applyTheme`.

#### Known interactions that are not changed (documented, not fixed)

- `C` still does not reset `go` or `addToDisplay` (F3). After `sin` then `C`, the display is `0`, `typedValue` 0, operator `' '`. `go` stays true (the guard required it) and `addToDisplay` stays false, so the next digit replaces `0`, which is correct. A following `sin` computes `sin(0)`, which gives `0`. This matches FR-13.
- A display in scientific notation produced by `pow` or `ln` still blocks every button including `sin` until `C` (F1). Out of scope.
- `√`/`ln` after a `sin` still drop a pending operation, exactly as before (F2). Out of scope.

### Formatting algorithm (`MathUtil.formatDecimal`)

```
formatDecimal(value):
    if value is NaN or infinite -> throw IllegalArgumentException
    BigDecimal bd = BigDecimal.valueOf(value)          // uses Double.toString(value); -0.0 becomes 0.0 (BigDecimal has no negative zero)
    bd = bd.setScale(10, RoundingMode.HALF_UP)         // round to at most 10 decimals
    bd = bd.stripTrailingZeros()                       // 0.8414709848, or 1, or 0 (JDK 8+ returns BigDecimal.ZERO for zero)
    return bd.toPlainString()                          // never scientific notation
```

Why this shape:

- `BigDecimal.valueOf(double)` (not `new BigDecimal(double)`): it rounds the shortest decimal representation, which is what a user expects (`0.5` stays `0.5`, not `0.5000000000000000277...`). The two only differ on exact ties.
- `-0` is handled by construction. Negative zero and values that round to zero (for example `-1.22e-16`) become a `BigDecimal` of signum 0, which prints as `0`. No sign check or string replace is needed. Verified in a scratch run (JDK 27): `-0.0 -> 0`, `sin(pi) -> 0`, `-1.2e-16 -> 0`.
- `toPlainString()` rather than `toString()`: avoids `1E-10`-style output (I-2). A value like `5e-11` rounds HALF_UP (away from zero on ties) to `0.0000000001`, which is still plain and matches the regex.
- Whole numbers lose the decimal point (`1`, not `1.0`), matching the existing convention (FR-7).
- Rejected: `DecimalFormat` and `String.format("%.10f")` (locale-dependent decimal separator, a comma would break the regex), and `Math.round(x * 1e10) / 1e10` (double error, and `String.valueOf` can still produce scientific notation).

NaN / Infinity: `Math.sin` of a finite double is always finite, so the only way to get a non-finite value is a non-finite input. `sin` returns `Optional.empty()` for those, `formatDecimal` throws for them, and the UI never shows them (FR-11).

JDK note: `BigDecimal.valueOf` relies on `Double.toString`. Before JDK 19 that method sometimes returned a non-shortest digit string. This affects digits far beyond the 10th place and does not change the rounded result for the sample values, but the expected values must be checked on the JDK used in Verification.

#### Values checked during this phase

A scratch program (outside the checkout) applied the algorithm above on JDK 27 (`java -version` reports 27). It reproduced every sample in the Gherkin tables: `0 -> 0`, `1 -> 0.8414709848`, `0.5 -> 0.4794255386`, `pi -> 0`, `pi/2 -> 1`, `-1 -> -0.8414709848`, `-0 -> 0`, `30 -> -0.9880316241`, `100 -> -0.5063656411`, `1000000 -> -0.3499935022`, nested `sin(sin(1)) -> 0.7456241417`, `sin(7) -> 0.6569865987`. It also gave `1e12 -> -0.6112387024` (a plain decimal in [-1, 1]), and the sums the display would show: `2 + 0.8414709848 -> 2.8414709848`, `0.8414709848 + 1 -> 1.8414709848`. These are evidence from this phase, not the Verification run. Verification must still run them on the project's real build.

### Data flow (ASCII)

```
 click "sin"
     |
     v
 text = inputScreen.getText()
     |
     +-- !Pattern.matches(DOUBLE_OR_NUMBER_REGEX, text) ----> return   (no state change)   FR-11
     |
     +-- !go ------------------------------------------------> return   (no state change)   FR-12
     |
     v
 x = Double.parseDouble(text)                  (cannot throw: regex checked; 400 digits -> Infinity, not an exception)
     |
     v
 MathUtil.sin(x)
     |-- x is NaN/Infinity ---------------> Optional.empty ---> nothing happens              FR-11
     |
     v
 y = Math.sin(x)                               (radians, finite, in [-1, 1])
     |
     v
 BigDecimal.valueOf(y).setScale(10, HALF_UP).stripTrailingZeros().toPlainString()
     |
     v
 Optional.of("0.8414709848")
     |
     v
 inputScreen.setText(result);  addToDisplay = false;
     (typedValue, selectedOperator, go: untouched)
     |
     +--> next digit/"."   : replaces display, starts a new number          FR-9
     +--> next operator/"=": calculate(typedValue, display, selectedOperator) -> pending op preserved   FR-10
     +--> "sin"            : guard passes (display is a valid number), nested sin   FR-9
     +--> "C"              : display 0, typedValue 0, operator ' '          FR-13
```

#### Sequence diagram: `2 + 1 sin =`

```mermaid
sequenceDiagram
    actor U as User
    participant B as btnSin / other buttons
    participant UI as CalculatorUI (fields)
    participant S as inputScreen
    participant M as MathUtil

    U->>B: press 2
    B->>S: setText("2") ; go = true
    U->>B: press +
    B->>UI: typedValue = calculate(0, 2, ' ') = 2
    B->>UI: selectedOperator = '+' ; go = false ; addToDisplay = false
    U->>B: press 1
    B->>S: setText("1") ; addToDisplay = true ; go = true
    U->>B: press sin
    B->>S: getText() = "1"
    B->>B: regex matches and go == true
    B->>M: sin(1.0)
    M->>M: Math.sin(1.0) then BigDecimal setScale(10, HALF_UP) stripTrailingZeros toPlainString
    M-->>B: Optional.of("0.8414709848")
    B->>S: setText("0.8414709848")
    B->>UI: addToDisplay = false
    Note over UI: typedValue = 2, selectedOperator = '+', go = true (all unchanged)
    U->>B: press =
    B->>UI: typedValue = calculate(2, 0.8414709848, '+')
    B->>S: setText("2.8414709848")
    B->>UI: selectedOperator = '=' ; addToDisplay = false
```

#### Sequence diagram: ignored presses

```mermaid
sequenceDiagram
    actor U as User
    participant B as btnSin
    participant S as inputScreen
    participant M as MathUtil

    Note over U,M: Case A: display is "Infinity", "NaN" or "1.0E30"
    U->>B: press sin
    B->>S: getText()
    B->>B: regex does not match, return
    Note over S: display and all state unchanged

    Note over U,M: Case B: "5 +" then sin (go == false)
    U->>B: press sin
    B->>B: regex matches but go == false, return

    Note over U,M: Case C: typed 400-digit number
    U->>B: press sin
    B->>M: sin(Infinity)
    M-->>B: Optional.empty()
    Note over S: display and all state unchanged
```

### Technology choices and justification

| Choice | Justification |
| --- | --- |
| Java 11 / Swing / Maven, as is | Required by NFR-1. No new dependency, no new plugin, no change to `pom.xml` (SEC-2). |
| `java.lang.Math.sin` | JDK-provided, accurate to within 1 ulp, defined for every finite double, no extra unit conversion for radians (FR-6). |
| `java.math.BigDecimal` + `RoundingMode.HALF_UP` | Exact decimal rounding with locale-independent, plain-string output. It solves F1, `-0` and scientific notation without regexes. Part of the JDK. |
| `java.util.Optional<String>` return | Expresses "no result" without exceptions or sentinel strings. The util package already uses `Optional` (`ColorUtil`). |
| A new class in the existing `util` package | Follows the existing convention (`ColorUtil`), testable without Swing. |
| JUnit 5 `@ParameterizedTest` / `@CsvSource` | Already in use. `junit-jupiter-params` brings `junit-jupiter-api`, so `Assertions` and `Assumptions` are available with no new dependency. |

### Alternatives considered

| Option | Verdict and trade-off |
| --- | --- |
| A. Copy the `√`/`ln` pattern (overwrite `typedValue`, set a marker operator) | Rejected by OQ-4 and F2: loses `2 +`. Simple but wrong maths. |
| B. Display-only update (chosen) | Smallest state touch. Pending operation survives naturally because the existing `=`/operator code reads the display. No change to `calculate`. |
| C. Add `case 's'` to `calculate(first, second, op)` | Rejected: sin is unary, it would ignore one argument and force a fake operator state. Violates FR-14. |
| D. Static helper on `CalculatorUI` | Works headless (static call needs no instance), but couples the helper to a Swing class and invites putting the test in `CalculatorUITest`, whose `@BeforeEach` creates a `JFrame` (F4). Rejected in favour of `util/MathUtil`. |
| E. Helper takes the display `String` and owns the regex | Rejected: the regex is private in `CalculatorUI`. Moving or duplicating it widens the change. |
| F. Helper returns `double` and the UI formats | Rejected: the formatting is the part that needs unit tests (FR-7, F1). It belongs in the pure class. |
| G. Reuse the old inline formatting regex (`String.valueOf(double)` / `(int)` cast) | Rejected: gives `1.2246467991473532E-16`, `-0.0` and blocks the calculator (F1). |
| H. `DecimalFormat` / `String.format` | Rejected: locale-dependent separator, breaks the regex on some machines. |
| I. DEG/RAD toggle or a degrees helper | Rejected by OQ-1. More UI, state and tests. Possible follow-up. |
| J. Extract a shared unary-function helper and migrate `√`/`ln` | Rejected: out of scope (NFR-2, A4), risks changing existing behaviour. |
| K. A generic "function registry" for future `cos`/`tan` | Rejected as over-engineering for one function (A2). `MathUtil` can gain `cos` and `tan` later without a redesign. |

### Error handling

| Situation | Handling |
| --- | --- |
| Display not a plain number, or `go` false | Silent return before any state read or write. |
| `Double.parseDouble` | Runs only after the regex check, so it cannot throw `NumberFormatException`. A huge digit string yields `Infinity`, not an exception. |
| Non-finite input to `MathUtil.sin` | `Optional.empty()`, the UI ignores it. |
| Non-finite input to `formatDecimal` | `IllegalArgumentException`. Unreachable from the UI. It exists so a future caller cannot silently print `NaN`. |
| Any exception on the Swing event thread | None expected. No `try/catch` is added, to avoid hiding bugs. No logging of input (SEC-3). |
| Large angle (for example 1e12) | `Math.sin` is defined and finite. Result is a valid decimal. Precision limits come from the double input (documented, not fixed). |

### Security and privacy

No eval, reflection, file, network or process access, no new dependency, no
logging, no persistence, no new config fields. User input reaches `Double.parseDouble`
only through the existing regex. Test data contains only public mathematical constants.

### Risks and mitigations

| ID | Risk | Mitigation |
| --- | --- | --- |
| R-1 | The label `sin` is clipped at the default 28 pt font. | Visual check in Verification. Fallback is the 24 pt font used by `pow`. |
| R-2 | The sum shown by `=` (`2 + 0.8414709848`) is rendered by `String.valueOf(double)` and could in principle show a trailing binary artefact for some inputs. | Checked for the two acceptance sums on JDK 27 (`2.8414709848`, `1.8414709848`). Verification must confirm on the build JDK. Changing the existing `=` formatting is out of scope. |
| R-3 | `CalculatorUITest` creates a `JFrame` and fails on a headless machine (F4). | Pre-existing. The new `MathUtilTest` is independent of it, so sin logic is verified even where `CalculatorUITest` fails. Verification reports the two results separately. |
| R-4 | Surefire may not run JUnit 5 tests (F5). | Maven 3.9.x ships a recent default surefire, so this is probably fine, but this was not run in this phase. Verification checks that "Tests run" is greater than 0 and includes the new class. Pin only after asking the user (OQ-6). |
| R-5 | Pre-JDK 19 `Double.toString` differences. | Does not affect 10-decimal results for the samples. Re-verify expected values on the build JDK. |
| R-6 | Someone later "fixes" `sin` to match `√`/`ln` and loses the pending operation. | A named unit-level check for the contract is in the optional UI test, and a short comment in the listener explains why `typedValue`/`selectedOperator` are intentionally not touched. |
| R-7 | Inconsistency users may notice: `2 + 9 √ =` gives 3 but `2 + 1 sin =` keeps the `2`. | Accepted by the user (OQ-4). Documented as F2 and out of scope. |
| R-8 | The theme fields could be null for a theme missing a value. | Same as every other button (`hex2Color` returns null for null). No new exposure. |

### Files to change or add

| File | Action | Summary |
| --- | --- | --- |
| `src/main/java/com/houarizegai/calculator/util/MathUtil.java` | Add | `sin` and `formatDecimal` as described. Private constructor throwing `AssertionError`, like `ColorUtil`. |
| `src/main/java/com/houarizegai/calculator/ui/CalculatorUI.java` | Modify | Import `MathUtil`. Add `btnSin` field. Create it, set the tooltip and hide it, add the listener (after the `btnLog` block). Two lines in `initCalculatorTypeSelector`. Two lines in `applyTheme`. About 20 added lines, nothing removed. |
| `src/test/java/com/houarizegai/calculator/util/MathUtilTest.java` | Add | Headless unit tests (below). |
| `src/test/java/com/houarizegai/calculator/CalculatorUISinTest.java` | Add (optional) | Guarded UI flow tests (below). |
| `pom.xml` | No change by default | Surefire pin only after Verification shows tests do not run and the user agrees. |
| `README.md` | No change | It lists no features (NFR-5). |
| `application.yaml`, theme classes, `App.java` | No change | |

### Test strategy

#### Tier 1: `MathUtilTest` (required, headless, JUnit 5)

| Test | Data | Requirement |
| --- | --- | --- |
| `sin` reference values, parameterized with `@CsvSource` | `0 -> 0`, `1 -> 0.8414709848`, `0.5 -> 0.4794255386`, `-1 -> -0.8414709848`, `30 -> -0.9880316241`, `100 -> -0.5063656411`, `1000000 -> -0.3499935022`, `7 -> 0.6569865987`, nested input `0.8414709848 -> 0.7456241417` | FR-5, FR-6 (30 shows radians, not 0.5), FR-9 |
| Pi and pi/2 rounding | `Math.PI -> 0`, `Math.PI / 2 -> 1`, `-Math.PI -> 0` | FR-7 |
| Negative zero | `-0.0 -> 0`, and a tiny negative like `-1.2246467991473532E-16 -> 0` | FR-7 (no `-0`) |
| Large angles | `1e12`, `1e15`, `Double.MAX_VALUE`: result present, matches the plain-number regex, no `E`, within [-1, 1], at most 10 decimals | FR-7, edge cases |
| Output invariants, over a sweep (for example 200 values from -50 to 50 plus special values) | Regex `([-]?\d+[.]\d*)|(\d+)|(-\d+)` (copied into the test) matches, no `E`, not `-0`, no trailing `.` or `0` after the point | FR-8, I-1 to I-4 |
| Non-finite input | `NaN`, `+Infinity`, `-Infinity` -> `Optional.empty()`, no exception | FR-11 |
| `formatDecimal` | `0.5 -> 0.5`, `1.0 -> 1`, `-0.0 -> 0`, `5e-11 -> 0.0000000001`, `4e-11 -> 0`, `1e-16 -> 0`, `NaN`/`Infinity` -> `IllegalArgumentException` | FR-7 |

The expected values come from the scratch run listed above, and the Verification
phase re-checks them against the build JDK.

#### Tier 2: `CalculatorUISinTest` (optional, guarded)

Satisfies OQ-7: UI tests only if they skip safely when headless. Use
`Assumptions.assumeFalse(GraphicsEnvironment.isHeadless())` in `@BeforeEach`, build `new CalculatorUI()`, reach the private fields (`btnSin`, `inputScreen`, digit/operator buttons, `comboCalculatorType`) through reflection, and drive them with `JButton.doClick()` (it works on the button model regardless of visibility). Dispose the created frame in `@AfterEach` through `Window.getWindows()`, since the class exposes no accessor. These cover the flows that the helper test cannot:

| Scenario | Requirement |
| --- | --- |
| `2 + 1 sin =` gives `2.8414709848`; `1 sin + 1 =` gives `1.8414709848`; `3 * 0 sin =` gives `0` | FR-10 |
| Nested `1 sin sin` gives `0.7456241417`; typing after sin starts a new number; `3 + 4 = sin` gives `0.6569865987` | FR-9 |
| `5 + sin` leaves display `5` and the pending operation. Display set to `Infinity` (via `1 / 0 =`) then sin leaves it unchanged, then `C` gives `0` | FR-11, FR-12, FR-13 |
| `9 √` still gives `3`; `2 + 9 √ =` still gives `3` (guards the unchanged behaviour) | FR-14 |
| Visibility toggles with Standard/Scientific; bounds do not intersect another visible component and lie within the content pane | FR-2, FR-3 |
| Foreground and background of `btnSin` equal the theme text colour and operator background for each theme (select in `comboTheme`) | FR-4 |
| Tooltip text contains `radians` | FR-6 |

If the reflection-based test turns out to be fragile, drop Tier 2 and cover these
rows in Verification as a documented manual checklist (run the app, press the
sequences, record results). Tier 2 is a "Should", Tier 1 is a "Must" (NFR-3).

#### Existing tests

`CalculatorUITest` stays unchanged and must still pass (FR-14). It needs a display.
On a headless machine it fails with `HeadlessException` before and after this
change (F4). Verification reports this separately from the sin tests.

#### Commands for Verification (to be run later, not run in this phase)

`mvn test` from the checkout root, then check the surefire summary line shows
`Tests run` greater than 0 and lists `MathUtilTest`. Record the exact command, the
JDK, the Maven version and the output.

### Requirements traceability

| Requirement | Architecture element |
| --- | --- |
| FR-1, FR-2 | `btnSin`, `initCalculatorTypeSelector` lines |
| FR-3 | Bounds x 380, y 400 via `columns[4]`/`rows[4]` |
| FR-4 | `createButton`, two `applyTheme` lines |
| FR-5, FR-6 | Listener, `Math.sin`, tooltip |
| FR-7, FR-8 | `MathUtil.formatDecimal` and invariants I-1 to I-4 |
| FR-9, FR-10 | State design: only `inputScreen` and `addToDisplay` are written |
| FR-11, FR-12 | Guard (regex and `go`) plus `Optional.empty` |
| FR-13 | No new state. `C` unchanged |
| FR-14 | No change to `calculate` or other listeners |
| FR-15 | `MathUtil` public static methods, no Swing |
| NFR-1 to NFR-7, SEC-1 to SEC-4 | Sections "Technology choices", "Error handling", "Security and privacy", "Files to change" |

### Summary

New pure `MathUtil` (`sin` returning `Optional<String>`, `formatDecimal` via
BigDecimal HALF_UP, strip zeros, plain string). `CalculatorUI` gets `btnSin`
(col 4 / row 4, tooltip "sin (radians)", hidden until Scientific, themed with text
colour and operator background). The listener guards like `√`/`ln`, then writes only
the display and `addToDisplay = false`, leaving `typedValue`, `selectedOperator` and
`go` alone, which keeps the pending operation. No `pom.xml` or dependency change.

## Design Review

### Scope, method and verdict

Reviewed the approved Requirements and Architecture against the real source at
SHA `2a459a169330e06d93548a7520e9dc6a2c93d1b1` (`CalculatorUI.java`, `ColorUtil.java`,
`ThemeLoader.java`, `ThemeList.java`, `CalculatorUITest.java`, `pom.xml`,
`application.yaml`, `README.md`). User decisions applied: radians, `sin` keeps the
pending operation, name `MathUtil`, the guarded UI test `CalculatorUISinTest` is
included, logic tests in `MathUtilTest`.

Evidence method: a throw-away copy of the checkout was made in an OS temp dir
(outside the checkout, since deleted). The architecture was applied to that copy
(MathUtil, button, listener, visibility, theme lines) together with a reflection
probe test. Nothing was written to the real checkout except this section
(`git status` shows only `userstory.md` untracked). Nothing was created under
`.sdlc/artifacts/`. Environment: JDK 27, Maven 3.9.9, surefire 3.2.5 (resolved by
default).

**Verdict: APPROVED WITH CONDITIONS.** The design is sound, minimal and safe. One
requirement claim (FR-8) is not fully achievable inside the approved scope (DR-1),
and that needs a user decision plus a wording change before planning. Conditions
are listed at the end (C-1 to C-9). No blocker.

### Findings

| ID | Severity | Finding | Evidence | Recommendation |
| --- | --- | --- | --- | --- |
| DR-1 | major | FR-8 and invariant I-1 say a sin result "can be used with any operator or `=`". That is false when the rounded result is non-zero and below 0.001 in magnitude. `sin` itself shows a valid plain string (for example `0.00001`), but `+ - * / % ^` and `=` recompute `typedValue` and re-render it with `String.valueOf(double)`, which switches to scientific notation below 1e-3 (`0.0009` prints `9.0E-4`). The new display fails `DOUBLE_OR_NUMBER_REGEX`, so every button, `sin` included, is dead until `C`. Typical trigger: the user types an approximate pi such as `3.14159` (sin gives `0.0000026536`) and presses `+` or `=`. Root cause is the pre-existing F1 in the shared re-render code (typing `0.00001` then `=` does the same without sin). Sin makes it easy to reach. | `CalculatorUI.java` line 19 (regex) and the re-render blocks at lines 178-183, 195-200, 260-265, 325-330, 391-396, 439-444. Probe on the patched temp copy: `0.00001`, `sin` shows `0.00001`, `=` shows `1.0E-5`, then `sin` does nothing. `3.14159`, `sin` shows `0.0000026536`, `+` shows `2.6536E-6`. Rounded non-zero results below 1e-3 are rare in a uniform sweep (63 of 100000 for `sin(k*0.001)`) but are exactly the "sin of pi" case. | Needs a user decision (question Q1). Default (Option A, in scope): keep code as designed, amend FR-8 and I-1 to "the text `sin` writes is always regex-valid, and nested `sin` always works; a following binary operator or `=` can still hit the existing F1 when the result is non-zero and below 0.001", and record it as a known limitation in Verification. Option B (scope change, needs approval): fix F1 once for all buttons, which contradicts A4 and FR-14 and touches six listeners, so not recommended in this task. Do not hide it by making `sin` return `0` for small values, that is wrong maths. |
| DR-2 | minor | R-2 is understated. After `sin`, an operator or `=` combines the 10-decimal result with `typedValue` in binary doubles, so the shown sum can carry a binary artefact (the existing `0.1+0.2` effect). The display is 350 px wide with 2 px insets. | Probe: 531 of 8200 sampled sums `int + sin(x)` had more than 10 decimals, for example `-20 + -0.8166983147 = -20.816698314699998`. Text widths at 33 pt: `0.30000000000000004` is 368 px, `-0.9414709848000001` is 350 px, against 346 px usable; `-0.5063656411` is 230 px and `2.8414709848` is 223 px. | No code change (existing `=` formatting is out of scope). Verification uses the listed acceptance sums and records the limitation. Do not assert artefact-prone sums as expected values in tests. |
| DR-3 | info | R-1 (label clipped at 28 pt) is resolved for this environment. | Probe on Windows with Comic Sans MS: `sin` text width 36 px, button preferred size 70x50 with insets 17 left and right, button is 80x70. `pow` needs 49 px plus insets and does not fit at 28 pt, which is why the author shrank it. | Keep the default 28 pt. No font override. On machines without Comic Sans the fallback font may differ slightly, still accepted. Manual visual check stays in Verification. |
| DR-4 | info | Layout claims verified. | `columns[4]` = 380 and `rows[4]` = 400 (lines 69-70). Probe: bounds `x=380,y=400,w=80,h=70`; Scientific content pane 474x561, window 490x600; no visible component intersects the new bounds. `btnAdd` ends at x=370, `btnEqual` spans 200 to 370 on row 5. | None. |
| DR-5 | info | Wiring claims verified, including initialisation order. | `initButtons` (line 73) and `initCalculatorTypeSelector` (line 74) run before `initThemeSelector` (line 76) which calls `applyTheme`, so `btnSin` is non-null when themed and when the combo listener fires. Probe: hidden in Standard, visible in Scientific; foreground and background equal `textColor` and `operatorBackground` for Light (0,0,0 / 247,249,252) and Dark (255,255,255 / 45,51,61), same as `btnRoot`; tooltip `sin (radians)`. | None. |
| DR-6 | info | State design verified by running it. | `2 + 1 sin =` gave `2.8414709848`; `1 sin + 1 =` gave `1.8414709848`; `2 + 9 √ =` gave `3` (F2 unchanged); `5 +` then `sin` leaves state alone (no write path before the guard). `Double.parseDouble` of 400 nines returns `Infinity`, so `MathUtil.sin` returns empty and the press is a no-op. `sin(1e12)` = `-0.6112387024`, `sin(1e22)` = `-0.8522008498`, `sin(Double.MAX_VALUE)` = `0.0049619548`. `formatDecimal(5e-11)` = `0.0000000001` and `-5e-11` = `-0.0000000001`. | None. |
| DR-7 | info | F5 and R-4 are resolved here, with a caveat. Maven 3.9.9 resolves surefire 3.2.5, which runs JUnit 5 (6 `CalculatorUITest` cases ran). `junit-jupiter-params` pulls only `junit-jupiter-api`; surefire adds the engine itself, so the first run needs repository access. An older Maven (3.8.x defaults to surefire 2.12.4) would run zero tests while reporting success. | `mvn -B test` run on the temp copy: `Tests run: 8, Failures: 0, Errors: 0` (6 existing plus 2 probe tests), `BUILD SUCCESS`. Dependency tree: junit-jupiter-params 5.9.2, jackson-dataformat-yaml 2.14.2. | Do not pin surefire (OQ-6 not triggered). Verification must show `MathUtilTest` in the surefire output with `Tests run` greater than 0, and record the Maven and surefire versions. |
| DR-8 | minor | F4 confirmed, and it affects how the build result is read. With `-Djava.awt.headless=true`, all 6 `CalculatorUITest` cases error with `HeadlessException` in `setUp` (line 16) and the build fails. On a desktop session they pass. | Run on the temp copy, both modes. | Headless CI will always show a red `mvn test` caused by the existing test, not by this change. Verification reports `-Dtest=MathUtilTest` separately from the full run. Tier 2 must skip, not fail, in headless mode. |
| DR-9 | minor | The guarded UI test (Tier 2) is realistic, with constraints. Reflection works on the private fields (classpath app, no `module-info`), `doClick()` drives the listeners without the button being visible, and a 25-click scripted session including frame creation took 95 ms. Traps found or reasoned: (a) `doClick()` sleeps 68 ms per click, use `doClick(0)`; (b) `Window.getWindows()` is an indirect way to find the frame, the private `window` field is reachable by the same reflection; (c) `@AfterEach` still runs after an `Assumptions` abort in `@BeforeEach`, so it must be null-safe; (d) the frame has `EXIT_ON_CLOSE`: call `dispose()` only, never dispatch a `WINDOW_CLOSING` event, or `System.exit` kills the surefire fork; (e) `ThemeLoader` reads `src/main/resources/application.yaml` relative to the working directory (`ThemeLoader.java` line 23) and returns an empty map on failure, so theme tests need the project root as working directory (true under surefire) and should skip if `comboTheme` has no items; (f) `getThemesAsMap` uses `Collectors.toMap` (HashMap), so tests must select each theme explicitly and not assume the first one is applied; (g) frames are built on the test thread, not the EDT, which is acceptable for a test of this size but should be noted in a comment. | Probe test on the temp copy. `ThemeList.java` line 20. `CalculatorUI.java` line 80 (`EXIT_ON_CLOSE`). | Keep Tier 2 as approved, with the constraints above (C-3). Keep the manual-checklist fallback if reflection proves fragile. |
| DR-10 | minor | Test-strategy gaps. (1) No test row covers backspace after a sin result (FR-13), nor the DR-1 limitation. (2) Exact expected values for very large angles depend on `Math.sin` accuracy (1 ulp allowed) and on `Double.toString` before JDK 19; exact assertions are safe for moderate arguments, huge ones only through invariants. (3) The Gherkin sample for 1e12 is only "a plain number in [-1,1]", which is correctly an invariant test. (4) The build compiles with `maven.compiler.source/target` 11 and no `--release`, so on JDK 27 a Java 12+ API would compile but fail on a real Java 11 runtime. | `pom.xml` lines 12-13. The scratch run in Architecture used JDK 27 only. | Add the rows in C-4 and C-6, restrict to Java 11 APIs (C-2). |
| DR-11 | minor | Requirement wording to tighten. SEC-2 says "no reflection"; the approved Tier 2 test uses reflection. It is test-scope only, but a literal reading would flag it in peer review. Also FR-8 (see DR-1). Also NFR-3 "UI tests skipped when headless or avoided" is satisfied by Tier 2 only if the skip is via `Assumptions`. | Requirements lines 262-272. | Clarify SEC-2 to "no reflection in production code". Amend FR-8 per DR-1. |
| DR-12 | info | Pre-existing, outside scope, noted for the record. Backspace on a negative result can reach `-`, which fails the regex and blocks until `C` (probe: `sin(30)` then backspace 11 times gave `-0`, one more gives `-`). `sin` makes negative results common, so users meet this sooner. `C` does not reset `go` or `addToDisplay` (F3). `snakeyaml` 1.33 and Jackson 2.14.2 are older releases, loaded only from the bundled YAML, and are untouched. | `CalculatorUI.java` lines 159-171 and 153-157; dependency tree. | No change. Optional follow-up issues: F1/F2/F3, backspace on negatives, dependency upgrade. |
| DR-13 | info | `formatDecimal` is public and throws `IllegalArgumentException` for non-finite input. This is acceptable (FR-15 allows public or package-visible), and the only caller guards. A hidden `btnSin` cannot be reached by users in Standard mode (buttons are non-focusable and the app has no keyboard handling). | `createButton` line 525. | Keep as designed. Optionally package-private `formatDecimal` to shrink the API. Planner's choice. |

### Threat and abuse review (STRIDE)

| Threat | Assessment |
| --- | --- |
| Spoofing | No identities, sessions or remote parties. Not applicable. |
| Tampering | New code reads no files or config. The existing `application.yaml` is read from a working-directory-relative path (pre-existing, DR-12) and is untouched. User input can only come from the on-screen buttons, because the display is non-editable. |
| Repudiation | No audit need, no logging added (SEC-3). |
| Information disclosure | No logging, persistence, network, secrets or personal data. Test data are public constants. This section and the notes contain no secrets. |
| Denial of service | Input is regex-checked before `Double.parseDouble`. A 200000-digit string matches the regex in 13 ms (no catastrophic backtracking), and a 400-digit number parses to `Infinity`, which `MathUtil.sin` turns into a no-op. Per press cost is one `Math.sin` plus a few `BigDecimal` operations. Exceptions: none reachable. `NumberFormatException` is impossible for strings accepted by the regex (including `5.` and `-0`). |
| Elevation of privilege | No process, script engine, `eval`, deserialisation or new dependency. Reflection exists only in the optional test and uses `setAccessible` on the project's own class. |
| Injection | No interpreter or sink. `inputScreen.setText` is a plain Swing text field. |

SPOF, scalability and latency do not apply to a single-user, single-process desktop
app. NFR-4 is met: the whole 25-click probe session took 95 ms including window
creation. No shared state is added and no threads are started, so repeated rapid
clicks run serially on the event thread and cannot corrupt state.

### Resilience review (state and interplay)

| Scenario | Result |
| --- | --- |
| `sin` then `=` with no pending operation | `calculate` takes the `default` branch and returns the display value. Display unchanged. |
| `sin` then an operator, then digits, then `=` | Verified: `1 sin + 1 =` gives `1.8414709848`. |
| `sin` with a pending operator | Verified: `2 + 1 sin =` gives `2.8414709848`. `typedValue`, `selectedOperator` and `go` are never written. |
| Repeated `sin` presses | Each press re-reads a regex-valid display. Never invalid, no state growth. |
| Digit or `.` after `sin` | `addToDisplay = false`, so the display is replaced. The sin result is discarded as designed (`2 + 1 sin 5 =` gives 7). |
| `C` after `sin` | Display `0`, operator `' '`, `typedValue` 0. `go` and `addToDisplay` are left as before (F3), which is harmless here. |
| Backspace after `sin` | Edits the text as after any result (FR-13). The `-` dead end is pre-existing (DR-12). |
| Mode switch with a sin result shown | Only window size and button visibility change. The display and state persist. |
| `sin` after `Infinity`, `NaN`, `1.0E30` | Regex fails, silent return, no state change. |
| Tiny non-zero result then operator or `=` | Fails: see DR-1. |

### Requirement traceability check

| Requirement | Covered by | Gap |
| --- | --- | --- |
| FR-1, FR-2, FR-3, FR-4, FR-6 | Architecture wiring plus Tier 2 (or manual checklist) | Only Tier 2 or manual checks verify these. Verified by probe in this review (DR-3 to DR-5). |
| FR-5, FR-7, FR-9, FR-11, FR-15 | Tier 1 `MathUtilTest` | None. |
| FR-8 | Invariants I-1 to I-4 | Overstated, see DR-1. |
| FR-10, FR-12 | Tier 2 | Verified by probe. If Tier 2 is dropped, the manual checklist must carry them. |
| FR-13 | Tier 2 (`C`) | Backspace not covered, see DR-10. |
| FR-14 | Tier 2 plus unchanged `CalculatorUITest` | Fine, as long as no other listener changes. |
| NFR-1 | No `pom.xml` change | Java 11 API restriction needs an explicit rule (C-2). |
| NFR-2 | Short listener, no refactor | Fine. |
| NFR-3 | Tier 1 and Tier 2 | Fine with C-3 and C-4. |
| NFR-4 | Single `Math.sin` | Met, no test needed. |
| NFR-5, NFR-6, NFR-7 | No README change, tooltip, branch discipline | README confirmed to list no features. |
| SEC-1 to SEC-4 | Guard before parse, no new I/O | SEC-2 wording, see DR-11. |

### Proposed architecture and requirement amendments (not applied)

These change approved text, so they wait for approval in the main conversation.

1. PA-1 (DR-1): reword FR-8 and I-1 as described in the DR-1 recommendation, and
   add a "Known limitation" bullet to Edge cases.
2. PA-2 (DR-9): add the Tier 2 constraints in C-3 to the Test strategy section.
3. PA-3 (DR-10): add Tier 1 rows for tiny results and a Tier 2 or manual row for
   backspace after `sin`.
4. PA-4 (DR-11): reword SEC-2 to "no reflection in production code".
5. PA-5 (DR-3): close R-1 as "verified, no font change".

### Conditions for planner and builder

- C-1. Obtain the user decision on DR-1 (Q1) before the plan is final. Until then,
  plan on Option A (code as designed, wording amended, limitation recorded).
- C-2. Use Java 11 APIs only in `MathUtil` and the tests (for example no
  `Math.clamp`, `Stream.toList()`, records, text blocks or switch expressions).
  `Optional.orElseThrow()` and `String.repeat` are fine. If a JDK 11 is available,
  run Verification on it too, otherwise state that only JDK 27 was used.
- C-3. Tier 2 rules: skip with `Assumptions.assumeFalse(GraphicsEnvironment.isHeadless())`;
  null-safe `@AfterEach` that calls `dispose()` on the frame obtained from the
  private `window` field, never a close event; use `doClick(0)`; select each
  theme explicitly and skip theme assertions if the theme combo is empty; do not
  assert the broken F1 or F2 behaviour as a requirement; a short comment that the
  frame is built off the EDT.
- C-4. Tier 1 additions: `sin(1e-5)` gives `0.00001` and `sin(3.14159)` gives
  `0.0000026536` (plain and regex-valid), `sin(Double.MIN_VALUE)` gives `0`.
  Exact values only for moderate arguments (up to 1e6); invariants only for 1e12
  and above. Use literals or `@MethodSource` for `Math.PI` cases, because
  `@CsvSource` cannot evaluate expressions.
- C-5. Verification: run `mvn test` and `mvn test -Dtest=MathUtilTest`, record JDK,
  Maven and surefire versions, show `MathUtilTest` in the output, and report
  `CalculatorUITest` separately (headless failure is pre-existing, DR-8). No
  `pom.xml` change.
- C-6. Add Tier 2 or manual rows: backspace after a sin result (no exception, text
  edited), and a manual check of the DR-1 limitation so it is recorded rather
  than discovered later.
- C-7. Touch no other listener and do not "fix" F1, F2 or F3. Keep the short comment
  in the `sin` listener explaining why `typedValue`, `selectedOperator` and `go`
  are intentionally not written (R-6).
- C-8. Keep `calculate` unchanged. Edit existing methods only at the four
  approved places (two `initCalculatorTypeSelector` lines, two `applyTheme` lines)
  plus the import, field and button block.
- C-9. No commit, push or branch creation by any agent. No files under
  `.sdlc/artifacts/`. The user creates and pushes `feature/add-sin-function`.

### Open questions for the user

- Q1 (DR-1): For results below 0.001 in magnitude, a following `+ - * / % ^` or `=`
  blocks the calculator until `C` (existing bug F1, also reachable without sin).
  Accept as a documented limitation (recommended, Option A), or widen the task to
  fix F1 for all buttons (Option B)?
- Q2 (C-2): Is a Java 11 runtime available for an extra verification run, or is
  JDK 27 the only one?

## Implementation Plan

### Inputs, decisions and conventions

Plan for repository `epambenny/Calculator`, ref `master`, SHA
`2a459a169330e06d93548a7520e9dc6a2c93d1b1`, feature branch
`feature/add-sin-function` (created and pushed by the user, never by an agent).
All paths are relative to the checkout root
`C:\Users\bennyjose_br\OneDrive - EPAM\Documents\CAPSTONE\claude-sdlc\Calculator`.
All commands are run from that root. `P` is the package path
`src/main/java/com/houarizegai/calculator` and `T` is
`src/test/java/com/houarizegai/calculator`.

User decisions applied (all approved in the main conversation):

| Decision | Effect on this plan |
| --- | --- |
| Requirements, Architecture, Design Review approved with C-1..C-9 and PA-1..PA-5 | Conditions are mapped to tasks below. |
| DR-1 / Q1 = Option A | Accept and document the F1 limitation. No fix of F1 for any button. FR-8 and I-1 reworded (PA-1), SEC-2 reworded (PA-4), R-1 closed (PA-5). The limitation is a manual-checklist row and a Verification note, not an assertion. |
| Tier 2 `CalculatorUISinTest` is included | Task T-5 (P1, guarded, with the manual checklist as fallback). |
| No `pom.xml` change | Surefire 3.2.5 was resolved by default (DR-7). OQ-6 is not triggered. |
| Java 11 APIs only (C-2) | Applies to `MathUtil`, both test classes. No records, text blocks, switch expressions, `Stream.toList()`, `Math.clamp`. `String.repeat`, `Optional.orElseThrow()` are fine. |
| Only JDK 27 is known to be available (Q2 open) | Verification states "JDK 27 only" unless the user supplies a Java 11 runtime. Because `pom.xml` sets source/target 11 without `--release 11`, accidental Java 12+ API use would compile on JDK 27, so code review of imports and API calls is the guard (T-7 step 5). |

Rules for every task: edit only the files listed for that task, touch no other
listener (C-7), keep `calculate` unchanged (C-8), no commit, push, branch change
or `git add` (C-9), nothing under `.sdlc/artifacts/`, no secrets or user data in
code, tests or notes (SEC-3). Follow the existing style (4-space indent,
`btnXxx` names, `createButton`, lambdas).

### Task dependency graph

```
T-0 (pre-flight) --> T-1 (MathUtil) --+--> T-2 (MathUtilTest) --------------+
                                      |                                     |
                                      +--> T-3 (CalculatorUI: button+listener) --> T-4 (visibility + theme lines)
                                                                                      |
                                                                                      +--> T-5 (CalculatorUISinTest, P1)
T-2, T-4, T-5 --> T-6 (record PA-1..PA-5 in Implementation summary) --> T-7 (full self-check, scope check)
T-7 --> hand-off to review / verify phases (T-8 manual checklist, P1, run by test-verifier or the user)
T-9 (follow-up issue candidates, P2) has no code dependency; recorded with T-6.
```

### Tasks

Each task lists: ID, priority, owner, depends on, files, exact changes,
traceability, and a definition of done (DoD) with test expectations and the exact
commands.

#### T-0 Pre-flight and baseline (P0)

- Owner: code-builder (main conversation confirms the branch with the user).
- Depends on: none (user has created and checked out `feature/add-sin-function`).
- Files: none edited.
- Steps:
  1. `git rev-parse --abbrev-ref HEAD` shows `feature/add-sin-function`. If it still shows `master`, STOP and ask the main conversation (do not create or switch branches).
  2. `git status --short` shows only `?? userstory.md` (and nothing else). `git rev-parse HEAD` equals `2a459a169330e06d93548a7520e9dc6a2c93d1b1` (or the user explains a newer base).
  3. Record `java -version`, `mvn -B -version` (Maven version plus its Java).
  4. Baseline: `mvn -B test`. Record the surefire summary. Expected on a desktop session: `Tests run: 6, Failures: 0, Errors: 0` for `CalculatorUITest`. If the machine is headless the 6 tests error with `HeadlessException` (F4, pre-existing): record it and continue, do not fix it.
- Traceability: C-5, C-9, NFR-7, DR-7, DR-8.
- DoD: branch, SHA, tool versions and the baseline result are written in the Implementation summary. No file changed (`git status --short` unchanged).

#### T-1 Add `MathUtil` (P0)

- Owner: code-builder. Depends on: T-0.
- File: `P/util/MathUtil.java` (new, package `com.houarizegai.calculator.util`).
- Exact content to implement (shape, not final text):
  - `public final class MathUtil` with a private constructor `throw new AssertionError();` mirroring `ColorUtil` (read `ColorUtil.java` first and copy its convention and Javadoc style).
  - `private static final int RESULT_SCALE = 10;`
  - `public static Optional<String> sin(double radians)`: if `Double.isNaN(radians) || Double.isInfinite(radians)` return `Optional.empty()`; else `Optional.of(formatDecimal(Math.sin(radians)))`. No unit conversion (FR-6). Never throws.
  - `public static String formatDecimal(double value)`: throw `IllegalArgumentException` (short message, no user data) for NaN or infinite; else `BigDecimal.valueOf(value).setScale(RESULT_SCALE, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()`. Must use `BigDecimal.valueOf(double)`, not `new BigDecimal(double)`. No `DecimalFormat`, no `String.format`, no `Locale` dependence. `formatDecimal` stays `public` as in the approved contract (DR-13 allows package-private, not chosen, to keep the contract as approved).
  - Imports only `java.math.BigDecimal`, `java.math.RoundingMode`, `java.util.Optional`. No Swing import.
- Traceability: FR-5, FR-6, FR-7, FR-11, FR-15, I-2..I-4, NFR-1 (no new dependency), C-2.
- DoD:
  - `mvn -B -q compile` exits 0 with no new warnings other than the standard JDK 27 "system modules path not set" notice for source/target 11 (if it appears, record it as pre-existing).
  - File has no `javax.swing`/`java.awt` import (`grep -n "swing\|java.awt" P/util/MathUtil.java` returns nothing).
  - Behavioural proof is delivered by T-2 (no ad-hoc scratch code is committed).

#### T-2 Add `MathUtilTest` (Tier 1, P0)

- Owner: code-builder. Depends on: T-1.
- File: `T/util/MathUtilTest.java` (new, package `com.houarizegai.calculator.util`). Headless-safe: must not construct `CalculatorUI` or any Swing object.
- Style: JUnit 5, `@ParameterizedTest` with `@CsvSource` for literals, `@MethodSource` (static methods returning `Stream<Arguments>`) for rows that need `Math.PI`, `Double.MIN_VALUE`, `Double.MAX_VALUE`, because `@CsvSource` cannot evaluate expressions (C-4). Copy the regex into the test as `([-]?\d+[.]\d*)|(\d+)|(-\d+)`.
- Test matrix (expected values are from the Architecture scratch run on JDK 27 and DR-6; the build JDK run in T-7 and Verification is authoritative):

| Row | Input (double) | Expected | Requirement |
| --- | --- | --- | --- |
| M-01a | `0` | `0` | FR-5, FR-7 |
| M-01b | `1` | `0.8414709848` | FR-5 |
| M-01c | `0.5` | `0.4794255386` | FR-5 |
| M-01d | `-1` | `-0.8414709848` | FR-5 (odd function) |
| M-01e | `30` | `-0.9880316241` | FR-6 (radians, not 0.5) |
| M-01f | `100` | `-0.5063656411` | FR-5 |
| M-01g | `1000000` | `-0.3499935022` | FR-5 (exact value allowed up to 1e6, C-4) |
| M-01h | `7` | `0.6569865987` | FR-5 (sin of a result) |
| M-01i | `0.8414709848` | `0.7456241417` | FR-9 (nested sin) |
| M-02a | `Math.PI` | `0` | FR-7 (sin(pi) is 1.22e-16) |
| M-02b | `Math.PI / 2` | `1` | FR-7 (whole number, no `.0`) |
| M-02c | `-Math.PI` | `0` | FR-7 (no `-0`) |
| M-03a | `-0.0` | `0` | FR-7 |
| M-03b | `-1.2246467991473532E-16` | `0` and `assertNotEquals("-0", ...)` | FR-7 |
| M-04a | `1e-5` | `0.00001` | C-4 (tiny non-zero stays plain, regex-valid) |
| M-04b | `3.14159` | `0.0000026536` | C-4 |
| M-04c | `-3.14159` | `-0.0000026536` | C-4 (symmetry, HALF_UP away from zero) |
| M-04d | `Double.MIN_VALUE` | `0` | C-4 |
| M-05 | `1e12`, `-1e12`, `1e15`, `Double.MAX_VALUE` | present; regex matches; no `E`/`e`; value within [-1, 1]; at most 10 decimals. NO exact value asserted (C-4, DR-10) | FR-7, edge cases |
| M-06 | Sweep: `k * 0.5` for `k = -100..100` (201 values) plus `0`, `1e-5`, `-1e-5`, `Math.PI`, `-Math.PI`, `Math.PI / 2`, `1e6`, `-1e6` | for each: present; regex matches; contains none of `E`, `e`, `NaN`, `Infinity`; not equal `-0` or `-0.0`; no trailing `.`; if it contains `.` it does not end in `0`; at most 10 digits after `.`; parsed value within [-1, 1] | FR-8, I-1..I-4 |
| M-07 | `NaN`, `Double.POSITIVE_INFINITY`, `Double.NEGATIVE_INFINITY` | `Optional.empty()`; wrapped in `assertDoesNotThrow` | FR-11 |
| M-08a..j | `formatDecimal`: `0.5 -> 0.5`, `1.0 -> 1`, `-0.0 -> 0`, `5e-11 -> 0.0000000001`, `-5e-11 -> -0.0000000001`, `4e-11 -> 0`, `1e-16 -> 0`, `100.0 -> 100`, `123456.789 -> 123456.789`, `1e20 -> 100000000000000000000` | as listed | FR-7, I-2, I-3 (the last two guard against `1E+2` style output) |
| M-09 | `formatDecimal(NaN / +Inf / -Inf)` | `assertThrows(IllegalArgumentException.class, ...)` | FR-15, DR-13 |

- Not tested on purpose: the private constructor (matches `ColorUtil`, no test there either).
- Java 11 check: no `var` misuse issues are expected (Java 10+ is allowed), no `Stream.toList()`, no records. Use `IntStream.rangeClosed(-100, 100)` or a plain loop for M-06.
- Traceability: FR-5..FR-9, FR-11, FR-15, NFR-3, C-2, C-4, DR-10.
- DoD:
  - `mvn -B test -Dtest=MathUtilTest` exits 0 and the surefire summary lists `com.houarizegai.calculator.util.MathUtilTest` with `Tests run` greater than 0 and `Failures: 0, Errors: 0, Skipped: 0`. Expected count: one invocation per parameterized row above (M-01..M-04, M-08, M-09 rows), plus M-05 (4), M-06 (1 test or one per value), M-07 (3). The builder records the actual number.
  - Also passes headless: `mvn -B test "-Dtest=MathUtilTest" "-Djava.awt.headless=true"` exits 0 (proves F4 independence, R-3).
  - If any expected value disagrees with the JVM, do NOT silently change the test. Report the actual value and the JDK in the Implementation summary and ask the main conversation (the Requirements note says sample values are indicative).

#### T-3 Add the `sin` button and listener in `CalculatorUI` (P0)

- Owner: code-builder. Depends on: T-1.
- File: `P/ui/CalculatorUI.java` (modify; additions only, zero deleted lines).
- Exact changes (read the file again first; line numbers are at the base SHA):
  1. Import: add `import com.houarizegai.calculator.util.MathUtil;` next to the other `com.houarizegai.calculator` imports (after line 4). Keep the existing static import of `ColorUtil.hex2Color`.
  2. Field: add `private JButton btnSin;` directly after `private JButton btnLog;` (line 53).
  3. Button creation: in `initButtons`, immediately after `btnLog.setVisible(false);` (line 507) and before the method's closing brace, add:
     - `btnSin = createButton("sin", columns[4], rows[4]);` (position x 380, y 400, 80 x 70 via `createButton`; default 28 pt font, hand cursor, non-focusable; no font override, DR-3)
     - `btnSin.setToolTipText("sin (radians)");`
     - the listener below
     - `btnSin.setVisible(false);`
  4. Listener (illustrative shape from Architecture; keep it this small):
     ```java
     btnSin.addActionListener(event -> {
         // Unary and display-only on purpose: typedValue, selectedOperator and go are NOT written,
         // so a pending operation survives (2 + 1 sin = gives 2 + sin(1)). Do not align with sqrt/ln.
         if (!Pattern.matches(DOUBLE_OR_NUMBER_REGEX, inputScreen.getText()) || !go)
             return;

         MathUtil.sin(Double.parseDouble(inputScreen.getText())).ifPresent(result -> {
             inputScreen.setText(result);
             addToDisplay = false;
         });
     });
     ```
- Must NOT: touch `calculate`, `btnC`, `btnBack`, digit/operator/`btnRoot`/`btnLog`/`btnPower` listeners, `DOUBLE_OR_NUMBER_REGEX`, or reformat nearby code; add logging; add try/catch.
- Traceability: FR-1, FR-3, FR-5, FR-6, FR-9, FR-10, FR-11, FR-12, FR-13, FR-14, NFR-2, NFR-4, NFR-6, SEC-1, SEC-2, R-6, C-7, C-8.
- DoD:
  - `mvn -B -q compile` exits 0.
  - `git diff --numstat -- src/main/java/com/houarizegai/calculator/ui/CalculatorUI.java` shows 0 in the deleted column (additions only).
  - `mvn -B test -Dtest=MathUtilTest` still passes.
  - Behaviour is proven by T-5 and the manual checklist (nothing user-visible yet, because the button is hidden and unthemed until T-4).

#### T-4 Wire visibility and theme for `btnSin` in `CalculatorUI` (P0)

- Owner: code-builder. Depends on: T-3.
- File: `P/ui/CalculatorUI.java` (modify; four added lines).
- Exact changes:
  1. `initCalculatorTypeSelector`, `case "Standard":` add `btnSin.setVisible(false);` after `btnLog.setVisible(false);`.
  2. `case "Scientific":` add `btnSin.setVisible(true);` after `btnLog.setVisible(true);`.
  3. `applyTheme`, foreground block: add `btnSin.setForeground(hex2Color(theme.getTextColor()));` after the `btnLog` foreground line.
  4. `applyTheme`, background block: add `btnSin.setBackground(hex2Color(theme.getOperatorBackground()));` after the `btnLog` background line.
- Traceability: FR-2, FR-4, DR-5 (init order: `initButtons` runs before `initThemeSelector`, so `btnSin` is non-null when `applyTheme` runs), C-8 (these four lines plus T-3 are the only allowed edits in existing methods).
- DoD:
  - `mvn -B -q compile` exits 0; `mvn -B test -Dtest=MathUtilTest` passes.
  - `git diff --numstat` for `CalculatorUI.java` still shows 0 deleted lines and about 22 to 25 added lines in total (T-3 plus T-4). More than about 30 added lines means scope creep: investigate before continuing.
  - App starts without exception on a desktop session (covered by T-5 or the manual row MC-1).

#### T-5 Add `CalculatorUISinTest` (Tier 2, P1, guarded)

- Owner: code-builder. Depends on: T-4 (and T-1).
- File: `T/CalculatorUISinTest.java` (new, package `com.houarizegai.calculator`, same package as `CalculatorUITest`).
- Rules (C-3, DR-9):
  - `@BeforeEach`: first line `Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display")`; then `new CalculatorUI()`; then obtain the private fields by reflection (`setAccessible(true)`): `window`, `inputScreen`, `comboCalculatorType`, `comboTheme`, `btnSin`, `btnRoot`, `btn0`..`btn9`, `btnPoint`, `btnAdd`, `btnSub`, `btnMul`, `btnDiv`, `btnEqual`, `btnC`, `btnBack`. Provide small helpers `press(JButton)` using `doClick(0)` (never the no-arg `doClick()`, it sleeps 68 ms per click), `type("2")` (clicks digit buttons), `shown()` returning `inputScreen.getText()`.
  - `@AfterEach`: null-safe (it still runs when `@BeforeEach` aborted via `Assumptions`). If the frame is not null call `window.dispose()` only. Never dispatch `WINDOW_CLOSING` (the frame uses `EXIT_ON_CLOSE` and `System.exit` would kill the surefire fork). Get the frame from the private `window` field, not from `Window.getWindows()`.
  - Theme rows: select each theme explicitly with `comboTheme.setSelectedItem(name)` (the listener fires on programmatic selection) and compare against `ThemeLoader.loadThemes()` values converted with `ColorUtil.hex2Color`. Skip the theme row with `Assumptions.assumeTrue(comboTheme.getItemCount() > 0)` (the loader returns an empty map if `src/main/resources/application.yaml` is not found relative to the working directory). Do not assume which theme is applied first (HashMap order).
  - Add a short comment that the frame is created on the test thread, not on the EDT, which is acceptable for a test of this size.
  - Do not assert the broken F1 or F2 behaviour as a requirement. The only F2 assertion is that the unchanged `√` behaviour stays as it was (U-12), which guards FR-14.
  - Reuse one `CalculatorUI` per test (JUnit default per-method lifecycle) so state is fresh each time.
- Test matrix:

| Row | Sequence or action | Expected | Requirement |
| --- | --- | --- | --- |
| U-01 | `2 + 1 sin =` | display `2.8414709848` | FR-10 |
| U-02 | `1 sin + 1 =` | `1.8414709848` | FR-5, FR-8 |
| U-03 | `3 * 0 sin =` | `0` | FR-10 |
| U-04 | `1 sin sin` | `0.7456241417` | FR-9 (nested) |
| U-05 | `1 sin` then type `5` | `5` | FR-9 (new number) |
| U-06 | `3 + 4 = sin` | `0.6569865987` | FR-5 (sin of a result) |
| U-07 | `5 +` then `sin` | display still `5`; then `3 =` gives `8` (pending operation untouched) | FR-12 |
| U-08 | `1 / 0 =` shows `Infinity`; `sin`; then `C` | `Infinity` unchanged after sin, no exception; `0` after `C` | FR-11, FR-13 |
| U-09 | set display text to `NaN`, then to `1.0E30`, then to `-Infinity` (via the `inputScreen` field), press `sin` each time | display unchanged each time, no exception | FR-11 |
| U-10 | `1 sin` then `C` then `sin` | `0` after `C`; `0` after the next `sin` | FR-13 (`C`) |
| U-11 | backspace after a sin result: `1 sin` shows `0.8414709848`, press `<-` once | `0.841470984`, no exception (text edited as after any result). Do not walk the backspace into the `-` dead end (DR-12). | FR-13, C-6 |
| U-12 | `9 √` shows `3`; fresh run `2 + 9 √ =` shows `3` | unchanged existing behaviour | FR-14 |
| U-13 | visibility: select `Standard` then `Scientific` then `Standard` then `Scientific` | `btnSin.isVisible()` false, true, false, true | FR-2 |
| U-14 | layout in Scientific: `btnSin.getBounds()` equals `x=380,y=400,w=80,h=70`; it intersects no other visible component of the content pane; it lies fully inside the content pane size | as stated (call `window.getContentPane().validate()` first if sizes are stale) | FR-3 |
| U-15 | theme: for each theme in `comboTheme`, select it | `btnSin.getForeground()` equals text colour and `btnSin.getBackground()` equals operator background of that theme (and equal `btnRoot`'s) | FR-4 |
| U-16 | `btnSin` tooltip, font, cursor, focus | tooltip contains `radians`; font family/size equal `btn1`'s (`Comic Sans MS`, 28); cursor type `Cursor.HAND_CURSOR`; `isFocusable()` false | FR-1, FR-4, FR-6 |

- Fallback: if reflection or window state proves fragile and cannot be fixed within a short attempt, the builder drops only the failing rows, reports it in the Implementation summary, and those rows move to the manual checklist (T-8). Tier 2 is "Should" (NFR-3), Tier 1 is "Must".
- DoD:
  - `mvn -B test -Dtest=CalculatorUISinTest` on a desktop session: `Tests run` equals the number of rows implemented, `Failures: 0, Errors: 0, Skipped: 0`.
  - Headless: `mvn -B test "-Dtest=CalculatorUISinTest" "-Djava.awt.headless=true"` gives `Failures: 0, Errors: 0` and every test `Skipped` (not failed). Record both runs.
  - No window remains open after the run and the surefire fork exits normally.

#### T-6 Record the approved wording amendments PA-1..PA-5 (P0)

- Owner: code-builder, in its own `## Implementation summary` section of `userstory.md` (sub-heading "Approved amendments superseding earlier text"). Rationale: agents may edit only their own section, so the original Requirements, Architecture and Design Review text stays untouched, and the summary states what it supersedes. The planner does not edit those sections. If the user prefers the originals edited in place, the main conversation must ask the owning agents (req-analyst for FR-8/SEC-2, arch-designer for I-1/R-1/test strategy) to apply them.
- Depends on: T-2, T-4, T-5 (so the summary can report real results).
- Content to record (a table: amendment, superseded text and section, replacement wording):

| PA | Supersedes | Replacement wording to record |
| --- | --- | --- |
| PA-1 | Requirements FR-8, Architecture invariant I-1, Requirements Edge cases | FR-8: "Every string that `sin` writes to the display is accepted by `DOUBLE_OR_NUMBER_REGEX`, and `sin` (including nested `sin`) always works on it. Known limitation (existing F1, accepted by the user, Option A): if the result is non-zero and below 0.001 in magnitude (for example `0.0000026536`), a following `+ - * / % ^` or `=` re-renders it through `String.valueOf(double)` as scientific notation (`2.6536E-6`), which the regex rejects, and all buttons do nothing until `C`." I-1: "The text `sin` writes matches the regex (`0`, `1`, `-1`, `0.8414709848`, `-0.0000000001`). Acceptance by a later binary operator or `=` is subject to F1 (see FR-8)." Edge cases: add a "Known limitation" bullet with the same text. |
| PA-2 | Architecture "Test strategy, Tier 2" | Tier 2 follows the constraints of C-3 as implemented in T-5 (Assumptions skip, null-safe dispose, `doClick(0)`, explicit theme selection with skip if the combo is empty, no F1/F2 assertions, comment on EDT). |
| PA-3 | Architecture "Test strategy" Tier 1 and Tier 2 tables | Added rows: tiny results (M-04), invariant sweep (M-06), backspace after sin (U-11), and the manual F1 limitation row (MC-9). The tables in this Implementation Plan are the working test matrix. |
| PA-4 | Requirements SEC-2 | "No eval, script engine, file, network or process access, and no reflection in production code. Reflection is used only in the test-scope `CalculatorUISinTest` to reach private UI fields." |
| PA-5 | Architecture risk R-1 | "Closed: verified in Design Review DR-3 (text width 36 px in an 80 x 70 button at 28 pt, Comic Sans MS). No font override. A manual visual check stays in Verification (MC-3)." |

  Also record: the DR-1/Q1 decision (Option A), that Tier 2 was included, that `pom.xml` was not changed, JDK 27 only (or the Java 11 answer).
- Traceability: PA-1..PA-5, DR-1, DR-11, C-1.
- DoD: the table is present in the Implementation summary, no text outside that section was changed (`git diff` is not applicable because `userstory.md` is untracked; the builder confirms by re-reading that the Requirements, Architecture, Design Review and Implementation Plan sections are unchanged).

#### T-7 Full self-check and scope check (P0)

- Owner: code-builder. Depends on: T-2, T-4, T-5, T-6.
- Steps (exact commands, from the checkout root):
  1. `mvn -B -q compile` : exit 0.
  2. `mvn -B test -Dtest=MathUtilTest` : exit 0, `MathUtilTest` listed, `Tests run` > 0.
  3. `mvn -B test` : desktop session expected `Failures: 0, Errors: 0` across `CalculatorUITest` (6), `MathUtilTest` and `CalculatorUISinTest`; confirm the summary line lists all three classes. If headless, expected: `CalculatorUITest` errors (pre-existing F4), `MathUtilTest` passes, `CalculatorUISinTest` skipped. Record exactly what happens, do not hide it.
  4. `mvn -B test "-Djava.awt.headless=true"` : record the result (expected as in step 3 headless case).
  5. Review the diff for Java 11 safety: `git diff` for `CalculatorUI.java` and a read of the three new files; confirm no API newer than Java 11 (C-2).
  6. Scope check: `git status --short` lists exactly the four paths in "Expected final diff" plus untracked `userstory.md`; `git diff --stat` shows `pom.xml`, `README.md`, `application.yaml`, theme classes and `App.java` unchanged; `target/` is ignored by `.gitignore`; nothing exists under `.sdlc/artifacts/` for this task.
  7. Write the Implementation summary (files changed, commands, actual results, deviations) in its own section.
- Traceability: C-2, C-5, C-8, C-9, NFR-3, DR-7, DR-8.
- DoD: all exit codes and surefire summaries are recorded verbatim in the Implementation summary; any deviation from the expected values above is stated with the reason; nothing is committed or staged.

#### T-8 Manual verification checklist (P1)

- Owner: test-verifier in the Verification phase, or the user if no desktop session is available to the agent. Depends on: T-7.
- Launch: run `com.houarizegai.calculator.App` from the checkout root as the working directory (the theme loader reads `src/main/resources/application.yaml` relative to it). Use the IDE run configuration, or `mvn -B -q compile` followed by `java -cp target/classes;<dependency classpath> com.houarizegai.calculator.App` with the classpath from `mvn -B -q dependency:build-classpath "-Dmdep.outputFile=cp.txt"` (delete `cp.txt` afterwards, it must not be in the diff).
- Checklist (record pass/fail and the observed text for each):

| ID | Step | Expected | Requirement |
| --- | --- | --- | --- |
| MC-1 | Start the app (Standard) | No `sin` button visible; layout as before | FR-2, A5 |
| MC-2 | Select Scientific | Window widens; `sin` appears at the right of the `+` row, under `ln`, with no overlap and not clipped | FR-2, FR-3 |
| MC-3 | Look at the `sin` label at 28 pt | Fully readable, not truncated (R-1 closed by PA-5, this is the visual confirmation) | FR-4, PA-5 |
| MC-4 | Hover over `sin` | Tooltip `sin (radians)` | FR-6, NFR-6 |
| MC-5 | Switch themes (each entry in the theme combo) in Scientific mode | `sin` text and background match the neighbouring `√`/`pow`/`ln` buttons in every theme, also after switching back and forth | FR-4 |
| MC-6 | Type and press `sin` for each of `30`, `1`, `0.5`, `1000000` (sin(pi) is covered by M-02, typing 3.141592653589793 by hand is optional) | `-0.9880316241`, `0.8414709848`, `0.4794255386`, `-0.3499935022` | FR-5, FR-6, FR-7 |
| MC-7 | `2 + 1 sin =` ; `1 sin + 1 =` ; `3 * 0 sin =` ; `1 sin sin` ; `1 sin` then `5` ; `3 + 4 = sin` ; `5 + sin` then `3 =` | `2.8414709848`; `1.8414709848`; `0`; `0.7456241417`; `5`; `0.6569865987`; `8` | FR-9, FR-10, FR-12 |
| MC-8 | `1 / 0 =` then `sin` then `C` ; `9 √` ; `2 + 9 √ =` ; mode switch with a sin result on screen | `Infinity` unchanged then `0`; `3`; `3` (existing F2, unchanged); result stays on screen and `sin` hides/shows with the mode | FR-11, FR-13, FR-14 |
| MC-9 | Known limitation (DR-1, not a failure of this feature): `3.14159 sin` then `+` | `sin` shows `0.0000026536`; after `+` the display shows `2.6536E-6` and buttons do nothing until `C`. Record it as the accepted F1 limitation (Option A). | PA-1, DR-1 |
| MC-10 | Optional DR-2 look: press `0.1 + 0.2 =` (existing behaviour, no sin) and note that a long binary-artefact result such as `0.30000000000000004` can exceed the 350 px display | Informational only, not asserted | DR-2 |

- DoD: every MC row has a recorded result; MC-9 and MC-10 are recorded as known, accepted limitations, not defects of this change.

#### T-9 Follow-up issue candidates (P2, not part of this PR)

- Owner: code-builder, one short list in the Implementation summary. Depends on: none.
- Candidates only (no issue creation): F1 scientific-notation display blocking, F2 `√`/`ln` dropping the pending operation, F3 `C` not resetting `go`/`addToDisplay`, backspace on a negative number reaching a lone `-` (DR-12), older `snakeyaml`/Jackson versions (DR-12), a degrees/radians toggle and `cos`/`tan` (A2).
- DoD: list present; no code change.

### Test matrix summary

| Tier | Class | Rows | Runs where | Must or Should |
| --- | --- | --- | --- | --- |
| 1 | `util/MathUtilTest` | M-01..M-09 | Everywhere, including headless | Must (NFR-3) |
| 2 | `CalculatorUISinTest` | U-01..U-16 | Desktop only, skipped by `Assumptions` when headless | Should (user-approved) |
| Regression | `CalculatorUITest` (unchanged) | 6 | Desktop only. Fails with `HeadlessException` when headless (pre-existing F4) | Must pass on a desktop |
| Manual | MC-1..MC-10 | 10 | Desktop | Should |

Requirement to test coverage: FR-1 U-16, MC-2; FR-2 U-13, MC-1/2; FR-3 U-14, MC-2; FR-4 U-15, U-16, MC-3/5; FR-5 M-01, U-02, U-06; FR-6 M-01e, U-16, MC-4; FR-7 M-02, M-03, M-04, M-05, M-06, M-08; FR-8 M-06 and U-02 (with the PA-1 limitation); FR-9 M-01i, U-04, U-05; FR-10 U-01, U-03; FR-11 M-07, U-08, U-09; FR-12 U-07; FR-13 U-08, U-10, U-11; FR-14 U-12 and `CalculatorUITest`; FR-15 M-01..M-09; NFR-1 no `pom.xml` diff and T-7 step 5; NFR-2 diff review; NFR-3 whole matrix; NFR-4 not tested (single `Math.sin` call); NFR-5 no README change; NFR-6 U-16, MC-4; NFR-7 T-0, T-7 step 6; SEC-1 M-07 and the guard order in U-08/U-09; SEC-2 PA-4 and diff review (no `eval`/IO in production code); SEC-3 diff review; SEC-4 no `application.yaml` or theme-class diff.

### Findings and conditions mapped to tasks

| Item | Handled in |
| --- | --- |
| C-1 (DR-1 decision) | Decided: Option A. Recorded in T-6. |
| C-2 (Java 11 APIs only) | T-1, T-2, T-5, T-7 step 5 |
| C-3 (Tier 2 rules) | T-5 |
| C-4 (Tier 1 additions) | T-2 (M-04, M-05, M-06) |
| C-5 (Verification commands and versions) | T-0, T-7, and the verify phase |
| C-6 (backspace row, DR-1 manual row) | T-5 U-11, T-8 MC-9 |
| C-7 (touch no other listener, keep the comment) | T-3 |
| C-8 (only approved edits to existing methods) | T-3, T-4, T-7 step 6 |
| C-9 (no commit, push, branch, artifacts) | All tasks, T-7 step 6 |
| DR-1 | T-6 (PA-1), T-8 MC-9 |
| DR-2 | T-8 MC-10; no asserted artefact-prone sums anywhere in the tests |
| DR-3 | T-6 (PA-5), T-8 MC-3 |
| DR-7, DR-8 | T-0, T-7 (surefire evidence, headless reporting) |
| DR-9 | T-5 |
| DR-10 | T-2 (C-4 rows), T-5 U-11 |
| DR-11 | T-6 (PA-4) |
| DR-12 | T-9 |
| DR-13 | T-1 (`formatDecimal` kept public as approved) |

### Definition of done for the whole feature

1. T-0..T-7 complete; T-5 rows either pass or are moved to MC rows with a written reason.
2. `mvn -B test -Dtest=MathUtilTest` passes and lists `MathUtilTest` with `Tests run` > 0, and it also passes with `-Djava.awt.headless=true`.
3. `mvn -B test` on a desktop session is green for all three classes (headless runs report `CalculatorUITest` failures as pre-existing and `CalculatorUISinTest` as skipped).
4. Manual checklist MC-1..MC-8 pass; MC-9 and MC-10 are recorded as known limitations.
5. The final diff contains exactly the files listed below, `CalculatorUI.java` has additions only, and no `pom.xml` change.
6. Wording amendments PA-1..PA-5 and the Option A decision are recorded in the Implementation summary.
7. No commit, push or PR made without explicit user authorisation. The PR is created later by the pr phase through the GitHub MCP tool.

### Expected final diff (for peer review scope check)

| Path | Change |
| --- | --- |
| `src/main/java/com/houarizegai/calculator/util/MathUtil.java` | Added |
| `src/main/java/com/houarizegai/calculator/ui/CalculatorUI.java` | Modified, additions only (1 import, 1 field, about 18 lines for the button block, 2 lines in `initCalculatorTypeSelector`, 2 lines in `applyTheme`) |
| `src/test/java/com/houarizegai/calculator/util/MathUtilTest.java` | Added |
| `src/test/java/com/houarizegai/calculator/CalculatorUISinTest.java` | Added |

Not in the diff: `pom.xml`, `README.md`, `application.yaml`, `App.java`, theme classes,
`CalculatorUITest.java`, anything under `.sdlc/artifacts/`, `target/`, any `cp.txt`
or scratch file. `userstory.md` is untracked and is intended NOT to be committed
(see question Q3 for the main conversation). Peer review should fail the diff if it
contains any other path or any deleted line in `CalculatorUI.java`.

### Risks and mitigations (implementation level)

| ID | Risk | Mitigation |
| --- | --- | --- |
| IR-1 | An expected value differs on the build JDK (R-5, pre-JDK 19 `Double.toString`, 1 ulp of `Math.sin`). | Exact values only up to 1e6 (C-4). Mismatch is reported, not silently edited (T-2 DoD). |
| IR-2 | Tier 2 reflection or layout checks are fragile (stale content-pane size, theme map order). | Rules in T-5, explicit theme selection, `validate()`, and the documented fallback to the manual checklist. |
| IR-3 | `System.exit` kills the surefire fork if a window-closing event is dispatched. | `dispose()` only (T-5). |
| IR-4 | Accidental scope creep or reformatting of `CalculatorUI.java`. | Additions-only check with `git diff --numstat` and a line budget (T-3, T-4, T-7). |
| IR-5 | Java 12+ API slips in and compiles on JDK 27 only. | Manual API review (T-7 step 5). Ask for a Java 11 runtime (Q2). |
| IR-6 | F1 limitation surprises a user or reviewer (small results then an operator). | Option A documented: PA-1 wording, MC-9 row, Verification note. |
| IR-7 | A headless build looks red because of `CalculatorUITest` (F4). | Report `-Dtest=MathUtilTest` and the full run separately (T-7, Verification). |
| IR-8 | `userstory.md` accidentally committed with a broad `git add`. | Question Q3. The pr phase must stage the four listed paths by name only. |

### Rollback

All changes are additive and isolated to four paths. Before any commit exists: the
user can remove the three new files and restore `CalculatorUI.java` to the base
SHA, which is destructive for uncommitted work, so an agent does this only on the
user's explicit request. After a commit or PR exists: `git revert` of the feature
commit, or close the PR and delete the `feature/add-sin-function` branch. There is
no data, config or schema migration, so no other cleanup is needed. `master` is
never modified by this work.

### Questions for the main conversation and the user

- Q3 (new): Should `userstory.md` stay out of the committed diff (plan default, it is untracked and is workflow notes, not project content), or do you want it committed or attached to the PR? If excluded, the pr phase stages only the four listed paths by name and nothing else.
- Q2 (still open from Design Review): Is a Java 11 runtime available for an extra run? If not, Verification states "JDK 27 only" and relies on the API review in T-7 step 5.
- Q4: Confirm that PA-1..PA-5 are recorded in the code-builder Implementation summary (plan default) rather than edited in place in the Requirements and Architecture sections by their original agents.

## Implementation

Implementation summary (code-builder)

### Scope and state

- Repository `epambenny/Calculator`, base ref `master`, base SHA `2a459a169330e06d93548a7520e9dc6a2c93d1b1`. Work done on the local branch `feature/add-sin-function` (created by the main conversation with the user's permission, same SHA). Nothing committed, staged, pushed or stashed. No branch switch. No `pom.xml` change. Nothing written under `.sdlc/artifacts/`.
- The user approved the Implementation Plan in the main conversation (relayed by the coordinator) before project code was written. Decisions applied: radians, `sin` keeps the pending operation, 10-decimal HALF_UP via `MathUtil`, button `sin` at column 4 / row 4 with tooltip "sin (radians)", Java 11 APIs only, `userstory.md` stays out of the commit/PR, Tier 2 `CalculatorUISinTest` included.
- Environment: JDK 27 only (Java(TM) SE Runtime Environment build 27+35-2325). No Java 11 runtime was available, so nothing was run on Java 11 (Q2 answer). Maven 3.9.9, maven-surefire-plugin 3.2.5 (JUnit platform provider auto-detected). Windows 11, desktop session.

### Files changed (scope check)

`git status --short` at the end:

```
 M src/main/java/com/houarizegai/calculator/ui/CalculatorUI.java
?? src/main/java/com/houarizegai/calculator/util/MathUtil.java
?? src/test/java/com/houarizegai/calculator/CalculatorUISinTest.java
?? src/test/java/com/houarizegai/calculator/util/
?? userstory.md
```

(`src/test/java/com/houarizegai/calculator/util/` contains only the new `MathUtilTest.java`.)

`git diff --stat` (tracked files only, new files are untracked):

```
 .../com/houarizegai/calculator/ui/CalculatorUI.java | 21 +++++++++++++++++++++
 1 file changed, 21 insertions(+)
```

`git diff --numstat` for `CalculatorUI.java`: 21 added, 0 deleted. `CalculatorUI.java` kept its CRLF line endings (606 CR and 606 LF bytes). `pom.xml`, `README.md`, `application.yaml`, theme classes, `App.java` and `CalculatorUITest.java` are unchanged. `.sdlc/` does not exist in the checkout. `target/` is ignored by `.gitignore`.

| File | Change |
| --- | --- |
| `src/main/java/com/houarizegai/calculator/util/MathUtil.java` | New. `public final class`, private constructor throwing `AssertionError`, `sin(double): Optional<String>`, `formatDecimal(double): String` (`BigDecimal.valueOf`, `setScale(10, HALF_UP)`, `stripTrailingZeros`, `toPlainString`). Imports only `BigDecimal`, `RoundingMode`, `Optional`. |
| `src/main/java/com/houarizegai/calculator/ui/CalculatorUI.java` | Additions only: 1 import, 1 field `btnSin`, the button block in `initButtons` (position `columns[4]`/`rows[4]`, tooltip, listener with the explanatory comment, hidden by default), one line in each of the two `initCalculatorTypeSelector` cases, two lines in `applyTheme`. `calculate`, all other listeners and the regex are untouched. |
| `src/test/java/com/houarizegai/calculator/util/MathUtilTest.java` | New. Tier 1, headless-safe, rows M-01..M-09 (247 invocations). |
| `src/test/java/com/houarizegai/calculator/CalculatorUISinTest.java` | New. Tier 2, guarded by `Assumptions.assumeFalse(GraphicsEnvironment.isHeadless())`, reflection, `doClick(0)`, null-safe `@AfterEach` calling `dispose()` only, explicit theme selection, comment about the EDT. 17 tests. |

### Commands and actual results

| Command | Result |
| --- | --- |
| `git rev-parse --abbrev-ref HEAD`, `git rev-parse HEAD`, `git status --short` (T-0) | `feature/add-sin-function`, base SHA `2a459a169330e06d93548a7520e9dc6a2c93d1b1`, only `?? userstory.md` |
| `mvn -B test` (baseline, before any change) | `CalculatorUITest` Tests run: 6, Failures: 0, Errors: 0, Skipped: 0. BUILD SUCCESS |
| `mvn -B -q compile` (after all changes) | No output, no compile errors |
| `mvn -B test -Dtest=MathUtilTest` | Tests run: 247, Failures: 0, Errors: 0, Skipped: 0. BUILD SUCCESS |
| `mvn -B test -Dtest=MathUtilTest -Djava.awt.headless=true` | Tests run: 247, Failures: 0, Errors: 0, Skipped: 0. BUILD SUCCESS |
| `mvn -B test -Dtest=CalculatorUISinTest` (desktop) | Tests run: 17, Failures: 0, Errors: 0, Skipped: 0. BUILD SUCCESS |
| `mvn -B test -Dtest=CalculatorUISinTest -Djava.awt.headless=true` | Tests run: 17, Failures: 0, Errors: 0, Skipped: 17 (all skipped, none failed). BUILD SUCCESS |
| `mvn -B test` (desktop) | `CalculatorUITest` 6, `MathUtilTest` 247, `CalculatorUISinTest` 17. Total Tests run: 270, Failures: 0, Errors: 0, Skipped: 0. BUILD SUCCESS |
| `mvn -B test -Djava.awt.headless=true` | Total Tests run: 270, Failures: 0, Errors: 6, Skipped: 17. BUILD FAILURE. The 6 errors are all `java.awt.HeadlessException` in `CalculatorUITest` (pre-existing F4, unchanged test). `MathUtilTest` 247 passed, `CalculatorUISinTest` 17 skipped. |

`MathUtilTest` count breakdown: reference values 9, pi / pi-half / negative-zero / tiny-negative / `MIN_VALUE` 6, tiny results 3, large angles 4, sweep 209 (201 half-steps plus 8 specials), non-finite `sin` 3, `formatDecimal` values 10, `formatDecimal` non-finite 3. Every expected value from the plan matched the JVM on JDK 27, so no expected value was changed.

Java 11 safety review (T-7 step 5): done by reading the diff and the three new files. Only `Optional`, `BigDecimal`, `RoundingMode`, `Stream.of`, `List`, JUnit 5 APIs and Swing APIs are used. No records, text blocks, switch expressions, `Stream.toList()` or `Math.clamp`. It was not run on a Java 11 runtime, so Java 11 compatibility is by review only.

### Not run

- Manual checklist T-8 (MC-1..MC-10) was not run by this phase. Visual points (MC-3 label not truncated, MC-5 visual theme match, MC-9 F1 limitation, MC-10) are left for the Verification phase or the user. The automated Tier 2 rows cover visibility, bounds (x 380, y 400, 80 x 70, inside the content pane, no overlap), themes (every theme loaded from `application.yaml`, equal to the `btnRoot` colours), tooltip, font, cursor and focus.
- No run on Java 11 (not available).

### Deviations from the plan

1. `CalculatorUISinTest` has 17 test methods for the 16 plan rows: U-12 (`9 √` and `2 + 9 √ =`) is split into two tests. U-09 (`NaN`, `1.0E30`, `-Infinity`) is one test with a loop.
2. In `MathUtilTest`, the `Double.MIN_VALUE` row (M-04d) sits in the same parameterized test as the pi rows rather than in the tiny-results test.
3. The new files use LF line endings, while the existing files use CRLF. `core.autocrlf` is `true` in this checkout, so Git normalises them. `CalculatorUI.java` kept its CRLF endings.
4. No other deviation. `formatDecimal` stays `public` as approved.

### Approved amendments superseding earlier text (T-6)

The Requirements, Architecture, Design Review and Implementation Plan sections above were not edited. The wording below supersedes the original text where they differ. It is recorded here because each agent edits only its own section.

| PA | Supersedes | Replacement wording |
| --- | --- | --- |
| PA-1 | Requirements FR-8, Architecture invariant I-1, Requirements "Edge cases and boundary conditions" | FR-8: "Every string that `sin` writes to the display is accepted by `DOUBLE_OR_NUMBER_REGEX`, and `sin` (including nested `sin`) always works on it. Known limitation (existing F1, accepted by the user, Option A): if the result is non-zero and below 0.001 in magnitude (for example `0.0000026536`), a following `+ - * / % ^` or `=` re-renders it through `String.valueOf(double)` as scientific notation (`2.6536E-6`), which the regex rejects, and all buttons do nothing until `C`." I-1: "The text `sin` writes matches the regex (`0`, `1`, `-1`, `0.8414709848`, `-0.0000000001`). Acceptance by a later binary operator or `=` is subject to F1 (see FR-8)." Edge cases: add a "Known limitation" bullet with the same text as FR-8. |
| PA-2 | Architecture "Test strategy, Tier 2" | Tier 2 follows the constraints of C-3 as implemented in `CalculatorUISinTest`: `Assumptions` skip when headless, null-safe `@AfterEach` with `dispose()` only, `doClick(0)`, explicit theme selection with a skip if the theme combo is empty, no F1/F2 assertions as requirements, comment that the frame is built off the EDT. |
| PA-3 | Architecture "Test strategy" Tier 1 and Tier 2 tables | Added rows: tiny results (M-04), invariant sweep (M-06), backspace after sin (U-11), and the manual F1 limitation row (MC-9). The tables in the Implementation Plan are the working test matrix. |
| PA-4 | Requirements SEC-2 | "No eval, script engine, file, network or process access, and no reflection in production code. Reflection is used only in the test-scope `CalculatorUISinTest` to reach private UI fields." |
| PA-5 | Architecture risk R-1 | "Closed: verified in Design Review DR-3 (text width 36 px in an 80 x 70 button at 28 pt, Comic Sans MS). No font override. A manual visual check stays in Verification (MC-3)." |

Decisions recorded:

- DR-1 / Q1 = Option A: the F1 limitation (a non-zero sin result below 0.001 followed by an operator or `=` shows scientific notation and blocks the calculator until `C`) is accepted and documented. F1, F2 and F3 are not fixed for any existing button, and no other listener was touched. The limitation is a manual row (MC-9), not an assertion.
- Tier 2 `CalculatorUISinTest` was included and passes on a desktop session.
- `pom.xml` was not changed (surefire 3.2.5 runs JUnit 5 by default, so OQ-6 was not triggered).
- JDK 27 only.
- `userstory.md` is untracked and is to be excluded from the commit/PR. The pr phase must stage only the four paths in the Expected final diff, by name.

### Follow-up issue candidates (T-9, not part of this change, no issues created)

- F1: scientific-notation display blocks every button until `C`.
- F2: `√` and `ln` drop a pending operation.
- F3: `C` does not reset `go` and `addToDisplay`.
- Backspace on a negative number can reach a lone `-` that blocks the calculator (DR-12).
- Older `snakeyaml` 1.33 and Jackson 2.14.2 (DR-12).
- Degrees/radians toggle and `cos`/`tan` (A2).

## Code Review

Reviewer: peer-reviewer. Review of the uncommitted working-tree diff on the local branch
`feature/add-sin-function` (HEAD `2a459a169330e06d93548a7520e9dc6a2c93d1b1`, equal to the base SHA, nothing
committed or staged) against the Requirements, Architecture, Design Review conditions C-1..C-9 and the
Implementation Plan. Method: `git diff`, full read of `MathUtil.java`, `MathUtilTest.java` and
`CalculatorUISinTest.java`, `git status`, `git ls-files --eol`, `git diff --check`, plus a re-run of the
builds. No project file was edited, and nothing was created under `.sdlc/artifacts/` (the directory does not
exist). Only this section was added to `userstory.md`.

**Verdict: APPROVE WITH COMMENTS.** No blocker and no major finding. The feature meets every Must requirement
by code reading and by passing tests. Remaining items are minor or nit and none needs to hold up the PR.

### Evidence re-run by the reviewer (JDK 27, Maven 3.9.9, surefire 3.2.5, Windows desktop session)

| Command | Actual result |
| --- | --- |
| `git branch --show-current`; `git rev-parse HEAD` | `feature/add-sin-function`; `2a459a169330e06d93548a7520e9dc6a2c93d1b1` |
| `git status --short` | ` M .../ui/CalculatorUI.java`, `?? .../util/MathUtil.java`, `?? .../CalculatorUISinTest.java`, `?? src/test/.../util/` (only `MathUtilTest.java`), `?? userstory.md`. `target/` is shown only as ignored (`!!`). |
| `git diff --numstat` | `21  0  src/main/java/com/houarizegai/calculator/ui/CalculatorUI.java` (21 added, 0 deleted). `pom.xml` and `README.md` show no diff. |
| `git diff --check` | No output (no whitespace errors). |
| `mvn -B test` | `CalculatorUISinTest` 17 run, 0 failures, 0 errors, 0 skipped; `CalculatorUITest` 6 run, 0 failures; `MathUtilTest` 247 run, 0 failures. Total `Tests run: 270, Failures: 0, Errors: 0, Skipped: 0`. `BUILD SUCCESS`. |
| `javac --release 11 -d <temp dir> MathUtil.java` | Exit 0 (the only main class that holds new logic compiles against the Java 11 API; temp dir removed). |

`mvn -B test -Dtest=MathUtilTest` and the `-Djava.awt.headless=true` runs were not repeated by the reviewer.
The builder's figures for them (247 passing; headless: 270 run, 6 `HeadlessException` errors in the unchanged
`CalculatorUITest`, 17 skipped, 247 passing) are consistent with the code and with the full desktop run above,
but they are builder-reported, not reviewer-verified.

### Findings

| ID | Severity | Finding and evidence | Recommendation |
| --- | --- | --- | --- |
| CR-1 | minor | The FR-11 "display and internal state unchanged" claim is only partly asserted. `CalculatorUISinTest.sinIgnoredWhenDisplayIsNotAPlainNumber` (lines 144-151) and `sinIgnoredOnInfinityAndClearResets` (lines 132-142) check only the display text. A regression that wrote `addToDisplay` or `selectedOperator` before the guard would pass. The `go == false` case does check the pending operation (`5 + sin`, then `3 =` gives `8`, lines 123-130). The architecture case C (a typed number that parses to `Infinity`, so `MathUtil.sin` returns empty and the press is a no-op) is covered at helper level (`MathUtilTest` line 116) but not through the button. | Optional. After the ignored `sin` on `NaN`/`1.0E30`, press `3`, `+`, `4`, `=` and assert `7`, or read the private state fields. A 400-digit input row would close case C. Not needed for approval. |
| CR-2 | minor | `squareRootStillReplacesPendingOperation` (lines 177-182) asserts that `2 + 9 √ =` gives `3`, which is the known F2 flaw. The plan (U-12) allowed it as a characterisation guard for FR-14 and the comment says so. C-3 says not to assert broken F1/F2 behaviour as a requirement, so this sits on the line. The test will fail the day someone fixes F2 and will have to be edited then. | Accept as is (it matches the approved plan). Optionally mark it with `@DisplayName("characterisation of F2, delete when F2 is fixed")`. |
| CR-3 | minor | Inaccurate statement in the Implementation summary, "Deviations" item 3: new files use LF. Actual state: the three new files are CRLF in the working tree (carriage-return count equals line count for `MathUtil.java`, 42 of 42; `MathUtilTest.java`, 162 of 162; `CalculatorUISinTest.java`, 265 of 265), the same as `ColorUtil.java` and `CalculatorUITest.java`. The repo has no `.gitattributes` and `core.autocrlf=true` (system gitconfig); `git ls-files --eol` shows the index holds LF and the working tree CRLF for existing files, so Git normalises on `git add`. `git diff --check` is clean. No line-ending noise in the diff (21 additions, 0 deletions). | None for the code. Correct the note in the PR phase if the line-ending statement is repeated in the PR text. |
| CR-4 | minor | Java 11 compliance is established by reading and by a `--release 11` compile of `MathUtil.java` only. The two test classes and `CalculatorUI.java` were not compiled with `--release 11`, because `pom.xml` sets `maven.compiler.source/target` 11 without `--release`, so JDK 27 would accept a Java 12+ API (DR-10, IR-5). By reading, only `Optional`, `BigDecimal`, `RoundingMode`, `Stream.of`, `ArrayList`, `List`, `Pattern`, JUnit 5, Swing and `java.lang.reflect.Field` are used. No `var`, records, text blocks, switch expressions, `Stream.toList()` or `Math.clamp`. `Math.sin` and `BigDecimal.valueOf` are old APIs. Nothing was run on a real Java 11 runtime (none available). | State "JDK 27 only, Java 11 by review plus `--release 11` check of `MathUtil`" in Verification and the PR. Optionally run `mvn -B test -Dmaven.compiler.release=11` in Verification to compile main and tests against the Java 11 API without changing `pom.xml`. |
| CR-5 | nit | `CalculatorUISinTest.setUp` (lines 48-76) assigns `window` only after the reflection lookup succeeds. If `new CalculatorUI()` succeeds but a later `field(...)` throws, `window` stays null and `tearDown` (lines 78-85) cannot dispose the visible frame, so one window leaks until the JVM ends. Not reachable in the current code (all 17 tests pass). | Optional. Assign `window` immediately after construction, or keep the `CalculatorUI` reference and dispose in a `finally`. |
| CR-6 | nit | `MathUtilTest.sweepValues` (lines 90-104) adds `0.0` although `k = 0` already produces `0.0`, so one value runs twice. The 209 invocations in the builder's breakdown include that duplicate. Harmless. | None, or drop the extra `values.add(0.0)`. |
| CR-7 | nit | `CalculatorUISinTest` uses visible frames and `doClick(0)` on the test thread, not the EDT. The class comment (lines 31-35) documents this and C-3 allowed it. A desktop-session flash of 17 windows during `mvn test` is expected. Small theoretical risk of EDT-versus-test-thread visibility problems on a slow runner. All 17 passed in the reviewer run. | None. Keep the skip-when-headless guard (line 50). |
| CR-8 | info | Pre-existing, not caused by this change, and intentionally not asserted or fixed (user decision Option A): F1 (a non-zero sin result below 0.001 followed by an operator or `=` shows scientific notation and blocks the calculator until `C`), F2, F3 and backspace into a lone `-`. The listener comment (`CalculatorUI.java` lines 516-517) warns against aligning `sin` with `√`/`ln`. Manual row MC-9 is still open for the Verification phase. | Record in Verification and in the PR description as an accepted limitation. Do not request a fix. |
| CR-9 | info | `formatDecimal` is public and throws `IllegalArgumentException` for non-finite input (`MathUtil.java` lines 33-36). The only production caller is `sin`, which guards first. The message carries no user data. Matches the approved contract (DR-13). | None. |

### Requirement-by-requirement check

Line references: `CalculatorUI.java` is the modified file (current working-tree numbering), `MU` is `MathUtil.java`,
`MT` is `MathUtilTest.java`, `UT` is `CalculatorUISinTest.java`.

| Requirement | Verdict | Evidence |
| --- | --- | --- |
| FR-1 button labelled `sin` | Met | `CalculatorUI.java:513` `createButton("sin", ...)`; field at line 55. Test `UT:233-240`. |
| FR-2 visible only in Scientific | Met | Hidden at creation (`:526`), `setVisible(false)` at `:142` in the Standard case and `setVisible(true)` at `:149` in the Scientific case. `UT:184-194` toggles four times and passes. |
| FR-3 position col 4 / row 4, no overlap or clipping | Met | `columns[4]`, `rows[4]` at `:513`. `UT:196-212` asserts bounds `(380, 400, 80, 70)`, containment in the content pane, and no intersection with any other visible component. |
| FR-4 same font, cursor, focus; themed | Met | Uses `createButton` (`:539-548`: 28 pt Comic Sans, hand cursor, non-focusable). `applyTheme` lines `:576` (text colour) and `:603` (operator background). `UT:214-231` checks every theme in the combo, also against `btnRoot`. `UT:233-240` checks font family and size, cursor, focus. The theme test is skipped, not failed, if no theme loads (`UT:216`). |
| FR-5 sin of the display when valid and `go` | Met | Guard and compute at `:517-524`; expected values in `MT:27-41` are literals, not computed by `MathUtil`. |
| FR-6 radians, unit in tooltip | Met | No unit conversion (`MU:24`). Tooltip `"sin (radians)"` (`:514`). `MT` row `30 -> -0.9880316241` proves radians. `UT:235` checks the tooltip. |
| FR-7 10 decimals HALF_UP, no scientific notation, no `-0` | Met | `MU:37-40` (`BigDecimal.valueOf`, `setScale(10, HALF_UP)`, `stripTrailingZeros`, `toPlainString`). `MT:43-61` (pi, pi/2, `-0.0`, tiny negative, `MIN_VALUE`), `MT:121-136` (`formatDecimal` including `5e-11`, `-5e-11`, `4e-11`, `1e20`). |
| FR-8 (as amended by PA-1) text written by `sin` is regex-valid | Met | Invariant checker `MT:144-161` (regex, no `E`/`e`/`NaN`/`Infinity`, not `-0`, no trailing `.` or `0`, at most 10 decimals, within [-1, 1]) over 209 sweep values (`MT:106-113`) and four large angles (`MT:76-88`). The F1 limitation after a later operator is documented (CR-8). |
| FR-9 next digit starts a new number; nested `sin` | Met | `addToDisplay = false` at `:522`. `UT:105-115`. |
| FR-10 pending operation survives `sin` | Met | The listener (`:515-525`) writes only `inputScreen` and `addToDisplay`, not `typedValue`, `selectedOperator` or `go`. `UT:87-103` (`2 + 1 sin =` gives `2.8414709848`; `1 sin + 1 =` gives `1.8414709848`; `3 * 0 sin =` gives `0`). |
| FR-11 non-plain display is ignored without exception | Met (see CR-1) | Regex guard first (`:517`). `UT:132-151` for `Infinity`, `NaN`, `1.0E30`, `-Infinity`. `MT:115-119` for non-finite input to the helper. |
| FR-12 ignored when `go` is false | Met | `!go` at `:517`. `UT:123-130`. |
| FR-13 `C` resets; backspace behaves as usual | Met | `C` untouched. `UT:153-169` (`C` gives `0`, next `sin` gives `0`; backspace gives `0.841470984`). |
| FR-14 other behaviour unchanged, no `calculate` case | Met | The diff is 21 pure additions, 0 deletions; no hunk touches `calculate`, any other listener or the regex. `UT:171-182` and the unchanged `CalculatorUITest` (6 of 6 pass). |
| FR-15 unit-testable helper without a window | Met | `MathUtil` has no Swing import (`MU:3-5`); `MathUtilTest` constructs no Swing object. |
| NFR-1 Java 11, no new dependency, no `pom.xml` change | Met (see CR-4) | `pom.xml` has no diff; imports are JDK and the existing JUnit only. |
| NFR-2 style and no refactor | Met | Same 4-space style, `btnXxx` naming, `createButton`, lambda listener. `MathUtil` copies the `ColorUtil` shape (final class, private constructor throws `AssertionError`). No reformatting of nearby code. |
| NFR-3 tests | Met | 247 helper cases plus 17 UI cases, all pass; the helper tests are headless-safe. |
| NFR-4 performance | Met | One `Math.sin` and a few `BigDecimal` operations per press. |
| NFR-5 README | Met | No README change (it lists no features). |
| NFR-6 accessibility tooltip | Met | `:514`, `UT:235`. |
| NFR-7 hygiene | Met | Branch `feature/add-sin-function`, HEAD equals base, nothing committed or staged by the agents; no stray files (`target/` ignored, no `cp.txt`, no scratch file, no `.sdlc/`). |
| SEC-1 parse after regex check | Met | `Pattern.matches` guard before `Double.parseDouble` (`:517-521`); the regex has no nested quantifiers (no catastrophic backtracking). A very long digit string parses to `Infinity` and `MathUtil.sin` returns empty (`MU:21-23`). No try/catch added, none needed. |
| SEC-2 no eval/IO/process; no reflection in production code (PA-4) | Met | New production code has no reflection, file, network or process access. Reflection appears only in `UT:242-246`. |
| SEC-3 no logging, no secrets | Met | No logging added; test data are public math constants; this section holds no secrets. |
| SEC-4 no config reads | Met | No `application.yaml` or theme class change. |

### Design Review conditions

| Condition | Verdict | Evidence |
| --- | --- | --- |
| C-1 DR-1 decision recorded | Met | Option A recorded in the Implementation summary; no F1 fix in the diff. |
| C-2 Java 11 APIs only | Met by review; partial machine check | See CR-4. |
| C-3 Tier 2 rules | Met, with CR-2 and CR-5 | `assumeFalse(isHeadless())` at `UT:50`; null-safe `dispose()` only at `UT:78-85` (no `WINDOW_CLOSING`); frame from the private `window` field; `doClick(0)` at `UT:253,256`; each theme selected explicitly (`UT:219-224`), skipped if the combo is empty (`UT:216`); EDT comment at `UT:31-35`. |
| C-4 Tier 1 additions | Met | `1e-5`, `3.14159`, `-3.14159` (`MT:63-74`); `Double.MIN_VALUE` (`MT:50`); exact values only up to `1e6`; `1e12`, `-1e12`, `1e15`, `Double.MAX_VALUE` by invariants only (`MT:76-88`); `Math.PI` cases through `@MethodSource` (`MT:43-61`). |
| C-5 Verification commands and versions | Pending for the verify phase | Builder and reviewer both recorded JDK 27, Maven 3.9.9, surefire 3.2.5 and the surefire summaries; `MathUtilTest` is shown with 247 tests. |
| C-6 backspace row and manual DR-1 row | Met / pending | Backspace test `UT:162-169`. Manual MC-9 not run yet (verify phase). |
| C-7 no other listener touched, explanatory comment kept | Met | `git diff` shows no hunk in any other listener; comment at `CalculatorUI.java:516-517`. |
| C-8 edits only at the approved places | Met | Hunks: import (`:5`), field (`:55`), `initCalculatorTypeSelector` (`:142`, `:149`), button block (`:512-526`), `applyTheme` (`:576`, `:603`). Total 21 added lines, within the plan budget (about 22-25). `calculate` unchanged. |
| C-9 no commit, push, `.sdlc/artifacts` | Met | HEAD equals base SHA; `.sdlc/` absent; no staged changes. |

### Correctness, edge cases and security notes

- State handling: `sin` reads `go` and writes `addToDisplay` only on the success path (inside `ifPresent`), so
  every ignored case leaves all state untouched. The pending operation survives because the existing `=` and
  operator code re-reads the display. No new thread, no shared state.
- Regex guard: `5.` and `-0` match the regex and parse fine (`Double.parseDouble("5.")` is 5.0). Input that
  fails the regex never reaches `parseDouble`, so `NumberFormatException` is not reachable.
- Formatting: `BigDecimal.valueOf` avoids binary expansion; `-0.0` and results that round to zero become
  signum 0, which prints `0`; `toPlainString` prevents `E` output; no locale-dependent API is used.
  `MathUtilTest` expected values are literals, and the well-known ones (`sin 1`, `sin 0.5`, `sin 30`, `sin 100`,
  `sin 7`, `sin 1e6`) agree with standard tables, so the tests are not circular. Expected values were produced
  on JDK 27 and the large-angle cases use invariants only, as C-4 requires.
- Tiny and large values: `sin(1e-5)` gives `0.00001`, `sin(3.14159)` gives `0.0000026536`,
  `Double.MIN_VALUE` gives `0`, huge angles stay plain and in range. The F1 consequence after a following
  operator is the accepted limitation (CR-8).
- Test flakiness and headless risk: helper tests are deterministic and display-free; UI tests skip when
  headless; the full headless run is red only because of the unchanged `CalculatorUITest` (F4, pre-existing).
- Security: no new input channel (display is non-editable), no new dependency, no I/O or logging. No finding.
- Duplication: the new listener repeats the regex-plus-`go` guard idiom of `√`/`ln`, which the plan chose
  deliberately over refactoring existing buttons (NFR-2, A4). Not a defect.
- Dependency risk: none added (JDK plus already declared JUnit 5). Older `snakeyaml` and Jackson versions are
  pre-existing and untouched (DR-12).

### Implementation summary consistency

| Claim | Check |
| --- | --- |
| 21 added, 0 deleted in `CalculatorUI.java`; only listed paths changed | Confirmed (`git diff --numstat`, `git status --short`). |
| `MathUtilTest` 247, `CalculatorUISinTest` 17, `CalculatorUITest` 6, total 270, no failures | Confirmed by the reviewer's `mvn -B test`. |
| Headless run: 6 errors in `CalculatorUITest`, 17 skipped, 247 pass | Not re-run by the reviewer; consistent with the code (guard at `UT:50`, `CalculatorUITest` unchanged). |
| `pom.xml`, `README.md`, theme classes, `App.java` unchanged | Confirmed (no diff, not in `git status`). |
| New files use LF line endings | Not accurate: they are CRLF in the working tree (CR-3). No functional effect. |
| `CalculatorUI.java` kept CRLF | Consistent with the CRLF working tree and the clean `git diff --check`. |
| Java 11 only by review; manual checklist not run | Consistent (CR-4); MC-1..MC-10 are left to Verification. |
| 17 UI tests versus 16 plan rows | Explained (U-12 split in two); matches the file. |

### Recommendations before the PR

1. Optional: strengthen the ignored-input tests (CR-1) and the frame cleanup (CR-5). No blocker.
2. In Verification: run the manual checklist rows that tests cannot cover (MC-3 label legibility, MC-5 visual
   theme match, MC-9 accepted F1 limitation), and state "JDK 27 only; Java 11 by API review and a
   `--release 11` check of `MathUtil`". Consider `-Dmaven.compiler.release=11` for a wider check (CR-4).
3. In the PR: stage exactly the four paths by name (`CalculatorUI.java`, `MathUtil.java`, `MathUtilTest.java`,
   `CalculatorUISinTest.java`) and keep `userstory.md` out. Mention the accepted F1/F2/F3 limitations and that
   `sin` deliberately differs from `√`/`ln` in keeping a pending operation.

### Summary

The `sin` feature is correct, minimal and safe. `CalculatorUI.java` has 21 pure additions at the approved
places. `MathUtil` is a small, display-free helper. All Must requirements, the security requirements and
conditions C-1..C-9 are met. `mvn -B test` gave 270 tests, 0 failures, 0 errors, 0 skipped on JDK 27. The
accepted F1 limitation is documented and was correctly not fixed. Findings are minor or nit: some ignored-input
tests check the display and not internal state, one F2 characterisation test, a wrong line-ending note in the
Implementation summary (new files are CRLF), and Java 11 compliance proven only by review and a `--release 11`
check of `MathUtil`. **Verdict: APPROVE WITH COMMENTS.**

### Questions for the user

- Q5: Do you want CR-1 (state assertions for ignored `sin` presses) and CR-5 (safer frame cleanup) fixed before
  the PR, or accepted as they are?
- Q6: Is a run with `-Dmaven.compiler.release=11` in Verification acceptable, since no Java 11 runtime exists?

## Verification

Verifier: test-verifier. Date of run: 2026-12-18. All commands were run from the checkout root
`C:\Users\bennyjose_br\OneDrive - EPAM\Documents\CAPSTONE\claude-sdlc\Calculator` (Git Bash on Windows 11, desktop session).
Nothing was edited in the project, nothing was staged or committed, no branch was switched, `gh` was not used, `pom.xml`
was not changed, and nothing was written under `.sdlc/artifacts/` (the `.sdlc/` directory does not exist). Only this
section was added to `userstory.md`.

### Overall result: PASS WITH LIMITATIONS

All automated runs that were planned pass. The result is "with limitations" because (a) only JDK 27 exists, so nothing was run on a
Java 11 runtime, (b) no manual or visual GUI check was performed by this phase (MC-1..MC-10 are not run, see below), (c) no
coverage tool is configured, and (d) the accepted DR-1/F1 limitation and the pre-existing F4 headless failure remain. There is no
failing test caused by this change.

### Environment

| Item | Value |
| --- | --- |
| JDK | Java(TM) SE Runtime Environment 27+35-2325 (`java -version` reports "27", 2026-09-15). Only JDK 27 is available. |
| Maven | Apache Maven 3.9.9, runtime `C:\Program Files\Java\jdk-27` |
| maven-surefire-plugin | 3.2.5 (resolved by default, JUnit Platform provider auto-detected; no pin in `pom.xml`) |
| maven-compiler-plugin | 3.13.0 |
| Branch / HEAD | `feature/add-sin-function` / `2a459a169330e06d93548a7520e9dc6a2c93d1b1` (equals the base SHA, nothing committed) |
| Display | Desktop session (the UI tests ran, they were not skipped, in the non-headless runs) |

Maven prints JDK 27 warnings about restricted methods (`System::load` from jansi, `Unsafe::objectFieldOffset`, final field
mutation). They come from Maven's own libraries and are not related to the project.

### Commands, exit codes and results

All counts are from the surefire console summary of each run. Durations are the Maven "Total time" for the whole invocation, and
the per-class "Time elapsed" from surefire.

| # | Command (working dir = checkout root) | Exit | Tests run / Failures / Errors / Skipped | Duration |
| --- | --- | --- | --- | --- |
| 1 | `mvn -B test` | 0 | Total 270 / 0 / 0 / 0. `CalculatorUISinTest` 17/0/0/0 (2.403 s), `CalculatorUITest` 6/0/0/0 (0.341 s), `MathUtilTest` 247/0/0/0 (0.247 s). BUILD SUCCESS | 5.290 s |
| 2 | `mvn -B test -Dtest=MathUtilTest` | 0 | `com.houarizegai.calculator.util.MathUtilTest` 247/0/0/0 (0.547 s). Total 247/0/0/0. BUILD SUCCESS | 2.724 s |
| 3 | `mvn -B test -Dmaven.compiler.release=11` | 0 | Total 270 / 0 / 0 / 0. `CalculatorUISinTest` 17/0/0/0 (3.333 s), `CalculatorUITest` 6/0/0/0 (0.376 s), `MathUtilTest` 247/0/0/0 (0.330 s). BUILD SUCCESS | 7.462 s |
| 4a | `mvn -B test -Djava.awt.headless=true` | 1 | Total 270 / 0 / 6 / 17. `CalculatorUISinTest` 17/0/0/17 (0.089 s), `CalculatorUITest` 6/0/6/0 (0.461 s, 6 x `java.awt.HeadlessException`), `MathUtilTest` 247/0/0/0 (0.307 s). BUILD FAILURE | 3.147 s |
| 4b | `mvn -B test -Dtest=CalculatorUISinTest -Djava.awt.headless=true` | 0 | 17/0/0/17 (all skipped, none failed). BUILD SUCCESS | 2.505 s |
| 4c | `mvn -B test -Dtest=MathUtilTest -Djava.awt.headless=true` | 0 | 247/0/0/0. BUILD SUCCESS | 2.800 s |

Notes on each run:

1. Full run (C-5, T-7 step 3). All three classes appear in the surefire output with `Tests run` greater than 0, so F5 (silent zero-test
   build) did not occur. The counts equal the Implementation summary (6 + 247 + 17 = 270) and the reviewer's run.
2. `-Dtest=MathUtilTest` (C-5, T-2 DoD). `MathUtilTest` is shown in the output with 247 tests, 0 failures, 0 errors, 0 skipped.
3. Java 11 API-compliance check. `maven.compiler.release=11` was confirmed to reach the compiler (`mvn -X compile` shows
   `(s) release = 11`). Both `compile` and `testCompile` ran with it, so main and test sources (including `CalculatorUI.java`,
   `MathUtil.java`, `MathUtilTest.java`, `CalculatorUISinTest.java`) compile against the Java 11 API with no error. This closes CR-4 for the
   compile step. It is NOT a Java 11 runtime run: the tests still executed on JDK 27, and no Java 11 JVM was available.
4. Headless (F4, DR-8, R-3, IR-7):
   - 4a is red only because of `CalculatorUITest`, which is unchanged: all 6 of its cases error with `java.awt.HeadlessException`
     (6 occurrences in the log). This is the pre-existing F4, not a regression of this change. In the same run `MathUtilTest` passes
     247 of 247 and `CalculatorUISinTest` is skipped (17 skipped, 0 failed, 0 errors).
   - 4b confirms the new UI tests skip through `Assumptions` and do not fail when headless (exit 0).
   - 4c confirms `MathUtilTest` is independent of a display (exit 0, 247 passed).

Duration and counts are available. Coverage is not (see below).

### Scope check (T-7 step 6, C-8, C-9, NFR-7)

| Check | Command | Result |
| --- | --- | --- |
| Branch and HEAD | `git rev-parse --abbrev-ref HEAD`; `git rev-parse HEAD` | `feature/add-sin-function`; `2a459a169330e06d93548a7520e9dc6a2c93d1b1` (still the base SHA) |
| Status | `git status --short` | ` M src/main/java/com/houarizegai/calculator/ui/CalculatorUI.java`; `?? src/main/java/com/houarizegai/calculator/util/MathUtil.java`; `?? src/test/java/com/houarizegai/calculator/CalculatorUISinTest.java`; `?? src/test/java/com/houarizegai/calculator/util/` (contains only `MathUtilTest.java`, confirmed with `git ls-files --others --exclude-standard`); `?? userstory.md` |
| Diff size | `git diff --stat`; `git diff --numstat` | `CalculatorUI.java` only: 21 insertions, 0 deletions (`21 0`). |
| Whitespace | `git diff --check` | No output, exit 0 |
| `pom.xml`, `README.md` | `git diff --stat -- pom.xml README.md` | No diff (empty output). `pom.xml` is not in `git status`. |
| Staged files | `git diff --cached --name-only` | 0 files, nothing staged |
| Ignored files | `git status --short --ignored` | Only `target/` (ignored by `.gitignore`) |
| Stray files | untracked list above | No `cp.txt`, scratch file or other extra file. `.sdlc/` does not exist. |
| Tracked-file deletions in `CalculatorUI.java` | numstat | 0 deleted lines |

The four expected paths plus the intentionally untracked `userstory.md` are the only changes. `userstory.md` is to stay out of the
commit and the PR (Q3 decision recorded in the Implementation section).

### Coverage and unavailable metrics

- Code coverage: unavailable. `pom.xml` has no JaCoCo or Cobertura plugin (0 matches), and adding one would change `pom.xml`, which is out of
  scope. No coverage number is claimed.
- Mutation testing, static analysis: not configured, not run.
- Java 11 runtime execution: unavailable (only JDK 27 is installed). Covered only by the `--release 11` compile (run 3), by the reviewer's
  `javac --release 11` compile of `MathUtil.java`, and by the API review in the Code Review section.
- Visual / manual GUI checks: not possible for this agent, see the manual checklist section.

### Requirement traceability (FR / NFR / SEC to evidence)

Test names are the actual methods in `MathUtilTest` and `CalculatorUISinTest` (the UI class is `CalculatorUISinTest`, reported as "UT"). All
evidence is from the runs above on JDK 27; UI evidence is from run 1 and run 3 (desktop session), where all 17 UI tests passed.

| Requirement | Result | Evidence |
| --- | --- | --- |
| FR-1 button labelled `sin` | Verified (automated) | `sinButtonLooksLikeTheOtherButtons` (UT) passed; button text, tooltip, font, cursor and focus asserted. |
| FR-2 visible only in Scientific | Verified (automated) | `visibilityFollowsCalculatorType` (UT) passed (Standard, Scientific, Standard, Scientific). |
| FR-3 position, no overlap, not clipped | Verified (automated, geometry only) | `sinButtonHasExpectedBoundsAndDoesNotOverlap` (UT) passed: bounds, no intersection with other visible components, inside the content pane. Visual check MC-2 not run. |
| FR-4 same font/cursor/focus, themed in every theme | Verified (automated) | `sinButtonLooksLikeTheOtherButtons`, `sinButtonFollowsEveryTheme` (UT) passed (each theme in the combo, compared to the loader values and to `btnRoot`). Visual check MC-5 not run. |
| FR-5 sin of the display value | Verified | `sinReferenceValuesInRadians` (MathUtilTest, 9 rows) passed; UT `pendingAdditionSurvivesSin`, `sinOfEqualsResult`. |
| FR-6 radians, unit in tooltip | Verified | `30 -> -0.9880316241` in `sinReferenceValuesInRadians` (not 0.5); tooltip asserted in `sinButtonLooksLikeTheOtherButtons`. Hover check MC-4 not run. |
| FR-7 10 decimals HALF_UP, no E, no `-0` | Verified | `sinRoundsToWholeNumberWithoutNegativeZero` (pi, pi/2, -pi, -0.0, -1.2246467991473532E-16, MIN_VALUE), `sinOfTinyResultStaysPlainAndValid`, large-angle invariants, `formatDecimal` value rows, all passed. |
| FR-8 (as amended by PA-1) text written by `sin` is regex-valid | Verified, with the accepted limitation | Invariant sweep over 209 values plus the large-angle cases passed. The limitation after a later operator or `=` is DR-1/F1, recorded below as a known limitation, not a failure. |
| FR-9 new number after sin; nested sin | Verified | UT `nestedSin`, `typingAfterSinStartsNewNumber`; MathUtilTest nested row `0.8414709848 -> 0.7456241417`. |
| FR-10 pending operation survives | Verified | UT `pendingAdditionSurvivesSin` (`2 + 1 sin =`), `sinThenOperatorUsesSinResult`, `sinAfterMultiplicationByZero`. |
| FR-11 non-plain display ignored, no exception | Verified (display text only, see CR-1) | UT `sinIgnoredWhenDisplayIsNotAPlainNumber` (NaN, 1.0E30, -Infinity), `sinIgnoredOnInfinityAndClearResets`; MathUtilTest non-finite rows return `Optional.empty()`. Internal state is asserted only indirectly (CR-1, accepted by the user). |
| FR-12 ignored when `go` is false | Verified | UT `sinIgnoredRightAfterOperatorAndPendingOperationKept` (`5 + sin`, then `3 =` gives 8). |
| FR-13 `C` and backspace | Verified | UT `clearResetsSinResultAndNextSinIsFresh`, `backspaceAfterSinEditsTheText`. |
| FR-14 other behaviour unchanged | Verified | `CalculatorUITest` 6/6 pass unchanged (run 1, run 3); UT `squareRootBehaviourIsUnchanged`, `squareRootStillReplacesPendingOperation` (F2 characterisation, CR-2 accepted); diff has 0 deleted lines and does not touch `calculate`. |
| FR-15 testable helper without a window | Verified | `MathUtilTest` runs headless (run 4c, 247 passed). |
| NFR-1 Java 11, no new dependency, no `pom.xml` change | Partly verified | `pom.xml` unchanged; compile with `--release 11` passed (run 3). No Java 11 runtime run (unavailable). |
| NFR-2 style, no refactor | Verified by review | Code Review section, 21 added and 0 deleted lines. Not a test. |
| NFR-3 tests added, existing pass, UI tests skip headless | Verified | Runs 1, 4a, 4b. |
| NFR-4 performance | Not tested | Single `Math.sin` call; the 17 UI tests ran in 2.4 s including window creation. No benchmark was run. |
| NFR-5 README | Verified | No `README.md` diff. |
| NFR-6 accessibility tooltip | Verified (automated) | Tooltip assertion in `sinButtonLooksLikeTheOtherButtons`. |
| NFR-7 repository hygiene | Verified | Scope check above. |
| SEC-1 parse after regex check | Verified by review plus tests | Guard order in the listener; ignored-input tests passed; no exception in any run. |
| SEC-2 no eval/IO/process, no production reflection (PA-4) | Verified by review | Not a test. Reflection exists only in `CalculatorUISinTest`. |
| SEC-3 no logging, no secrets | Verified by review | Not a test. No secrets were written to this section or to the logs. |
| SEC-4 no config reads changed | Verified | No diff to `application.yaml` or theme classes (scope check). |

### Gherkin sample values against the test results

Every sample value in the acceptance criteria is asserted as a literal (not computed by `MathUtil`) in a test that passed on JDK 27.

| Gherkin sample | Where asserted | Result |
| --- | --- | --- |
| `0 -> 0` | `MathUtilTest.sinReferenceValuesInRadians` | Matches |
| `1 -> 0.8414709848` | same | Matches |
| `0.5 -> 0.4794255386` | same | Matches |
| `3.141592653589793 -> 0` (pi) | `sinRoundsToWholeNumberWithoutNegativeZero` using `Math.PI` | Matches |
| `1.5707963267948966 -> 1` (pi/2) | same, `Math.PI / 2` | Matches |
| `-1 -> -0.8414709848` | `sinReferenceValuesInRadians` | Matches |
| `-0 -> 0` | same method, `-0.0` | Matches (helper level; "typed -0" through the button is not separately driven) |
| `30 -> -0.9880316241` | `sinReferenceValuesInRadians` | Matches (radians, not 0.5) |
| `100 -> -0.5063656411` | same | Matches |
| `1000000 -> -0.3499935022` | same | Matches |
| 1000000000000 gives a plain decimal in [-1, 1], no `E` | large-angle invariant tests (`1e12`, `-1e12`, `1e15`, `Double.MAX_VALUE`) | Passes the invariants. No exact value is asserted by design (C-4). The Architecture value `-0.6112387024` for 1e12 was not re-asserted. |
| `1 sin + 1 =` gives `1.8414709848` | UT `sinThenOperatorUsesSinResult` | Matches |
| `2 + 1 sin =` gives `2.8414709848` | UT `pendingAdditionSurvivesSin` | Matches |
| `3 * 0 sin =` gives `0` | UT `sinAfterMultiplicationByZero` | Matches |
| nested `1 sin sin` gives `0.7456241417` | UT `nestedSin`, MathUtilTest nested row | Matches |
| `sin` then type `5` gives `5` | UT `typingAfterSinStartsNewNumber` | Matches |
| `3 + 4 =` then `sin` gives `0.6569865987` | UT `sinOfEqualsResult`, MathUtilTest row `7` | Matches |
| `5 +` then `sin` unchanged | UT `sinIgnoredRightAfterOperatorAndPendingOperationKept` | Matches |
| `Infinity`, `NaN`, `1.0E30` ignored | UT `sinIgnoredWhenDisplayIsNotAPlainNumber`, `sinIgnoredOnInfinityAndClearResets` | Matches (`-Infinity` also covered) |
| `1 / 0 =`, `sin`, `C` gives `0` | UT `sinIgnoredOnInfinityAndClearResets` | Matches |
| `C` clears a sin result | UT `clearResetsSinResultAndNextSinIsFresh` | Matches |
| themed in each theme | UT `sinButtonFollowsEveryTheme` | Matches |
| `9 √` gives `3` | UT `squareRootBehaviourIsUnchanged` | Matches |

No Gherkin sample value disagreed with the JVM, so no expected value was changed. The Requirements note that sample values must be
re-verified on the build JDK: they were, on JDK 27 only. They were not checked on JDK 11 to 18 (R-5, pre-JDK 19 `Double.toString`
differences are not expected to change 10-decimal results, but that was not run).

### Known limitations (accepted, not failures)

- DR-1 / F1 (user decision Option A): a non-zero sin result below 0.001 in magnitude (for example `3.14159 sin` showing
  `0.0000026536`) followed by `+ - * / % ^` or `=` is re-rendered by the existing code as scientific notation (`2.6536E-6`), which the regex
  rejects, so all buttons do nothing until `C`. This is pre-existing behaviour of the shared re-render code and was deliberately not
  fixed and not asserted. The helper-level tests do assert that `sin` itself writes a plain, regex-valid string for such inputs. The
  manual row MC-9 was not run, so the end-to-end symptom was not observed by this phase; it is taken from DR-1 (reproduced by the design reviewer on a
  temp copy) and from the code.
- F2 (`2 + 9 √ =` gives 3), F3 (`C` does not reset `go` or `addToDisplay`), backspace into a lone `-` (DR-12): pre-existing, untouched.
- F4: `CalculatorUITest` cannot run headless (6 `HeadlessException` errors in run 4a). Pre-existing and unchanged.
- DR-2: sums after `sin` can show binary artefacts or exceed the 350 px display. Informational, not asserted.
- Windows line endings: the working tree files are CRLF; `core.autocrlf=true` normalises on `git add`. `git diff --check` is clean (CR-3).

### Manual checklist (T-8), MC-1..MC-10

Not run. This agent cannot see or operate a GUI, so no visual or manual check was performed and none is claimed. The only evidence
cited is automated UI-level evidence from `CalculatorUISinTest` (non-headless runs 1 and 3, all 17 passed). It checks component state and
geometry, not pixels.

| ID | Status | Reason and automated evidence that partly covers it |
| --- | --- | --- |
| MC-1 Standard start, no `sin` visible | Not run (manual) | Partial automated: `visibilityFollowsCalculatorType` asserts `isVisible()` states. |
| MC-2 Scientific, button placed under `ln`, not clipped | Not run (manual) | Partial automated: bounds 380/400/80/70, inside content pane, no overlap (`sinButtonHasExpectedBoundsAndDoesNotOverlap`). No visual confirmation. |
| MC-3 label fully readable at 28 pt | Not run (needs eyes) | No automated equivalent. DR-3 measured the text width (36 px in an 80 x 70 button) on a probe; that is the only evidence. Still open for a human. |
| MC-4 tooltip on hover | Not run (manual) | Tooltip text asserted in `sinButtonLooksLikeTheOtherButtons`. Hover rendering not observed. |
| MC-5 visual theme match | Not run (needs eyes) | Colours compared programmatically for each theme (`sinButtonFollowsEveryTheme`). Visual look not observed. |
| MC-6 typed values 30, 1, 0.5, 1000000 | Not run (manual) | Same values asserted at helper level (`MathUtilTest`). Not typed through the real window by hand. |
| MC-7 key sequences | Not run (manual) | Sequences driven through the real button listeners by `doClick(0)` in the UI tests (U-01..U-07 equivalents), all passed. |
| MC-8 `1/0=`, `sin`, `C`; `√`; mode switch | Not run (manual) | `sinIgnoredOnInfinityAndClearResets`, `squareRootBehaviourIsUnchanged`, `visibilityFollowsCalculatorType` passed. Mode switch with a sin result on screen is not separately asserted. |
| MC-9 F1 known limitation | Not run (manual) | Recorded as a known limitation from DR-1, see above. Not observed in the app by this phase. |
| MC-10 DR-2 informational look | Not run (manual) | Informational only. |

Open for the user: MC-3, MC-5 and MC-9 are the rows that need a person looking at the real app (T-8 launch instructions in the Implementation Plan).

### Conclusion

- Automated: 270 tests, 0 failures, 0 errors, 0 skipped on a desktop session with JDK 27, Maven 3.9.9, surefire 3.2.5. The same suite passes with
  `-Dmaven.compiler.release=11`. Headless: `MathUtilTest` (247) passes, `CalculatorUISinTest` skips (17), `CalculatorUITest` errors (6) with the
  pre-existing F4 `HeadlessException`.
- Scope: only the four expected paths changed plus untracked `userstory.md`; 21 additions and 0 deletions in `CalculatorUI.java`; no `pom.xml`
  change; nothing staged or committed; HEAD is the base SHA.
- Overall: PASS WITH LIMITATIONS (no Java 11 runtime, no manual or visual checks, no coverage tool, accepted DR-1/F1 and F4).
