package com.hm.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hm.user.domain.dto.LoginFormDTO;
import com.hm.user.domain.dto.RegisterDTO;
import com.hm.user.domain.dto.UserUpdateDTO;
import com.hm.user.domain.po.User;
import com.hm.user.domain.vo.UserConVo;
import com.hm.user.domain.vo.UserLoginVO;


/**
 * <p>
 * 用户表 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2023-05-05
 */
public interface IUserService extends IService<User> {

    UserLoginVO login(LoginFormDTO loginFormDTO);

    void deductMoney(String pw, Integer totalFee);

    UserLoginVO loginAdmin(LoginFormDTO loginFormDTO);

    boolean updateUserInfo(UserUpdateDTO dto);

    boolean register(RegisterDTO registerDTO);

    boolean AdminUpdate(UserConVo user);

    boolean AdminAdd(UserConVo user);

    boolean AdminRemove(Long id);
}
