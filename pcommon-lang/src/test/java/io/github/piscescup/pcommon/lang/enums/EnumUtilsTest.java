package io.github.piscescup.pcommon.lang.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnumUtilsTest {
    private enum Code {
        OK {}, Ok;

        @Override
        public String toString() {
            return "display";
        }
    }

    @Test
    void usesDeclaredNamesAndPrefersAnExactMatch() {
        assertEquals(Code.OK, EnumUtils.findByName(Code.class, "OK").orElseThrow());
        assertTrue(EnumUtils.findByName(Code.class, "display").isEmpty());
        assertTrue(EnumUtils.findByName(Code.class, "ok").isEmpty());
        assertTrue(EnumUtils.findByName(Code.class, null).isEmpty());
        assertTrue(EnumUtils.findByNameIgnoreCase(Code.class, null).isEmpty());
        assertTrue(EnumUtils.findByNameIgnoreCase(Code.class, "display").isEmpty());
        assertEquals(Code.Ok, EnumUtils.findByNameIgnoreCase(Code.class, "Ok").orElseThrow());
        assertEquals(Code.OK, EnumUtils.findByNameIgnoreCase(Code.class, "ok").orElseThrow());
    }

    @Test
    void checksOrdinalBounds() {
        assertTrue(EnumUtils.findByOrdinal(Code.class, -1).isEmpty());
        assertEquals(Code.Ok, EnumUtils.findByOrdinal(Code.class, 1).orElseThrow());
        assertTrue(EnumUtils.findByOrdinal(Code.class, 2).isEmpty());
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void requiresAnEnumDeclarationEvenWhenTheLookupWouldBeEmpty() {
        var declaration = Code.OK.getDeclaringClass();
        assertEquals(Code.OK, EnumUtils.findByName(declaration, "OK").orElseThrow());
        assertEquals(Code.OK, EnumUtils.findByNameIgnoreCase(declaration, "ok").orElseThrow());
        assertEquals(Code.OK, EnumUtils.findByOrdinal(declaration, 0).orElseThrow());

        for (Class type : new Class<?>[]{Code.OK.getClass(), Enum.class, String.class}) {
            assertThrows(IllegalArgumentException.class, () -> EnumUtils.findByName(type, "OK"));
            assertThrows(IllegalArgumentException.class, () -> EnumUtils.findByNameIgnoreCase(type, null));
            assertThrows(IllegalArgumentException.class, () -> EnumUtils.findByOrdinal(type, -1));
        }
        assertThrows(NullPointerException.class, () -> EnumUtils.findByName(null, null));
    }
}
