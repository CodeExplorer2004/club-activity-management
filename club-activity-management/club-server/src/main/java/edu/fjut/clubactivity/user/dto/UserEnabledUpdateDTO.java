package edu.fjut.clubactivity.user.dto;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import java.io.IOException;
/**
 * 管理员修改账号状态，仅接受 JSON 布尔值，避免数字或字符串隐式转换。
 * @param enabled true 表示解封，false 表示封禁；不改变角色和历史业务记录
 */
public record UserEnabledUpdateDTO(
        @NotNull(message = "账号状态不能为空")
        @JsonDeserialize(using = UserEnabledUpdateDTO.BooleanValueDeserializer.class) Boolean enabled) {
    /** 在请求反序列化边界拒绝字符串和数字，服务内部只接收明确的布尔状态。 */
    public static class BooleanValueDeserializer extends JsonDeserializer<Boolean> {
        /** 仅允许 JSON 原生 true/false；缺失和 null 另由字段必填校验处理。 */
        @Override
        public Boolean deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            if (parser.currentToken() == JsonToken.VALUE_TRUE) return true;
            if (parser.currentToken() == JsonToken.VALUE_FALSE) return false;
            return context.reportInputMismatch(Boolean.class, "账号状态必须为布尔值");
        }
    }
}
