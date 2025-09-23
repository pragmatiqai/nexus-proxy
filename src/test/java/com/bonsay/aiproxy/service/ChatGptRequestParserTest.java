package com.bonsay.aiproxy.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChatGptRequestParserTest {

    private final ChatGptRequestParser parser = new ChatGptRequestParser();

    @Test
    void parseJsonReturnsFirstPartWhenValidJsonProvided() throws Exception {
        String json = """
                {
                    "messages": [
                        {
                            "content": {
                                "parts": ["Hello", "World"]
                            }
                        }
                    ]
                }
                """;

        String result = parser.parseJson(json);

        assertEquals("Hello", result);
    }

    @Test
    void parseJsonReturnsEmptyWhenPartsAreEmpty() throws Exception {
        String json = """
                {
                    "messages": [
                        {
                            "content": {
                                "parts": []
                            }
                        }
                    ]
                }
                """;

        String result = parser.parseJson(json);

        assertEquals("", result);
    }

    @Test
    void parseJsonReturnsEmptyWhenPartsAreNull() throws Exception {
        String json = """
                {
                    "messages": [
                        {
                            "content": {
                                "parts": null
                            }
                        }
                    ]
                }
                """;

        String result = parser.parseJson(json);

        assertEquals("", result);
    }

    @Test
    void parseJsonReturnsEmptyWhenMessagesAreEmpty() throws Exception {
        String json = """
                {
                    "messages": []
                }
                """;

        String result = parser.parseJson(json);

        assertEquals("", result);
    }

    @Test
    void parseJsonThrowsExceptionWhenJsonIsInvalid() {
        String json = "{ invalid json }";

        assertThrows(Exception.class, () -> parser.parseJson(json));
    }

//    @Test
//    void parseJsonReturnsEmptyWhenMessagesAreNull() throws Exception {
//        String json = """
//                {
//                    "messages": null
//                }
//                """;
//
//        String result = parser.parseJson(json);
//
//        assertEquals("", result);
//    }
}
