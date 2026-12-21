package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.dump.external.ExternalAccount;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DumpPropertiesTest {
    public record User(@DumpName("Display name") String name, int age, @DumpIgnore String secret) {
        @Override
        public String secret() {
            throw new AssertionError("ignored accessor");
        }
    }

    @Test
    void filtersByLogicalNameAndKeepsTheFirstOccurrenceOfEachInclusion() {
        var user = new User("Alice", 29, "hidden");
        var readers = DumpProperties.select(User.class,
            List.of("missing", "age", "secret", "name", "age"), Set.of());
        assertEquals(List.of("age", "name"), readers.stream().map(DumpProperties.Reader::name).toList());
        assertEquals(List.of("age", "Display name"), readers.stream().map(DumpProperties.Reader::label).toList());
        assertEquals(List.of("int", "String"), readers.stream().map(DumpProperties.Reader::typeName).toList());
        assertEquals(List.of(29, "Alice"), readers.stream().map(r -> r.accessor().get(user)).toList());
        assertThrows(UnsupportedOperationException.class, readers::clear);
        assertThrows(ClassCastException.class, () -> readers.getFirst().accessor().get("not a user"));
        assertTrue(DumpProperties.select(User.class, List.of("Display name", "age"), Set.of("age")).isEmpty());
    }

    @Test
    void combinesComponentAndExplicitAccessorAnnotationsForLocalRecords() {
        record Person(@DumpName("Component") String name, @DumpName("Hidden") String password, int age) {
            @Override
            @DumpName("Accessor")
            public String name() {
                return name;
            }

            @Override
            @DumpIgnore
            public String password() {
                throw new AssertionError("ignored accessor");
            }

            @Override
            @DumpName("Age")
            public int age() {
                return age + 1;
            }
        }
        var readers = DumpProperties.select(Person.class, List.of(), Set.of());
        assertEquals(List.of("Component", "Age"), readers.stream().map(DumpProperties.Reader::label).toList());
        assertEquals(21, readers.getLast().accessor().get(new Person("Alice", "hidden", 20)));
    }

    private static class Account {
        @DumpIgnore
        private String password;
        @DumpName("Alias")
        private String name;
        @DumpName("Field")
        public int score;
        @DumpName("  ")
        public int count;

        public String getPassword() {
            throw new AssertionError(password);
        }

        public String getName() {
            return name;
        }

        @DumpName("Getter")
        public int getScore() {
            return score + 1;
        }

        @DumpIgnore
        public boolean getReady() {
            return false;
        }

        public boolean isReady() {
            throw new AssertionError("ignored property");
        }

        @DumpIgnore
        public String getName(int index) {
            throw new AssertionError(index);
        }

        @DumpIgnore
        public static String getCount() {
            throw new AssertionError("static method");
        }
    }

    @Test
    void inspectsBackingFieldsAndHonorsIgnoreAcrossCompetingGetters() {
        var account = new Account();
        var readers = DumpProperties.select(Account.class, List.of(), Set.of());
        assertEquals(List.of("count", "Alias", "Getter"), readers.stream().map(DumpProperties.Reader::label).toList());
        assertNull(readers.get(1).accessor().get(account));
        assertEquals(1, readers.getLast().accessor().get(account));
    }

    private interface Sensitive {
        @DumpIgnore
        String getToken();
    }

    private interface SensitiveAccessor {
        @DumpIgnore
        String token();
    }

    @Test
    void suppressesRecordComponentsWhenAnAlternateOrInheritedGetterIsIgnored() {
        record Direct(@DumpName("Key") String token) {
            @DumpIgnore
            public String getToken() {
                throw new AssertionError("ignored getter");
            }
        }
        record Inherited(String token) implements Sensitive {
            @Override
            public String getToken() {
                return token;
            }
        }
        record SameName(String token) implements SensitiveAccessor {
            @Override
            public String token() {
                throw new AssertionError("ignored accessor");
            }
        }
        for (var type : List.of(Direct.class, Inherited.class, SameName.class)) {
            assertTrue(DumpProperties.select(type, List.of("token"), Set.of()).isEmpty(), type::getName);
        }
    }

    @Test
    void matchesOnlyConventionalGetterNamesAndKeepsLiteralComponentNames() {
        record Names(@DumpIgnore int getId, int id, String URL, String uRL, boolean active, Boolean ready,
                     String away) {
            @DumpIgnore
            public String getURL() {
                return URL;
            }

            @DumpIgnore
            public boolean isActive() {
                return active;
            }

            @DumpIgnore
            public Boolean isReady() {
                return ready;
            }

            @DumpIgnore
            public String getaway() {
                return away;
            }

            @DumpIgnore
            public int get() {
                return id;
            }
        }
        var readers = DumpProperties.select(Names.class, List.of(), Set.of());
        assertEquals(List.of("id", "uRL", "ready", "away"), readers.stream().map(DumpProperties.Reader::name).toList());
    }

    @Test
    void prefersTheComponentLabelAndThenTheBooleanGetterLabel() {
        record Labels(@DumpName("Component") String token, boolean active) {
            @DumpName("Alternate")
            public String getToken() {
                return token;
            }

            @DumpName("Boolean")
            public boolean isActive() {
                return active;
            }

            @DumpName("Standard")
            public boolean getActive() {
                return active;
            }
        }
        var readers = DumpProperties.select(Labels.class, List.of(), Set.of());
        assertEquals(List.of("Component", "Boolean"), readers.stream().map(DumpProperties.Reader::label).toList());
    }

    private static class Base {
        @DumpIgnore
        private String key;

        public String getKey() {
            throw new AssertionError(key);
        }

        @DumpName("Code")
        public String getCode() {
            return "base";
        }
    }

    private static class Child extends Base implements Sensitive {
        @Override
        public String getToken() {
            throw new AssertionError("ignored token");
        }

        @Override
        public String getCode() {
            return "child";
        }
    }

    @Test
    void readsPublicEntryGettersEvenWhenTheImplementationIsNotExported() {
        assertEquals(List.of(List.of("key", "k"), List.of("value", "v")), Dump.of(Map.entry("k", "v")).toTable().rows());
    }

    private interface Root {
        @DumpName("Original")
        String getLabel();

        @DumpIgnore
        String getToken();
    }

    private interface Specific extends Root {
        @Override
        @DumpName("Specific")
        String getLabel();

        @Override
        @DumpName("Visible")
        String getToken();
    }

    private static class Parent implements Root {
        @Override
        public String getLabel() {
            return "text";
        }

        @Override
        public String getToken() {
            throw new AssertionError("an inherited exclusion must always win");
        }
    }

    @Test
    void prefersASubinterfaceLabelEvenWhenItsParentIsEncounteredFirst() {
        class View extends Parent implements Root, Specific {}
        assertEquals(List.of(List.of("Specific", "text")), Dump.of(new View()).toTable().rows());
    }

    @Test
    void appliesMetadataFromInheritedFieldsAndOverriddenDeclarations() {
        var readers = DumpProperties.select(Child.class, List.of(), Set.of());
        assertEquals(List.of("Code"), readers.stream().map(DumpProperties.Reader::label).toList());
        assertEquals("child", readers.getFirst().accessor().get(new Child()));
    }

    @Test
    void inheritsAnnotationsWhenPublicOverridesWidenGetterAccess() {
        class Parent {
            @DumpIgnore
            protected CharSequence getSecret() {
                return "secret";
            }

            @DumpIgnore
            String getToken() {
                return "token";
            }

            @DumpName("Display name")
            String getName() {
                return "parent";
            }
        }
        class PublicView extends Parent {
            @Override
            public String getSecret() {
                throw new AssertionError("ignored secret");
            }

            @Override
            public String getToken() {
                throw new AssertionError("ignored token");
            }

            @Override
            public String getName() {
                return "child";
            }
        }
        var dump = Dump.builder(new PublicView()).include("secret", "token", "name").build();
        assertEquals(List.of(List.of("Display name", "child")), dump.toTable().rows());
    }

    @Test
    void followsProtectedOverridesAcrossPackagesButSkipsUnrelatedPackageMethods() {
        class PublicView extends ExternalAccount {
            @Override
            public String getSecret() {
                throw new AssertionError("ignored secret");
            }

            public String getCode() {
                return "visible";
            }
        }
        assertEquals(List.of(List.of("code", "visible")), Dump.of(new PublicView()).toTable().rows());
    }

    @Test
    void aGetterOverriddenBackInItsOriginalPackageStillInheritsIgnore() {
        var dump = Dump.of(new ExternalAccount.ReturningView());
        assertEquals(List.of(List.of("label", "visible")), dump.toTable().rows());
    }

    @Test
    void skipsNonPublicMethodsWithoutAnActualOverride() {
        class Parent {
            @DumpIgnore
            private String getName() {
                return "private";
            }

            @DumpIgnore
            protected boolean getReady() {
                return false;
            }

            @DumpName("Hidden")
            protected String getTitle() {
                return "protected";
            }

            protected String getSecret() {
                throw new AssertionError("non-public getter");
            }
        }
        class PublicView extends Parent {
            public String getName() {
                return "child";
            }

            public boolean isReady() {
                return true;
            }

            public String title = "visible";
        }
        var readers = DumpProperties.select(PublicView.class, List.of(), Set.of());
        assertEquals(List.of("name", "ready", "title"), readers.stream().map(DumpProperties.Reader::label).toList());
    }

    private record Types<T>(List<String> names, Map<String, List<? extends Number>> counts,
                            List<? super T> targets, List<?> data, T[] items, int[] values) {
    }

    @Test
    void formatsDeclaredTypesBeforeReadingAnyValue() {
        var readers = DumpProperties.select(Types.class, List.of(), Set.of());
        assertEquals(List.of("List<String>", "Map<String, List<? extends Number>>",
                "List<? super T>", "List<?>", "T[]", "int[]"),
            readers.stream().map(DumpProperties.Reader::typeName).toList());
    }
}
