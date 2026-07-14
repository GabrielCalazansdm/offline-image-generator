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
- **Swing GUI** — load standings into an editable table (reorder, add/remove,
  fix OCR mismatches), preview, and generate; or run headless from the CLI.

## Requirements

- Java 21+
- Maven 3.6+
- [Tesseract OCR](https://github.com/tesseract-ocr/tesseract) installed
  locally, only if you plan to read standings from a screenshot/photo instead
  of a `.tdf` file. On Windows the default install path
  (`C:\Program Files\Tesseract-OCR\tessdata`) is detected automatically;
  otherwise set the `TESSDATA_PREFIX` environment variable to your
  `tessdata` folder.

## Building

```bash
mvn package
```

This produces a shaded (fat) jar at `target/vgc-topcut.jar`.

## Usage

### GUI

Run with no arguments to launch the Swing GUI:

```bash
java -jar target/vgc-topcut.jar
```

1. Pick the **PDFs folder** (one "Team List (For Opponents)" PDF per player)
   and the **Standings** file (a `.tdf` export or a standings screenshot),
   then click **Load Standings**.
2. Review/edit the standings table — fix any rows OCR couldn't confidently
   resolve, or reorder/add/remove rows as needed.
3. Fill in tournament name, format, date, tournament type, and division.
4. Click **Generate Image** to render the PNG, then **Open Output Folder**
   to view it.

Use **Prefetch All Sprites** to download every Pokemon/item sprite ahead of
time so future runs don't need network access.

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
├── gui/                       # Swing GUI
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

## Credits

This project is a reimplementation inspired by the original VGC top-cut
generator at [generator.joaoabel.pt](https://generator.joaoabel.pt/)
([original repo](https://github.com/joaomlsantos/vgc-topcut-image-generator)),
created by **@Pocket_Rotom** and **@ProjectHawke**. Many thanks to them for
the original concept and design.

## License

[MIT-0](LICENSE) (MIT No Attribution).
