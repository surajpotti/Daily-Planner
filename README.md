# Daily Planner (JavaFX)

Native desktop app. Data is stored as JSON in `~/.daily-planner/` (`todos.json`, `meetings.json`).

## Run from source
Needs JDK 17+ only (Maven is downloaded by the wrapper on first run).

    mvnw.cmd javafx:run        (Windows)
    ./mvnw javafx:run          (macOS / Linux)

## Package
### Runnable jar
    mvnw.cmd clean package
    java -jar target\daily-planner-fx-1.0.0.jar

The jar contains everything (JavaFX and Jackson). It is built for the operating system you build it on
(a jar built on Windows runs on Windows) and needs Java 17+ on the machine that runs it.

### Windows app (no Java needed to run it)
    package-windows.bat

Creates `dist\Daily Planner\Daily Planner.exe` with its own Java runtime. Copy the whole
`Daily Planner` folder anywhere, and pin or shortcut the .exe.

### Optional: a real installer (.exe / .msi)
Install the WiX Toolset (https://wixtoolset.org), then run jpackage with `--type exe` (or `msi`)
and `--win-shortcut --win-menu` instead of `--type app-image`.
