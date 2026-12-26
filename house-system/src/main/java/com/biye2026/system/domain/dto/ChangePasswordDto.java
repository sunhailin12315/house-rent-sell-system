package com.biye2026.system.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改密码请求体（本人操作，需校验原密码）。
 */
@Data
public class ChangePasswordDto {

    @NotBlank(message = "原密码不能为空")
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 5, max = 20, message = "新密码长度必须在 5-20 个字符之间")
    private String newPassword;
}