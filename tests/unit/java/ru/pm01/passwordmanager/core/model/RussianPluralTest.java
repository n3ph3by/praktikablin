package ru.pm01.passwordmanager.core.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Регрессионные тесты к BUG-001: склонение счётчика записей. */
public class RussianPluralTest {

    @Test
    public void zeroAndManyUseGenitivePlural() {
        assertEquals("0 записей", RussianPlural.entries(0));
        assertEquals("7 записей", RussianPlural.entries(7));
        assertEquals("100 записей", RussianPlural.entries(100));
    }

    @Test
    public void oneUsesSingular() {
        assertEquals("1 запись", RussianPlural.entries(1));
        assertEquals("21 запись", RussianPlural.entries(21));
        assertEquals("101 запись", RussianPlural.entries(101));
    }

    @Test
    public void twoToFourUseFewForm() {
        assertEquals("2 записи", RussianPlural.entries(2));
        assertEquals("24 записи", RussianPlural.entries(24));
    }

    @Test
    public void elevenToFourteenAreExceptions() {
        assertEquals("11 записей", RussianPlural.entries(11));
        assertEquals("12 записей", RussianPlural.entries(12));
        assertEquals("14 записей", RussianPlural.entries(14));
        assertEquals("111 записей", RussianPlural.entries(111));
    }
}
