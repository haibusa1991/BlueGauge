package com.personal.bluegauge.doc;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;
import com.personal.bluegauge.converter.DamCodeMapper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableIterator;
import org.apache.poi.hwpf.usermodel.TableRow;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.IntStream;

/** Reads legacy Word bulletins using the expected dam table layout. */
public final class DocBulletinProcessor implements BulletinProcessor {
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("ddMMuuuu", Locale.ROOT);

    @Override
    public List<Bulletin> process(String filename, InputStream document) {
        LocalDate date = LocalDate.parse(filename.substring(0, 8), FILE_DATE);
        List<Bulletin> readings = new ArrayList<>();

        try (HWPFDocument word = new HWPFDocument(new ByteArrayInputStream(document.readAllBytes()))) {
            TableIterator tables = new TableIterator(word.getRange());
            while (tables.hasNext()) {
                Table table = tables.next();
                IntStream.range(0, table.numRows())
                        .mapToObj(table::getRow)
                        .filter(this::isDamRow)
                        .map(row -> toBulletin(date, row))
                        .filter(Objects::nonNull)
                        .forEach(readings::add);
            }
            return List.copyOf(readings);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to read DOC bulletin " + filename, e);
        }
    }

    private boolean isDamRow(TableRow row) {
        if (row.numCells() < 2) {
            return false;
        }
        String basin = text(row, 1);
        return basin.startsWith("БД") && !basin.equals("БД");
    }

    private Bulletin toBulletin(LocalDate date, TableRow row) {
        String damName = text(row, 2);
        if ("Кокаляне".equals(damName)) {
            return null;
        }
        Integer level = row.numCells() > 5 ? measurement(row, 5, 6) : null;
        // A shared notice replaces both flow cells in rows with unavailable flows.
        boolean hasSeparateFlows = row.numCells() == 12;
        Integer inflow = hasSeparateFlows ? measurement(row, 9, 3) : null;
        Integer outflow = hasSeparateFlows ? measurement(row, 10, 3) : null;
        if (level == null && inflow == null && outflow == null && text(row, 0).isEmpty()) {
            return null;
        }

        Bulletin.Trend trend = switch (text(row, row.numCells() - 1)) {
            case "↑" -> Bulletin.Trend.UP;
            case "↓" -> Bulletin.Trend.DOWN;
            case "~" -> Bulletin.Trend.SIDE;
            case "ʅ᷆" -> Bulletin.Trend.OVERFLOW;
            default -> null;
        };
        return new Bulletin(date, null, DamCodeMapper.codeFor(damName), level, inflow, outflow, trend);
    }

    private Integer measurement(TableRow row, int column, int decimalPlaces) {
        String value = text(row, column);
        return value.isEmpty() ? null : new BigDecimal(value.replace(',', '.')).movePointRight(decimalPlaces).intValueExact();
    }

    private String text(TableRow row, int column) {
        return row.getCell(column).text().replace("\u0007", "").replace('\u00a0', ' ').strip();
    }
}
