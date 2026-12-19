package com.personal.bluegauge.pdf;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/** Processes PDF bulletins with the dam table layout used by the backend parser. */
public final class PdfBulletinProcessor implements BulletinProcessor {
    private static final String PAGE_BREAK = "\f";
    private static final Pattern FILENAME = Pattern.compile("[0-9]{8}_Bulletin_Daily\\.(?:pdf|doc)");
    private static final DateTimeFormatter FILENAME_DATE =
            DateTimeFormatter.ofPattern("ddMMuuuu", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);

    private static final Pattern DAM_ROW = Pattern.compile(
            "^\\s*(?:(?<number>\\d+)\\s+)?(?<basin>БД(?:ДР|ЧР|[ИЗ]БР?))(?:\\s+(?<data>.*))?$");
    private static final Pattern DAILY_DATA_UNAVAILABLE = Pattern.compile("(?U)\\bне\\b.*?\\bежедневна\\b");
    private static final Pattern DECIMAL_COLUMN = Pattern.compile("(?<!\\S)\\d+[,.]\\d+(?=\\s|$)");

    @Override
    public List<Bulletin> process(String filename, InputStream document) {
        Objects.requireNonNull(filename, "filename");
        Objects.requireNonNull(document, "document");
        LocalDate date = parseDate(filename);

        try (PDDocument pdf = Loader.loadPDF(document.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(3);
            stripper.setEndPage(7);
            stripper.setPageEnd("\n" + PAGE_BREAK + "\n");

            List<Bulletin> readings = parseReadings(date, stripper.getText(pdf));
            if (readings.isEmpty()) {
                throw new IllegalArgumentException("No dam readings found in " + filename);
            }
            return List.copyOf(readings);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to read PDF bulletin " + filename, e);
        }
    }

    private List<Bulletin> parseReadings(LocalDate date, String text) {
        List<Bulletin> readings = new ArrayList<>();
        String[] lines = text.lines().toArray(String[]::new);
        for (int index = 0; index < lines.length; index++) {
            Matcher row = DAM_ROW.matcher(lines[index]);
            if (!row.matches()) {
                continue;
            }
            boolean numbered = row.group("number") != null
                    || (index >= 2 && isDigit(lines[index - 2].strip()) && isDigit(lines[index - 1].strip()));
            StringBuilder data = new StringBuilder(Objects.toString(row.group("data"), "").strip());

            if (!row.group("basin").endsWith("Р") && data.isEmpty() && index + 1 < lines.length) {
                String suffix = lines[index + 1].strip();
                if (suffix.equals("Р") || suffix.startsWith("Р ")) {
                    if (index > 0) {
                        numbered |= isRowNumber(lines[index - 1].strip());
                    }
                    data.append(suffix.substring(1).strip());
                    index++;
                }
            }
            if (data.isEmpty()) {
                index = appendWrappedNameAndColumns(data, lines, index);
            }
            index = appendSplitVolume(data, lines, index);
            while (index + 1 < lines.length && !endsWithTrend(data)
                    && continuesColumns(data, lines[index + 1].strip())) {
                data.append(' ').append(lines[++index].strip());
            }

            completeNameAcrossPage(data, lines, index + 1);
            Bulletin reading = parseDam(date, data.toString(), numbered);
            if (reading != null) {
                readings.add(reading);
            }
        }
        return readings;
    }

    private int appendWrappedNameAndColumns(StringBuilder data, String[] lines, int index) {
        while (index + 1 < lines.length) {
            String fragment = lines[index + 1].strip();
            if (fragment.isEmpty() || startsDamRow(lines, index + 1)) {
                break;
            }
            int length = data.length();
            boolean startsWithMeasurement = DECIMAL_COLUMN.matcher(fragment).lookingAt();
            boolean afterHyphen = !startsWithMeasurement && length > 1 && data.charAt(length - 1) == '-'
                    && !Character.isWhitespace(data.charAt(length - 2));
            boolean lastLetter = fragment.length() == 1 && Character.isLowerCase(fragment.charAt(0))
                    && index + 2 < lines.length && DECIMAL_COLUMN.matcher(lines[index + 2].strip()).lookingAt();
            if (length > 0 && !afterHyphen && !lastLetter) {
                data.append(' ');
            }
            data.append(fragment);
            index++;
            if (DECIMAL_COLUMN.matcher(fragment).find() || DAILY_DATA_UNAVAILABLE.matcher(fragment).find()) {
                break;
            }
        }
        return index;
    }

    private void completeNameAcrossPage(StringBuilder data, String[] lines, int index) {
        Matcher measurement = DECIMAL_COLUMN.matcher(data);
        if (!measurement.find()) {
            return;
        }
        String prefix = data.substring(0, measurement.start()).stripTrailing();
        if (!prefix.endsWith("-")) {
            return;
        }

        String continuation = nameOnNextPage(lines, index);
        if (continuation.isEmpty()) {
            throw new IllegalArgumentException("Incomplete dam name: " + prefix);
        }
        data.insert(prefix.length(), continuation);
    }

    private String nameOnNextPage(String[] lines, int index) {
        int pageBreak = IntStream.range(index, lines.length)
                .filter(i -> PAGE_BREAK.equals(lines[i]) || !lines[i].isBlank())
                .findFirst()
                .orElse(-1);
        if (pageBreak < 0 || !PAGE_BREAK.equals(lines[pageBreak])) {
            return "";
        }

        int nextRow = IntStream.range(pageBreak + 1, lines.length)
                .takeWhile(i -> !PAGE_BREAK.equals(lines[i]))
                .filter(i -> startsDamRow(lines, i))
                .findFirst()
                .orElse(-1);
        if (nextRow < 0) {
            return "";
        }

        List<String> fragments = Arrays.stream(lines, pageBreak + 1, nextRow)
                .map(String::strip)
                .filter(line -> !isPageHeader(line))
                .toList();
        boolean validName = fragments.stream().allMatch(line -> Character.isLetter(line.codePointAt(0))
                && !DECIMAL_COLUMN.matcher(line).find());
        return validName ? String.join(" ", fragments) : "";
    }

    private boolean isPageHeader(String line) {
        return line.isEmpty() || isRowNumber(line) || line.startsWith("Ежедневен бюлетин")
                || line.startsWith("състоянието на водите");
    }

    private boolean startsDamRow(String[] lines, int index) {
        return IntStream.range(index, lines.length)
                .dropWhile(i -> isRowNumber(lines[i].strip()))
                .limit(1)
                .anyMatch(i -> DAM_ROW.matcher(lines[i]).matches());
    }

    private int appendSplitVolume(StringBuilder data, String[] lines, int index) {
        if (index + 3 >= lines.length || data.indexOf("%") >= 0 || !DECIMAL_COLUMN.matcher(data).find()) {
            return index;
        }

        String volumePrefix = lines[index + 1].strip();
        String lastDigit = lines[index + 2].strip();
        String remainingColumns = lines[index + 3].strip();
        if (DECIMAL_COLUMN.matcher(volumePrefix).matches() && isDigit(lastDigit)
                && remainingColumns.split("\\s+", 2)[0].endsWith("%")) {
            data.append(' ').append(volumePrefix).append(lastDigit).append(' ').append(remainingColumns);
            return index + 3;
        }
        return index;
    }

    private boolean isDigit(String text) {
        return text.length() == 1 && Character.isDigit(text.charAt(0));
    }

    private boolean isRowNumber(String text) {
        return !text.isEmpty() && text.length() <= 2 && text.chars().allMatch(Character::isDigit);
    }

    private boolean endsWithTrend(StringBuilder data) {
        return !data.isEmpty() && parseTrend(data.substring(data.length() - 1)) != null;
    }

    private boolean continuesColumns(StringBuilder data, String line) {
        if (line.isEmpty() || DAM_ROW.matcher(line).matches()) {
            return false;
        }
        String[] parts = line.split("\\s+", 2);
        if (parts[0].endsWith("%")) {
            return true;
        }
        if (DECIMAL_COLUMN.matcher(line).lookingAt()) {
            // A lone value after both percentage columns can be an unrelated total.
            return parts.length > 1 || data.indexOf("%") == data.lastIndexOf("%");
        }
        return line.startsWith("не ") || line.contains("ежедневна") || line.contains("приток")
                || line.contains("разход") || parseTrend(line.replace(" ", "")) != null;
    }

    private LocalDate parseDate(String filename) {
        if (!FILENAME.matcher(filename).matches()) {
            throw new IllegalArgumentException("Invalid bulletin filename: " + filename);
        }
        try {
            return LocalDate.parse(filename.substring(0, 8), FILENAME_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid bulletin date in filename: " + filename, e);
        }
    }

    private Bulletin parseDam(LocalDate date, String row, boolean numbered) {
        String[] columns = row.split("\\s+");
        Bulletin.Trend trend = parseTrend(columns[columns.length - 1]);
        int firstVolume = 0;
        while (firstVolume < columns.length && parseMeasurement(columns[firstVolume]) == null) {
            firstVolume++;
        }

        if (firstVolume == columns.length) {
            // Unnumbered basin headings have no measurements.
            if (!numbered) {
                return null;
            }
            Matcher notice = DAILY_DATA_UNAVAILABLE.matcher(row);
            if (notice.find() && notice.start() > 0) {
                return new Bulletin(date, damName(row.substring(0, notice.start()).strip()), null, null, null, trend);
            }
            throw new IllegalArgumentException("No measurements found in dam row: " + row);
        }

        String name = damName(String.join(" ", Arrays.copyOfRange(columns, 0, firstVolume)));
        BigDecimal volume = measurementAt(columns, firstVolume + 2);
        if (volume == null) {
            throw new IllegalArgumentException("Invalid present volume for dam " + name);
        }

        try {
            int level = volume.scaleByPowerOfTen(6).intValueExact();
            int flowStart = flowStart(columns, firstVolume);
            Integer inflow = flowAt(columns, flowStart);
            Integer outflow = flowAt(columns, flowStart + 1);
            return new Bulletin(date, name, level, inflow, outflow, trend);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Measurement cannot be represented in the required units for dam " + name, e);
        }
    }

    private String damName(String cell) {
        String name = cell.replaceAll("\\s+", " ");
        int annotation = name.indexOf(" - за рез.");
        return annotation < 0 ? name : name.substring(0, annotation);
    }

    private int flowStart(String[] columns, int firstVolume) {
        int percentageColumns = 0;
        for (int index = firstVolume; index < columns.length; index++) {
            if (columns[index].endsWith("%") && ++percentageColumns == 2) {
                return index + 1;
            }
        }
        return firstVolume + 6;
    }

    private Integer flowAt(String[] columns, int index) {
        BigDecimal flow = measurementAt(columns, index);
        return flow == null ? null : flow.scaleByPowerOfTen(3).intValueExact();
    }

    private BigDecimal measurementAt(String[] columns, int index) {
        return index < columns.length ? parseMeasurement(columns[index]) : null;
    }

    private BigDecimal parseMeasurement(String column) {
        try {
            return new BigDecimal(column.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Bulletin.Trend parseTrend(String column) {
        return switch (column) {
            case "↑" -> Bulletin.Trend.UP;
            case "↓" -> Bulletin.Trend.DOWN;
            case "~" -> Bulletin.Trend.SIDE;
            case "ʅ᷆", "ʅ", "᷆" -> Bulletin.Trend.OVERFLOW;
            default -> null;
        };
    }
}
