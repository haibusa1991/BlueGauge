/**
 * Package containing parser components for extracting dam data from daily bulletin PDFs.
 *
 * <p>Overview:
 * This package provides a small pipeline to extract and parse dam reporting rows from
 * official daily bulletin PDF documents into domain objects ({@link com.personal.bluegauge.core.components.parser.DamData}).
 *
 * <p>Public types:
 * <ul>
 *   <li>{@link com.personal.bluegauge.core.components.parser.DamData} - POJO holding dam name, current volume, inflow and outflow.</li>
 *   <li>{@link com.personal.bluegauge.core.components.parser.DamDataExtractor} - Component that extracts plain text from specific PDF pages
 *       and filters rows matching the bulletin's dam lines.</li>
 *   <li>{@link com.personal.bluegauge.core.components.parser.DamDataParser} - Component that converts a tokenized row into a {@code DamData}
 *       instance following the bulletin's column layout.</li>
 * </ul>
 *
 * <p>Input format and assumptions:
 * <ul>
 *   <li>PDF pages extracted: pages 4..7 (inclusive) by the current extractor.</li>
 *   <li>Rows of interest match a pattern like: optional leading index, known basin codes
 *       (e.g. БДДР, БДИБР, БДЗБР, БДЧР) and extracted data from the PDF document - current level,
 *       maximum level, fill percentage, etc. See raw PDF file for more info. </li>
 * </ul>
 *
 * <p>Parsing rules:
 * <ul>
 *   <li>Sanitize tokens by removing commas and percent signs before numeric parsing.</li>
 *   <li>Name is assembled by accumulating non-numeric tokens after the first two meta columns
 *       until the first numeric token is encountered.</li>
 *   <li>Present volume and optional inflow/outflow are read from fixed offsets relative to the
 *       discovered numeric token; missing or non-numeric inflow/outflow values are mapped to
 *       {@code null}.</li>
 * </ul>
 * <p>Usage example:
 * <pre>{@code
 * //inject DamDataExtractor as Spring component
 * @Autowired
 * private DamDataExtractor damDataExtractor;
 *  ...
 * PDDocument pdDocument = Loader.loadPDF(file);
 * List<DamData> dams = damDataExtractor.extract(pdDocument);
 * }
 * }</pre>
 *
 * @since 1.0
 */
package com.personal.bluegauge.core.components.parser;