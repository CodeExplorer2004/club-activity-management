package edu.fjut.clubactivity.user.dto;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import java.io.IOException;
/** 管理员修改账号状态，仅接受JSON布尔值，避免数字或字符串隐式转换。 */
public record UserEnabledUpdateDTO(
        @NotNull(message = "账号状态不能为空")
        @JsonDeserialize(using = UserEnabledUpdateDTO.BooleanValueDeserializer.class) Boolean enabled) {
    public static class BooleanValueDeserializer extends JsonDeserializer<Boolean> {
        @Override
        public Boolean deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            if (parser.currentToken() == JsonToken.VALUE_TRUE) return true;
            if (parser.currentToken() == JsonToken.VALUE_FALSE) return false;
            return context.reportInputMismatch(Boolean.class, "账号状态必须为布尔值");
        }
    }
}
