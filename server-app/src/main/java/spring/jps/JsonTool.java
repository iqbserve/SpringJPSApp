/* Authored by iqbserve.de */
package spring.jps;

import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class JsonTool {

    private final JsonMapper jsonMapper;

    public JsonTool(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /**
     * Convert any Java object to a JSON string.
     */
    public String toString(Object object) {
        try {
            return jsonMapper.writeValueAsString(object);
        } catch (Exception e) {
            throw new UncheckedJsonException("Failed to serialize object to JSON", e);
        }
    }

    /**
     * Convert any Java object to a prettified JSON string.
     */
    public String toPrettyString(Object object) {
        try {
            return jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(object);
        } catch (Exception e) {
            throw new UncheckedJsonException("Failed to serialize object to JSON", e);
        }
    }

    /**
     * Convert a JSON string into a specific Java class instance.
     */
    public <T> T toObject(String json, Class<T> clazz) {
        try {
            return jsonMapper.readValue(json, clazz);
        } catch (Exception e) {
            throw new UncheckedJsonException("Failed to deserialize JSON to " + clazz.getName(), e);
        }
    }

    /**
     * Prettify a JSON string for better readability.
     */
    public String prettify(String pJsonInput) {
        try {
            Object lJsonObj = jsonMapper.readValue(pJsonInput, Object.class);
            return jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(lJsonObj);
        } catch (Exception e) {
            throw new UncheckedJsonException("Failed to prettify JSON", e);
        }
    }

    /**
     */
    public static class UncheckedJsonException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public UncheckedJsonException(String pMsg, Throwable pCause) {
            super(pMsg, pCause);
        }

        public UncheckedJsonException(String pMsg) {
            super(pMsg);
        }
    }

}
