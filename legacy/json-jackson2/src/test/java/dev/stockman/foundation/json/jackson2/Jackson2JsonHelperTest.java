package dev.stockman.foundation.json.jackson2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.stockman.foundation.json.core.JsonProcessingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Jackson2JsonHelperTest {

    private Jackson2JsonHelper helper;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        helper = new Jackson2JsonHelper(objectMapper);
    }

    @Test
    @DisplayName("It should serialize an object to JSON string")
    void shouldSerializeToJson() {
        TestObject obj = new TestObject("test", 123);
        String json = helper.toJson(obj);
        assertThat(json).contains("\"name\":\"test\"").contains("\"value\":123");
    }

    @Test
    @DisplayName("It should throw JsonProcessingException when serialization fails")
    void shouldThrowOnSerializationFailure() throws com.fasterxml.jackson.core.JsonProcessingException {
        ObjectMapper mockMapper = mock(ObjectMapper.class);
        Jackson2JsonHelper mockHelper = new Jackson2JsonHelper(mockMapper);
        
        when(mockMapper.writeValueAsString(any())).thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("test exception") {});
        
        assertThatThrownBy(() -> mockHelper.toJson(new Object()))
                .isInstanceOf(JsonProcessingException.class)
                .hasMessage("Error processing object to JSON");
    }

    @Test
    @DisplayName("It should deserialize JSON string to an object")
    void shouldDeserializeFromClass() {
        String json = "{\"name\":\"test\",\"value\":123}";
        TestObject obj = helper.fromJson(json, TestObject.class);
        assertThat(obj.name()).isEqualTo("test");
        assertThat(obj.value()).isEqualTo(123);
    }

    @Test
    @DisplayName("It should throw JsonProcessingException when deserialization to class fails")
    void shouldThrowOnDeserializationFailure() throws com.fasterxml.jackson.core.JsonProcessingException {
        ObjectMapper mockMapper = mock(ObjectMapper.class);
        Jackson2JsonHelper mockHelper = new Jackson2JsonHelper(mockMapper);
        
        when(mockMapper.readValue(any(String.class), eq(Object.class))).thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("test exception") {});
        
        assertThatThrownBy(() -> mockHelper.fromJson("{}", Object.class))
                .isInstanceOf(JsonProcessingException.class)
                .hasMessage("Error processing JSON to object");
    }

    @Test
    @DisplayName("It should parse JSON string to JsonNode")
    void shouldDeserializeToJsonNode() {
        String json = "{\"name\":\"test\",\"value\":123}";
        JsonNode node = helper.fromJson(json);
        assertThat(node.get("name").asText()).isEqualTo("test");
        assertThat(node.get("value").asInt()).isEqualTo(123);
    }

    @Test
    @DisplayName("It should throw JsonProcessingException when parsing to JsonNode fails")
    void shouldThrowOnJsonNodeParsingFailure() throws com.fasterxml.jackson.core.JsonProcessingException {
        ObjectMapper mockMapper = mock(ObjectMapper.class);
        Jackson2JsonHelper mockHelper = new Jackson2JsonHelper(mockMapper);
        
        when(mockMapper.readTree(any(String.class))).thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("test exception") {});
        
        assertThatThrownBy(() -> mockHelper.fromJson("invalid-json"))
                .isInstanceOf(JsonProcessingException.class)
                .hasMessage("Error processing JSON to JsonNode");
    }

    record TestObject(String name, int value) {}
}
