package io.github.piscescup.pcommon.text.naming;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CaseFormatTest {
    @ParameterizedTest
    @CsvSource({
            "LOWER_CAMEL, xmlHttpRequestId",
            "UPPER_CAMEL, XmlHttpRequestId",
            "LOWER_SNAKE, xml_http_request_id",
            "UPPER_SNAKE, XML_HTTP_REQUEST_ID",
            "TITLE_SNAKE, Xml_Http_Request_Id",
            "LOWER_KEBAB, xml-http-request-id",
            "UPPER_KEBAB, XML-HTTP-REQUEST-ID",
            "TITLE_KEBAB, Xml-Http-Request-Id",
            "LOWER_SPACE, xml http request id",
            "UPPER_SPACE, XML HTTP REQUEST ID",
            "TITLE_SPACE, Xml Http Request Id"
    })
    void formatsMixedInput(CaseFormat format, String expected) {
        assertEquals(expected, format.convert("XMLHttp-request_ID"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"fileId", "FileId", "FILE_ID", "file-id", "file id"})
    void normalizesEquivalentInputFormats(String input) {
        assertEquals("FILE_ID", CaseFormat.UPPER_SNAKE.convert(input));
        assertEquals("fileId", CaseFormat.LOWER_CAMEL.convert(input));
    }

    @ParameterizedTest
    @CsvSource({
            "XMLFile, xml_file",
            "STATIC_FINAL, static_final",
            "v2HTTPServer, v2_http_server",
            "HTTP2Server, http2_server",
            "userID, user_id",
            "version.ID, version.id",
            "aB, a_b",
            "123, 123",
            "already_snake, already_snake"
    })
    void detectsWordBoundaries(String input, String expected) {
        assertEquals(expected, CaseFormat.LOWER_SNAKE.convert(input));
    }

    @Test
    void ignoresLeadingTrailingAndRepeatedDelimiters() {
        String input = " \t__STATIC-\n -\u2003FINAL__  ";
        assertEquals("staticFinal", CaseFormat.LOWER_CAMEL.convert(input));
        assertEquals("STATIC FINAL", CaseFormat.UPPER_SPACE.convert(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {"$", "\\", "$1", "$0", "::", "mIxEd", ""})
    void treatsSeparatorsAsLiteralText(String separator) {
        String input = "hello-world";
        assertEquals("hello" + separator + "world", CaseFormat.LOWER_SNAKE.convert(input, separator));
        assertEquals("HELLO" + separator + "WORLD", CaseFormat.UPPER_SNAKE.convert(input, separator));
        assertEquals("Hello" + separator + "World", CaseFormat.TITLE_SNAKE.convert(input, separator));
        assertEquals("hello" + separator + "World", CaseFormat.LOWER_CAMEL.convert(input, separator));
    }

    @Test
    void handlesSupplementaryLettersAtWordBoundaries() {
        String upper = Character.toString(0x10400);
        String lower = Character.toString(0x10428);
        assertEquals("a_" + lower + "_id", CaseFormat.LOWER_SNAKE.convert("a" + upper + "Id"));
        assertEquals(upper + "Id", CaseFormat.UPPER_CAMEL.convert(lower + "_id"));
    }

    @ParameterizedTest
    @EnumSource(CaseFormat.class)
    void returnsEmptyStringWhenThereAreNoWords(CaseFormat format) {
        assertEquals("", format.convert(""));
        assertEquals("", format.convert(" \n _--\t "));
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> CaseFormat.LOWER_CAMEL.convert(null));
        assertThrows(NullPointerException.class, () -> CaseFormat.UPPER_SNAKE.convert("", null));
    }
}
