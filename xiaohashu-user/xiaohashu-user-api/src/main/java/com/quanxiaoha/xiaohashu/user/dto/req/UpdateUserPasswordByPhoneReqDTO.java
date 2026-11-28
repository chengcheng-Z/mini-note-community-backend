package com.quanxiaoha.xiaohashu.user.dto.req;

import com.quanxiaoha.framework.common.validator.PhoneNumber;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 按手机号更新密码
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateUserPasswordByPhoneReqDTO {

    @NotBlank(message = "手机号不能为空")
    @PhoneNumber
    private String phone;

    @NotBlank(message = "密码不能为空")
    private String encodePassword;
}
