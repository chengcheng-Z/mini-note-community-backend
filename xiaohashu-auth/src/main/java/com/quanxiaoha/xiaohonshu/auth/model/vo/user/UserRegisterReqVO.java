package com.quanxiaoha.xiaohonshu.auth.model.vo.user;

import com.quanxiaoha.framework.common.validator.PhoneNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 手机号 + 密码注册
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserRegisterReqVO {

    @NotBlank(message = "手机号不能为空")
    @PhoneNumber
    private String phone;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度需为 6-20 位")
    private String password;
}
