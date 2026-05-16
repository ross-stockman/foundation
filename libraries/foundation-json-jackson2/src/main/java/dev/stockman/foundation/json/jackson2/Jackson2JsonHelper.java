package dev.stockman.foundation.json.jackson2;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.stockman.foundation.json.core.GenericJsonHelper;
import dev.stockman.foundation.json.core.TypedJsonHelper;

/**
 * Jackson2JsonHelper provides JSON serialization and deserialization using Jackson 2 library.
 */
public class Jackson2JsonHelper implements GenericJsonHelper, TypedJsonHelper<JsonNode> {

    private final ObjectMapper objectMapper;

    public Jackson2JsonHelper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String toJson(Object object) {
       try {
           return objectMapper.writeValueAsString(object);
       } catch (JsonProcessingException e) {
           throw new dev.stockman.foundation.json.core.JsonProcessingException("Error processing object to JSON", e);
       }
    }

    @Override
    public <T> T fromJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            throw new dev.stockman.foundation.json.core.JsonProcessingException("Error processing JSON to object", e);
        }
    }

    @Override
    public JsonNode fromJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new dev.stockman.foundation.json.core.JsonProcessingException("Error processing JSON to JsonNode", e);
        }
    }
}
