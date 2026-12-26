package com.biye2026.system.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 用户 Excel 导入/导出行。
 * 导入：用户名必填；初始密码留空默认 123456；用户类型支持 ADMIN/管理员 等写法；
 * 状态/创建时间仅导出使用，导入时忽略。
 */
@Data
public class SysUserExcel {

    @ExcelProperty("用户名")
    @ColumnWidth(15)
    private String username;

    @ExcelProperty("昵称")
    @ColumnWidth(15)
    private String nickname;

    @ExcelProperty("手机号")
    @ColumnWidth(15)
    private String mobile;

    @ExcelProperty("邮箱")
    @ColumnWidth(22)
    private String email;

    @ExcelProperty("性别")
    @ColumnWidth(8)
    private String genderText;

    @ExcelProperty("用户类型")
    @ColumnWidth(12)
    private String userTypeText;

    @ExcelProperty("初始密码")
    @ColumnWidth(12)
    private String password;

    @ExcelProperty("状态")
    @ColumnWidth(8)
    private String statusText;

    @ExcelProperty("创建时间")
    @ColumnWidth(20)
    private String createTime;
}