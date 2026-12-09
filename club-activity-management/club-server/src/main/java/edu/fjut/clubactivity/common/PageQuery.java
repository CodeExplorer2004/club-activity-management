package edu.fjut.clubactivity.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** HTTP 查询边界统一分页参数，最大单页 100 条。 */
public record PageQuery(
        @Min(value = 1, message = "页码至少为1") Integer page,
        @Min(value = 1, message = "每页条数至少为1")
        @Max(value = 100, message = "每页条数不能超过100") Integer size) {

    public PageQuery {
        if (page == null) page = 1;
        if (size == null) size = 10;
    }

    public <T> Page<T> toPage() {
        return new Page<>(page, size);
    }
}
