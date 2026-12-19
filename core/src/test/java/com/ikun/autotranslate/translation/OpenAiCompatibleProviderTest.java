package com.ikun.autotranslate.translation;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OpenAiCompatibleProviderTest {
    @Test
    void extractsAssistantMessage() throws Exception {
        String body = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"  单人游戏\\n\"}}]}";
        assertEquals("单人游戏", OpenAiCompatibleProvider.extractContent(body));
    }

    @Test
    void stripsMarkdownCodeFence() throws Exception {
        String body = "{\"choices\":[{\"message\":{\"content\":\"```text\\n选项...\\n```\"}}]}";
        assertEquals("选项...", OpenAiCompatibleProvider.extractContent(body));
    }

    @Test
    void rejectsMalformedResponses() {
        assertThrows(IOException.class, () -> OpenAiCompatibleProvider.extractContent("{\"choices\":[]}"));
        assertThrows(IOException.class, () -> OpenAiCompatibleProvider.extractContent("not json"));
        assertThrows(IOException.class, () -> OpenAiCompatibleProvider.extractContent("{\"choices\":[{\"message\":{}}]}"));
    }
}
