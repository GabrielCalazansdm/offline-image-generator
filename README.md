# VGC Top Cut Image Generator

A Java desktop tool for generating top-cut standings graphics for Pokemon VGC
tournaments. It matches players' final standings against their official
"Team List (For Opponents)" PDFs and renders a branded top-cut image showing
each player's rank, record, and team.

## Features

- **Team parsing** — reads Pokemon VGC "Team List (For Opponents)" PDFs
  (species, item, ability, nature, moves) for every player in a folder.
- **Standings input, three ways:**
  - A tournament `.tdf` file (TOM/RK9 Swiss export).
  - A pre-filled `--standings-json` draft from a previous OCR run.
  - OCR of a standings screenshot/photo (via Tesseract), with fuzzy name
    matching against the loaded PDF teams.
- **Image rendering** — composites a top-cut PNG from player names, records,
  Pokemon/item/Tera-type sprites, and tournament metadata (name, format,
  date, tournament type, division).
- **Sprite caching** — Pokemon and item sprites are fetched from
  [PokeAPI](https://github.com/PokeAPI/sprites) / ProjectPokemon /
  Pokemon Showdown and cached locally; a prefetch mode downloads the full
  sprite set (~3900 images) up front so later runs work offline.
- **Desktop GUI** — a modern light/dark interface (FlatLaf): load standings
  into an editable table (reorder, add/remove, fix OCR mismatches, incomplete
  rows highlighted in red), see a live preview, and generate; or run headless
  from the CLI.
- **Sessions** — save the whole form and standings table to a JSON file and
  reopen it later, including tournament name, format, date and type.

## Download

Get the latest build from the
[Releases](https://github.com/GabrielCalazansdm/offline-image-generator/releases)
page:

| File | What it is |
|---|---|
| `VGC-Topcut-<version>-windows-x64.zip` | **Standalone Windows app.** Unzip it anywhere and run `VGC-Topcut.exe`. It bundles its own Java runtime and the English OCR data, so you don't need to install Java or Tesseract. |
| `vgc-topcut-<version>.jar` | Cross-platform fat jar. Needs Java 21+ (`java -jar vgc-topcut-<version>.jar`). |
| `como-usar.md` | Step-by-step guide in Portuguese for non-technical users. |

Keep the unzipped folder somewhere you can write to (Desktop, Documents,
a USB drive, ...): downloaded sprites are cached inside it, so avoid
`C:\Program Files`.

## Requirements (to build or run the jar)

- Java 21+. Check with `java -version`. If it prints `1.8`, an older Java
  is first on your `PATH`; run the jar with the full path to Java 21 or
  reorder `PATH`.
- Maven 3.6+ (only to build).
- [Tesseract OCR](https://github.com/tesseract-ocr/tesseract) data, only if
  you read standings from a screenshot/photo instead of a `.tdf` file. The
  app looks for it in this order:
  1. the `TESSDATA_PREFIX` environment variable;
  2. a `tessdata` folder next to the jar (this is how the Windows app ships it);
  3. the usual install locations (`C:\Program Files\Tesseract-OCR\tessdata`,
     `/usr/share/tessdata`, Homebrew, ...).

## Building

```bash
mvn package
```

This produces a shaded (fat) jar at `target/vgc-topcut.jar`.

## Usage

### GUI

Run `VGC-Topcut.exe`, or the jar with no arguments:

```bash
java -jar target/vgc-topcut.jar
```

The window has a sidebar on the left (**Sources**, **Tournament**,
**Output**), the standings table and image preview in the middle, and the
two main actions at the top.

1. Under **Sources**, pick the **Team PDFs folder** (one "Team List (For
   Opponents)" PDF per player) and the **Standings** file (a `.tdf` export,
   a standings screenshot, or a saved `.json`), then click
   **1. Load Standings**.
2. Review the table. Row order is the final ranking. Rows missing a name or
   record are shown in red. Double-click a cell to edit it, and use
   ↑ ↓ + − to reorder, add or remove rows.
3. Under **Tournament**, check the name, format, date (defaults to today),
   type and division. Under **Output**, optionally pick the output PNG, a
   logo, the resolution and a transparent background.
4. Click **2. Generate Image**. The preview fits the panel; double-click it
   to open the full-size PNG.

The **More** menu holds the other actions:

- **Open Session (JSON)… / Save Session (JSON)…**: save or restore every
  field plus the table.
- **Open Output Folder**.
- **Rename PDFs by Player Name**.
- **Prefetch All Sprites…**: downloads every Pokemon/item sprite (~3900
  images) up front so later runs don't need network access.

The ☀/☾ button switches between the dark and light themes, and the choice
is remembered.

#### Filling the tournament fields from JSON

When the standings file is a `.json`, **Load Standings** also fills the
tournament fields it contains. Missing or empty keys leave the fields as
they are. A minimal file:

```json
{
  "tourName": "Semanal Dragon shop",
  "format": "VGC 2026 - Regulation M-B",
  "date": "03/07/2026",
  "tourType": "WEEKLY",
  "players": [
    { "name": "Player One", "record": "5-1" },
    { "name": "Player Two", "record": "4-2" }
  ]
}
```

Optional keys: `division`, `output`, `logo`, `pdfsDir`, `standings`,
`transparentBackground`, `scale`. **Save Session (JSON)…** writes this same
format.

### CLI (batch mode)

Passing any arguments switches to the headless `batchtopcut` command:

```bash
java -jar target/vgc-topcut.jar \
  --pdfs-dir path/to/pdfs \
  --standings path/to/standings.tdf \
  --tour-name "Semanal Dragon shop" \
  --format "VGC 2026 - Regulation M-B" \
  --date 03/07/2026 \
  --tour-type WEEKLY \
  --output topcut.png
```

Options:

| Option | Description |
|---|---|
| `--pdfs-dir` | Folder of per-player team PDFs (required) |
| `--standings` | Standings `.tdf` file or standings image (required) |
| `--standings-json` | Pre-filled standings draft JSON from a previous OCR run |
| `--tour-name` | Tournament name (required) |
| `--format` | Format, e.g. `"VGC 2026 - Regulation M-B"` (required) |
| `--date` | Date, e.g. `03/07/2026` (required) |
| `--tour-type` | Tournament type, default `WEEKLY` |
| `--division` | `junior`, `senior`, or `master` (auto-detected if omitted) |
| `--output`, `-o` | Output PNG path (default: `<tour-name>-top-cut.png`) |
| `--prefetch-all-sprites` | Downloads every Pokemon/item sprite, then exits |

Run `java -jar target/vgc-topcut.jar --help` for full CLI help.

## Project layout

```
src/main/java/com/vgctopcut/
├── Main.java                 # Entry point: GUI if no args, CLI otherwise
├── batchtopcut/               # Picocli CLI command and standings resolution
├── gui/                       # Swing GUI (FlatLaf)
├── parsing/
│   ├── pdf/                   # Team-list PDF parsing
│   ├── tdf/                   # .tdf (TOM/RK9) standings parsing
│   └── ocr/                   # Tesseract-based standings screenshot OCR
├── render/                    # Top-cut image composition
├── resources/                 # Sprite fetching/caching, messages
└── exceptions/
src/main/resources/            # Fonts, template images, sprite art, i18n messages
```

## Tests

```bash
mvn test
```

## Releasing

Pushing a tag that starts with `v` (for example `v1.2.0`) runs
`.github/workflows/release.yml`. You can also start it from the Actions tab
and type the tag. The workflow:

1. builds and tests the fat jar on Linux;
2. on Windows, packages it with `jpackage` into a standalone app (bundled
   Java runtime plus `tessdata/eng.traineddata`) and zips it;
3. creates the GitHub release with the jar, the Windows zip and
   `como-usar.md`.

```bash
git tag -a v1.2.0 -m "v1.2.0"
git push origin v1.2.0
```

jpackage needs a numeric version, so a suffix like `-beta` is dropped from
the app's internal version. The file names still use the full tag.

## Credits

This project is a reimplementation inspired by the original VGC top-cut
generator at [generator.joaoabel.pt](https://generator.joaoabel.pt/)
([original repo](https://github.com/joaomlsantos/vgc-topcut-image-generator)),
created by **@Pocket_Rotom** and **@ProjectHawke**. Many thanks to them for
the original concept and design.

## License

[MIT-0](LICENSE) (MIT No Attribution).
