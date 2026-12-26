# Bulletin processing module

**Module and expected data added.** Based on the bulletin processing request on the `bulletin-converter` branch.

## Acceptance criteria

- `bulletin-processing/` builds as a standalone Java 25 Maven JAR with no Spring, Hibernate or backend dependencies.
- Public, immutable DTOs carry the date derived from the bulletin filename and the ordered dam readings. Javadoc specifies level in m³, average daily flows in L/s, and which values may be absent.
- A public interface takes the bulletin filename and document stream, defines ownership of the stream, and documents successful output and classified failures for PDF and legacy Word `.doc` bulletins.
- The module has manually verified expected data for a representative PDF and DOC bulletin, with provenance for both sources.

## Module and public API

1. Add `bulletin-processing/pom.xml` as a sibling of `backend/pom.xml`. Use `com.personal:bluegauge-bulletin-processing:0.0.1-SNAPSHOT`, UTF-8 and Java 25 to match the backend. Set the compiler plugin version explicitly. The module needs only JDK types for this phase.
2. Add the public types under `bulletin-processing/src/main/java/com/personal/bluegauge/bulletin/`. Implement `Bulletin` and `DamReading` as Java records. Require a date and a non-empty reading list, reject null list elements, and copy the list so later changes to the caller's list cannot affect the bulletin. Require a non-blank dam name.

| Record | Component | Type | Meaning and nullability |
| --- | --- | --- | --- |
| `Bulletin` | `date` | `LocalDate` | Calendar date encoded in the bulletin filename. Required. |
| `Bulletin` | `readings` | `List<DamReading>` | Readings in source table order. Required. |
| `DamReading` | `damName` | `String` | Name as reported in the dam table. Required. |
| `DamReading` | `levelCubicMetres` | `BigDecimal` | Reported present volume in m³. Multiply the bulletin value in million m³ by 1,000,000. Null when unreported. |
| `DamReading` | `averageDailyInflowLitresPerSecond` | `BigDecimal` | Average daily inflow in L/s. Multiply the bulletin value in m³/s by 1,000. Null when unreported. |
| `DamReading` | `averageDailyOutflowLitresPerSecond` | `BigDecimal` | Average daily outflow in L/s. Multiply the bulletin value in m³/s by 1,000. Null when unreported. |

The model covers the three measurements in the existing [parser DTO](../../backend/src/main/java/com/personal/bluegauge/core/components/parser/DamData.java) plus the bulletin date. `BigDecimal` preserves the precision of source values. Preserve a reported zero as zero. Keep explicitly listed dams with unavailable measurements and named unnumbered rows with measurements. Exclude headings and summary totals. A 14 June 2021 bulletin explicitly lists a dam with no daily data, so all three measurements are individually nullable. [Ministry bulletin, page 5](https://www.moew.government.bg/static/media/ups/tiny/Daily%20Bulletin/14062021_Bulletin_Daily.pdf#page=5)

3. Add `BulletinProcessor` with `Bulletin process(String filename, InputStream document) throws BulletinProcessingException`. Accept a filename without directory components and a non-null stream positioned at the start of one document. Use the existing scraper convention `DDMMYYYY_Bulletin_Daily.pdf` or `DDMMYYYY_Bulletin_Daily.doc`. Interpret the leading eight digits as day, month and four-digit year, and validate the calendar date strictly. For example, `21052020_Bulletin_Daily.pdf` yields `2020-05-21`. Determine the document format from content. The caller owns and closes the stream. Return one complete bulletin or throw a checked `BulletinProcessingException` with a diagnostic message, an optional cause and a required `Reason` exposed by `getReason()`. [Existing scraper](../../backend/scraper.py)

| `BulletinProcessingException.Reason` | Condition |
| --- | --- |
| `INVALID_FILENAME` | The filename is blank, does not match the scraper convention, or encodes an invalid calendar date. |
| `UNSUPPORTED_FORMAT` | The content is neither PDF nor legacy Word `.doc`. |
| `IO_ERROR` | Reading from the supplied stream failed. |
| `INVALID_BULLETIN` | The input is empty, the document is damaged or unreadable, or the dam table cannot be read reliably. A malformed reported measurement is also invalid. |

Passing null for the filename or stream is a caller error and throws `NullPointerException`. A blank measurement cell or an explicit source note that data is unavailable is valid and maps to null.

4. Use [DamDataExtractor](../../backend/src/main/java/com/personal/bluegauge/core/components/parser/DamDataExtractor.java), [DamDataParser](../../backend/src/main/java/com/personal/bluegauge/core/components/parser/DamDataParser.java) and the bundled bulletin to identify the dam section and measurement columns. Treat the fixed page range, token offsets and comma stripping as details of the existing implementation. The requested scope is the standalone module, DTOs, interface and expected data. Concrete PDF and DOC processors and backend integration would be separate work.

## Implementation verification

Run `mvn -f bulletin-processing/pom.xml clean verify` and `mvn -f bulletin-processing/pom.xml dependency:tree`. Confirm the JAR contains the documented public API and depends only on the JDK. Manually check the records' required fields, immutable list, nullable measurements and handling of zero.

## Expected data

The two `*.expected.json` files under `bulletin-processing/src/test/resources/bulletins/` contain the filename-derived ISO `date` and readings in source table order. Each reading contains `damName`, `levelCubicMetres`, `averageDailyInflowLitresPerSecond`, `averageDailyOutflowLitresPerSecond` and `trend`. Use `UP`, `DOWN` and `SIDE` for an increase, decrease and steady level, `OVERFLOW` for a reported overflow, and null for an unreported trend. The expected data records trend directly from the source table. Exposing it on the Java API requires a separate contract change.

| Expected data | Source pages checked | Readings |
| --- | --- | ---: |
| `21052020_Bulletin_Daily.expected.json` | [Bundled 21 May 2020 PDF](../../backend/src/main/resources/bulletin.pdf), pages 4–7 | 54 |
| `30122025_Bulletin_Daily.expected.json` | [Ministry 30 December 2025 DOC](https://www.moew.government.bg/static/media/ups/tiny/Water%20Daily%20Bulletin/30122025_Bulletin_Daily.doc), pages 3–6 as rendered by LibreOffice Writer | 54 |

Both lists include two unnumbered entries with measurements. Table annotations and footnote markers are omitted from dam names, and parenthetical aliases are retained. The DOC reports no measurements for Кокаляне, so its level, flows and trend are null.

## Revision — one bulletin record per dam

**Proposed for approval.** Collapse the Java DTOs into one `Bulletin` record representing a single dam on the date encoded in the source filename.

1. In `Bulletin.java`, put `date`, `damName`, `levelCubicMetres`, `averageDailyInflowLitresPerSecond`, `averageDailyOutflowLitresPerSecond` and `trend` on the record. Require the date and a non-blank dam name. Preserve unreported values as null, level in m³ and flow in L/s. Treat the previously requested trend as part of the record and use a nested `Bulletin.Trend` enum with `UP`, `DOWN`, `SIDE` and `OVERFLOW`.
2. In `BulletinProcessor.java`, return `List<Bulletin>` from `process(String filename, InputStream document)`. Each record carries the same filename-derived date for that document. Document that a successful call returns a complete, non-empty, immutable list in source table order. Keep the existing input and error contract.
3. Remove `DamReading.java` after updating its callers. Run `mvn -f bulletin-processing/pom.xml clean verify` and manually check the record fields, required date and name, and representation of missing values and zero.
