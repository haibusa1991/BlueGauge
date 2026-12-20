package com.personal.bluegauge.base;

import java.io.InputStream;
import java.util.List;

public interface BulletinProcessor {
    /**
     * Reads one bulletin, detecting the document format from its contents. The bulletin date
     * comes from the leading eight digits of the filename, interpreted as day, month, and
     * four-digit year and validated as a calendar date. For example,
     * {@code 21052020_Bulletin_Daily.pdf} gives {@code 2020-05-21}.
     *
     * <p>Include named dam entries with unavailable measurements and unnumbered entries that
     * report measurements. Represent a blank measurement or trend, or an explicit notice that
     * data is unavailable, as null. Exclude table headings and summary totals.
     * The DOC processor returns mapped dam codes and omits Кокаляне, which has no seeded code.
     *
     * @param filename required basename in the form {@code DDMMYYYY_Bulletin_Daily.pdf}
     *                 or {@code DDMMYYYY_Bulletin_Daily.doc}
     * @param document required stream positioned at the start of the bulletin. The processor
     *                 leaves it open and the caller closes it after processing.
     * @return a non-empty, immutable list containing one entry per dam row in source table order.
     *         Each entry has the date derived from the supplied filename.
     * @throws NullPointerException if the filename or document is null
     * @throws IllegalArgumentException if unable to process data
     */
    List<Bulletin> process(String filename, InputStream document);
}
