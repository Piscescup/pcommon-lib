package io.github.piscescup.pcommon.lang.reflect.external;

import io.github.piscescup.pcommon.lang.reflect.AccessPolicy;
import io.github.piscescup.pcommon.lang.reflect.Property;
import io.github.piscescup.pcommon.lang.reflect.PropertyUtils;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PropertyAccessTest {
    @Test
    void explicitAccessReadsPublicComponentsOnlyAndDoesNotChangeSubsequentLookups() {
        record Local(int id) {
            private String getSecret() {
                return "private";
            }
        }
        var properties = PropertyUtils.getReadableProperties(Local.class, AccessPolicy.DECLARED);
        assertEquals(List.of("id"), properties.stream().map(Property::name).toList());
        assertEquals(42, properties.getFirst().get(new Local(42)));
        assertTrue(PropertyUtils.getReadableProperties(Local.class).isEmpty());
        assertThrows(NullPointerException.class, () -> PropertyUtils.getReadableProperties(Local.class, null));
    }

    public static class Base {
        public String name = "public";
    }

    private static final class Hidden extends Base {
        public String getName() {
            throw new AssertionError("inaccessible getter");
        }

        public String getSecret() {
            throw new AssertionError("inaccessible getter");
        }
    }

    @Test
    void inaccessibleGettersCannotHideAnAccessiblePropertyOrEnablePrivateAccess() throws NoSuchFieldException {
        var properties = PropertyUtils.getReadableProperties(Hidden.class);
        assertEquals(List.of("name"), properties.stream().map(Property::name).toList());
        var name = PropertyUtils.findProperty(Hidden.class, "name").orElseThrow();
        assertEquals(Base.class.getField("name"), name.source());
        assertEquals("public", name.get(new Hidden()));
        assertTrue(PropertyUtils.findProperty(Hidden.class, "secret").isEmpty());
    }
}
