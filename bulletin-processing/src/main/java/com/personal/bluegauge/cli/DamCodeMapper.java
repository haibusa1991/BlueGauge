package com.personal.bluegauge.cli;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class DamCodeMapper {
    private static final Pattern NAME_SEPARATORS = Pattern.compile("[^\\p{L}\\p{M}\\p{N}]+");

    private static final Map<String, String> CODES = Map.ofEntries(
            dam("Искър", "ISKA"),
            dam("Бели Искър", "BEIS"),
            dam("Среченска бара", "SRBA"),
            dam("Христо Смирненски", "HRSM"),
            dam("Йовковци", "YOVK"),
            dam("Ястребино", "YAST"),
            dam("Тича", "TICH"),
            dam("Камчия", "KAMC"),
            dam("Ясна поляна", "YAPO"),
            dam("Асеновец", "ASEN"),
            dam("Боровица", "BORO"),
            dam("Студена", "STUD"),
            dam("Дяково", "DYAK"),
            dam("Калин", "KALI"),
            dam("Карагьол", "KARA"),
            dam("Панчарево", "PANC"),
            dam("Огняново", "OGNY"),
            dam("Кула", "KULA"),
            dam("Рабиша", "RABI"),
            dam("Огоста", "OGOS"),
            dam("Сопот", "SOPO"),
            dam("Горни Дъбник", "GODA"),
            dam("Бели Лом", "BELO"),
            dam("Съединение", "SAED"),
            dam("Георги Трайков", "GETR"),
            dam("Порой", "PORO"),
            dam("Ахелой", "AHEL"),
            dam("Жребчево", "ZHRE"),
            dam("Малко Шарково", "MASH"),
            dam("Домлян", "DOML"),
            dam("Пясъчник", "PYAS"),
            dam("Тополница", "TOPO"),
            dam("Тракиец", "TRAK"),
            dam("Пчелина", "PCHE"),
            dam("Александър Стамболийски", "ALST"),
            dam("Копринка", "KOPR"),
            dam("Белмекен-Чаира", "BECH"),
            dam("Белмекен", "BELM"),
            dam("Чаира", "CHAI"),
            dam("Голям Беглик-Широка поляна", "GBSP"),
            dam("Голям Беглик", "GOBE"),
            dam("Широка поляна", "SHPO"),
            dam("Беглика", "BEGL"),
            dam("Тошков Чарк", "TOCH"),
            dam("Батак", "BATA"),
            dam("Доспат", "DOSP"),
            dam("Цанков камък", "TSKA"),
            dam("Въча", "VACH"),
            dam("Кричим", "KRIC"),
            dam("Кърджали", "KARD"),
            dam("Студен кладенец", "STKL"),
            dam("Ивайловград", "IVAY"),
            dam("Овчарица", "OVCH"),
            dam("Розов кладенец", "ROKL")
    );

    public static String codeFor(String damName) {
        String name = normalize(damName);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Expected a dam name");
        }

        String exact = CODES.get(name);
        if (exact != null) {
            return exact;
        }

        String compactName = name.replace(" ", "");
        List<String> matches = CODES
                .keySet()
                .stream()
                .filter(candidate -> candidate.replace(" ", "").equals(compactName)
                        || containsPhrase(name, candidate)
                        || containsPhrase(candidate, name))
                .map(CODES::get)
                .distinct()
                .sorted()
                .toList();

        return switch (matches.size()) {
            case 0 -> throw new IllegalArgumentException("No dam code for " + damName);
            case 1 -> matches.getFirst();
            default -> throw new IllegalArgumentException("Multiple dam codes for " + damName + ": " + String.join(", ", matches));
        };
    }

    private static boolean containsPhrase(String name, String phrase) {
        return (" " + name + " ").contains(" " + phrase + " ");
    }

    private static Map.Entry<String, String> dam(String name, String code) {
        return Map.entry(normalize(name), code);
    }

    private static String normalize(String name) {
        return NAME_SEPARATORS
                .matcher(name.toLowerCase())
                .replaceAll(" ")
                .strip();
    }
}
