# Calculator
A very basic calculator application created using Java **Swing**. 

[![License MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

## Thank You!
Please ⭐️ this repo and share it with others

## Screenshots
|                Scientific / Dark                | Standard / Colored |
:------------------------------------------------:|:-------------------|
 ![Dark calculator screenshot](screenshots/scientific-dark.png) | ![Colored calculator screenshot](screenshots/standard-light.png)

## Requirements 🔧
* Java 11 or higher.

## Installation 🔌
1. Press the **Fork** button (top right the page) to save copy of this project on your account.

2. Download the repository files (project) from the download section or clone this project by typing in the bash the following command:

       git clone https://github.com/HouariZegai/Calculator.git
3. Imported it in Intellij IDEA or any other Java IDE.
4. Run the application :D

## Build and test 🧪
    mvn verify

Tests target the calculation engine only and never create a Swing window, so they run headless
(`java.awt.headless=true` is set for the test JVM in `pom.xml`). GitHub Actions runs the same
command on every push and pull request (`.github/workflows/ci.yml`, JDK 11).

## Architecture 🏗️
* `engine` - `CalculatorEngine`, a state machine with no Swing/AWT dependency (`ENTERING_NUMBER`, `OPERATOR_PENDING`, `SHOWING_RESULT`, `ERROR`).
* `engine.model` - `Result` (success with display text, or error with an `ErrorCode`) and `ErrorCode`.
* `engine.format` - `DisplayFormatter`: 15 significant digits, no trailing zeros, `.` as decimal separator, scientific notation for magnitudes >= 1e15 or < 1e-9.
* `ui` - `CalculatorUI`, a thin Swing layer that forwards button presses to the engine and shows the returned text.

## Error handling ⚠️
| Situation | Display |
|-----------|---------|
| Division or modulo by zero, `0^negative` | `Cannot divide by 0` |
| `√` of a negative number, `ln` of zero or a negative number, undefined power | `Invalid input` |
| Result too large for a double | `Overflow` |

After an error, `C` resets the calculator, and pressing a digit or `.` clears the error and starts a new number.
All other buttons are ignored until then.

## Contributing 💡
If you want to contribute to this project and make it better with new ideas, your pull request is very welcomed.
If you find any issue just put it in the repository issue section, thank you.
