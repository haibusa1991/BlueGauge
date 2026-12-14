package com.personal.bluegauge.parser;

import com.personal.bluegauge.core.components.parser.DamData;
import com.personal.bluegauge.core.components.parser.DamDataParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DamParserTest {
    private final DamDataParser damParser = new DamDataParser();

    @Test
    public void parsesFullInfo(){

        String[] input ="1 БДДР Искър 655,252 87,200 531,097 81,05% 443,897 67,74% 31,916 8,727 ↑".split("\\s");

        DamData dam = damParser.parseDam(input);

        assertEquals("Искър", dam.getName());
        assertEquals(531097000, dam.getPresentVolume());
        assertEquals(31916000, dam.getInflow());
        assertEquals(8727000, dam.getOutflow());
    }

    @Test
    public void parsesFullInfoWhenNumberMissing(){

        String[] input ="  БДДР Искър 655,252 87,200 531,097 81,05% 443,897 67,74% 31,916 8,727 ↑".split("\\s+");

        DamData dam = damParser.parseDam(input);

        assertEquals("Искър", dam.getName());
        assertEquals(531097000, dam.getPresentVolume());
        assertEquals(31916000, dam.getInflow());
        assertEquals(8727000, dam.getOutflow());
    }

    @Test
    public void parsesFullInfoWithLongName(){

        String[] input ="1 БДИБР Голям Беглик-Широка поляна 86,091 7,242 77,314 89,80% 70,072 81,39% 2,980 0,798 ↑".split("\\s");


        DamData dam = damParser.parseDam(input);

        assertEquals("Голям Беглик-Широка поляна", dam.getName());
        assertEquals(77314000, dam.getPresentVolume());
        assertEquals(2980000, dam.getInflow());
        assertEquals(798000, dam.getOutflow());
    }

    @Test
    public void parsesWhenAlphabeticalInflux(){

        String[] input ="51 БДИБР Овчарица 62,452 31,025 42,230 67,62% 11,205 17,94% не се получава ежедневна".split("\\s");


        DamData dam = damParser.parseDam(input);

        assertEquals("Овчарица", dam.getName());
        assertEquals(42230000, dam.getPresentVolume());
        assertNull(dam.getInflow());
        assertNull(dam.getOutflow());
    }

    @Test
    public void parsesWhenInfluxMissing(){

        String[] input ="52 БДИБР Розов кладенец 20,400 13,268 18,816 92,24% 5,548 27,20% ↓".split("\\s");

        DamData dam = damParser.parseDam(input);

        assertEquals("Розов кладенец", dam.getName());
        assertEquals(18816000, dam.getPresentVolume());
        assertNull(dam.getInflow());
        assertNull(dam.getOutflow());
    }
}