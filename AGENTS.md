# Project Workflow Instructions

- **Always land worktree changes into `main` on the main repository:** Whenever you finish making and verifying changes in a worktree for this project, always commit your changes in the worktree and merge (fast-forward or merge) them into the `main` branch in the main repository (`/home/exu/Documents/PerpustakaanFreedomFix`). Ensure `/home/exu/Documents/PerpustakaanFreedomFix` stays checked out on `main`.
- **Google Docs editing (KKP report `1xHJZYOVgpoSjjKYavqgL5_kfck9cZPcrWoUlor4V2U4`):** In T3 Code threads, use the machine-local pre-authorized helper `~/.config/gdocs-mcp/gdocs.py` (`read`, `get`, `replace`, `update`) instead of browser automation unless browser tools are requested. Never store OAuth secrets or tokens inside this repository.

## KKP Report Formatting Specification (`KKP FINAL DRAFT 1`, tab `t.0`)

Preserve these formatting rules when editing the live Google Doc or syncing [KKP FINAL DRAFT 1(1).docx](KKP/KKP%20FINAL%20DRAFT%201%281%29.docx):

### Page Setup & Sections
- **Paper size:** A4 (`595.28 pt × 841.89 pt` / `210 mm × 297 mm`).
- **Margins (all sections):** Top `113.4 pt` (`4 cm`), Left `113.4 pt` (`4 cm`), Bottom `85.05 pt` (`3 cm`), Right `85.05 pt` (`3 cm`), Header `35.4 pt` (`1.25 cm`).
- **Section 1 (Cover through `DAFTAR LAMPIRAN`):** Footer `25 pt`, blank footer (`kix.hf0`, no page number shown).
- **Section 2 (`BAB I PENDAHULUAN` through `LAMPIRAN`, split by `NEXT_PAGE` section break):** Footer `35.4 pt` (`1.25 cm`), Arabic page numbers starting at `1`, `CENTER` aligned, `Times New Roman` `12 pt` (`kix.hf1`).

### Typography & Paragraph Layout
- **Default body (`NORMAL_TEXT`):** `Times New Roman`, `12 pt`, regular (`weight: 400`), black (`rgbColor: {}`).
- **Body prose (`BAB I`–`BAB V`):** `JUSTIFIED` alignment, `lineSpacing: 150` (1.5 spacing), `spaceAbove: 0 pt`, `spaceBelow: 0 pt`, first-line indent `36 pt` (`~1.27 cm`) for standalone prose paragraphs.
- **Hierarchical indentation (`28.35 pt` = `1.0 cm` increments):**
  - Level 0 (`UPPER_ALPHA` `A.`, `B.`, `C.` — `HEADING_2`): `indentFirstLine: 0 pt`, `indentStart: 28.35 pt` (`1 cm`).
  - Level 1 (`DECIMAL` `1.`, `2.`): `indentFirstLine: 28.35 pt` (`1 cm`), `indentStart: 56.7 pt` (`2 cm`).
  - Level 2 (`ALPHA` `a.`, `b.`): `indentFirstLine: 56.7 pt` (`2 cm`), `indentStart: 85.05 pt` (`3 cm`).
  - Level 3 (`DECIMAL` `1)`, `2)`): `indentFirstLine: 85.05 pt` (`3 cm`), `indentStart: 113.4 pt` (`4 cm`).
  - Continuation/explanatory paragraphs under a subsection match its parent indent; `KATA PENGANTAR` numbered items use `indentFirstLine: 18 pt`, `indentStart: 36 pt`.

### Headings, Captions & Figures
- **`HEADING_1` (Chapters & front/back matter: `KATA PENGANTAR`, `DAFTAR *`, `BAB I`–`BAB V`, `DAFTAR PUSTAKA`, `LAMPIRAN`):** `Times New Roman`, `14 pt`, **bold**, `CENTER` aligned, `lineSpacing: 150`, `keepWithNext: true`, black.
- **`HEADING_2` (Subsections `A.`, `B.`, ...):** `Times New Roman`, `12 pt`, **bold**, `START` aligned, `lineSpacing: 150`, `keepWithNext: true`, `indentStart: 28.35 pt`, black.
- **`HEADING_4` (`Lampiran 1`–`3`):** Paragraph text runs explicitly set to `Times New Roman`, `12 pt`, **bold**, `italic: false`, black, `lineSpacing: 150` (overrides the italic-blue `HEADING_4` named style).
- **`HEADING_5` (Figure captions `Gambar X.Y ...`):** `CENTER` aligned, `lineSpacing: 150`, `Times New Roman` `12 pt`, text color explicitly set to black (`rgbColor: {}`). Keep `HEADING_5` so Google Docs TOC/Daftar Gambar stays auto-updatable.
- **`HEADING_6` (Table captions `Tabel 1`–`4`, `Tabel 3.1`, `Tabel 4.1`):** `Times New Roman` `12 pt`, text color explicitly set to black (`rgbColor: {}`); `DAFTAR SIMBOL` table captions use `CENTER` alignment, `spaceAbove: 12 pt`, `spaceBelow: 6 pt`, `keepWithNext: true`. Keep `HEADING_6` for `DAFTAR TABEL` auto-updates.
- **Images & source lines:** Inline images are `CENTER` aligned (`NORMAL_TEXT`), followed by `HEADING_5` caption and `CENTER`-aligned `Sumber : Dokumen Pribadi` (`NORMAL_TEXT`, `Times New Roman` `12 pt`, `lineSpacing: 150`).

### Tables
- **Cover member table (`8×2`):** Solid black borders, cell padding `2 pt` top/bottom and `3 pt` left/right, vertical alignment `MIDDLE`.
- **`DAFTAR SIMBOL` tables (`4` tables, `4` cols):** Header row shaded `#D9D9D9` (`rgb(0.851, 0.851, 0.851)`), `11 pt` bold centered header, `11 pt` body cells, vertical alignment `MIDDLE`.
- **Specification tables (`Tabel 3.1`, `Tabel 4.1`, `4` cols):** Header row shaded `#D9D9D9` (`rgb(0.851, 0.851, 0.851)`), `10.5 pt` bold centered header, `10.5 pt` body cells, `lineSpacing: 115`.
