package dev.stockman.foundation.json.jackson3;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import dev.stockman.foundation.json.core.GenericJsonHelper;
import dev.stockman.foundation.json.core.TypedJsonHelper;

/**
 * Jackson3JsonHelper provides JSON serialization and deserialization using Jackson 3 library.
 */
public class Jackson3JsonHelper implements GenericJsonHelper, TypedJsonHelper<JsonNode> {

    private final ObjectMapper objectMapper;

    public Jackson3JsonHelper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String toJson(Object object) {
       try {
           return objectMapper.writeValueAsString(object);
       } catch (JacksonException e) {
           throw new dev.stockman.foundation.json.core.JsonProcessingException("Error processing object to JSON", e);
       }
    }

    @Override
    public <T> T fromJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JacksonException e) {
            throw new dev.stockman.foundation.json.core.JsonProcessingException("Error processing JSON to object", e);
        }
    }

    @Override
    public JsonNode fromJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JacksonException e) {
            throw new dev.stockman.foundation.json.core.JsonProcessingException("Error processing JSON to JsonNode", e);
        }
    }
}
