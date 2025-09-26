package com.hm.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hm.user.config.JwtProperties;
import com.hm.user.domain.dto.LoginFormDTO;
import com.hm.user.domain.dto.RegisterDTO;
import com.hm.user.domain.dto.UserUpdateDTO;
import com.hm.user.domain.po.Admin;
import com.hm.user.domain.po.User;
import com.hm.user.domain.vo.UserConVo;
import com.hm.user.domain.vo.UserLoginVO;
import com.hm.user.enums.UserStatus;
import com.hm.user.mapper.UserMapper;
import com.hm.user.service.IAdminService;
import com.hm.user.service.IUserService;
import com.hm.user.utils.JwtTool;
import com.hmall.common.exception.BadRequestException;
import com.hmall.common.exception.BizIllegalException;
import com.hmall.common.exception.ForbiddenException;
import com.hmall.common.utils.BeanUtils;
import com.hmall.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 用户表 服务实现类
 * </p>
 *
 * @author 虎哥
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    private final PasswordEncoder passwordEncoder;

    private final JwtTool jwtTool;

    private final JwtProperties jwtProperties;

    private final RedissonClient redissonClient;

    private final IAdminService adminService;
    public RBloomFilter<String> bloom;

    @EventListener
    public void initBloom(ContextRefreshedEvent event){
        bloom = redissonClient.getBloomFilter("login");
        bloom.tryInit(200000000,0.05);
        List<User> list = list();
        for (User user:list){
            this.bloom.add(user.getUsername());
            this.bloom.add(user.getPhone());
        }
    }

    @Override
    public UserLoginVO login(LoginFormDTO loginDTO) {
        // 1.数据校验
        String username = loginDTO.getUsername();
        String password = loginDTO.getPassword();
        boolean contains = bloom.contains(username);
        if(!contains){
            throw new BadRequestException("用户名或密码错误");
        }
        // 2.根据用户名或手机号查询
        User user = lambdaQuery().eq(User::getUsername, username).or().eq(User::getPhone,username).one();
        Assert.notNull(user, "用户名或手机错误");
        // 3.校验是否禁用
        if (user.getStatus() == UserStatus.FROZEN) {
            throw new ForbiddenException("用户被冻结");
        }
        // 4.校验密码
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BadRequestException("用户名或密码错误");
        }
        // 5.生成TOKEN
        String token = jwtTool.createToken(user.getId(), jwtProperties.getTokenTTL());
        // 6.封装VO返回
        UserLoginVO vo = new UserLoginVO();
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setPhone(user.getPhone());
        vo.setBalance(user.getBalance());
        vo.setToken(token);
        return vo;
    }
    @Override
    public UserLoginVO loginAdmin(LoginFormDTO loginDTO) {
        // 1.数据校验
        String username = loginDTO.getUsername();
        String password = loginDTO.getPassword();
        boolean contains = bloom.contains(username);
        if(!contains){
            throw new BadRequestException("用户名或密码错误");
        }
        // 2.根据用户名或手机号查询
        User user = lambdaQuery().eq(User::getUsername, username).or().eq(User::getPhone,username).one();
        Assert.notNull(user, "用户名或手机错误");
        // 3.校验是否禁用
        if (user.getStatus() == UserStatus.FROZEN) {
            throw new ForbiddenException("用户被冻结");
        }
        // 4.校验密码
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BadRequestException("用户名或密码错误");
        }
        if(adminService.checkAdminByUserId(user.getId())){
            throw new BadRequestException("不是管理员");
        }
        // 5.生成TOKEN
        String token = jwtTool.createToken(user.getId(), jwtProperties.getTokenTTL());
        // 6.封装VO返回
        UserLoginVO vo = new UserLoginVO();
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setPhone(user.getPhone());
        vo.setBalance(user.getBalance());
        vo.setToken(token);
        return vo;
    }

    @Override
    @Transactional
    public boolean updateUserInfo(UserUpdateDTO dto) {
        User user = this.getById(dto.getId());
        if(Objects.equals(dto.getOldPass(), "") || dto.getOldPass().isEmpty()){
            bloom.add(dto.getUsername());
            return this.update(new UpdateWrapper<User>()
                    .eq("id", dto.getId())
                    .set("username", dto.getUsername())
                    .set("phone", dto.getPhone()));
        }else {
            if (!passwordEncoder.matches(dto.getOldPass(), user.getPassword())) {
                throw new RuntimeException("旧密码错误");
            }

            String encryptedPwd = passwordEncoder.encode(dto.getNewPass());
            bloom.add(dto.getUsername());
            return this.update(new UpdateWrapper<User>()
                    .eq("id", dto.getId())
                    .set("username", dto.getUsername())
                    .set("phone", dto.getPhone())
                    .set("password", encryptedPwd));
        }

    }

    @Override
    public boolean register(RegisterDTO registerDTO) {
        User user = BeanUtils.copyBean(registerDTO, User.class);
        user.setStatus(UserStatus.NORMAL);
        user.setBalance(0);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        bloom.add(user.getUsername());
        bloom.add(user.getPhone());
        return save(user);
    }

    @Override
    public boolean AdminUpdate(UserConVo user) {
        user.setUpdateTime(LocalDateTime.now());
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        User coUser = BeanUtils.copyBean(user, User.class);

        if (user.isAdmin()){
            if (adminService.list(new LambdaQueryWrapper<Admin>().eq(Admin::getAdminId,user.getId())).isEmpty()) {
                adminService.save(new Admin().setAdminId(user.getId()));
            }
        }else{
            if(!adminService.list(new LambdaQueryWrapper<Admin>().eq(Admin::getAdminId,user.getId())).isEmpty()){
                adminService.remove(new LambdaQueryWrapper<Admin>().eq(Admin::getAdminId,user.getId()));
            }
        }
        return updateById(coUser);
    }

    @Override
    public boolean AdminAdd(UserConVo user) {
        user.setUpdateTime(LocalDateTime.now());
        user.setCreateTime(LocalDateTime.now());
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        User coUser = BeanUtils.copyBean(user, User.class);
        boolean save = save(coUser);
        boolean success = false;
        if (save){
            User one = getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, user.getUsername()));
            success = adminService.save(new Admin().setAdminId(one.getId()));
        }
        return success;
    }

    @Override
    public boolean AdminRemove(Long id) {
        if (!adminService.list(new LambdaQueryWrapper<Admin>().eq(Admin::getAdminId,id)).isEmpty()){
            adminService.remove(new LambdaQueryWrapper<Admin>().eq(Admin::getAdminId,id));
        }
        return removeById(id);
    }

    @Override
    public void deductMoney(String pw, Integer totalFee) {
        log.info("开始扣款");
        // 1.校验密码
        User user = getById(UserContext.getUser());
        if(user == null || !passwordEncoder.matches(pw, user.getPassword())){
            // 密码错误
            throw new BizIllegalException("用户密码错误");
        }

        // 2.尝试扣款
        boolean b =false;
        try {
            b = baseMapper.updateMoney(UserContext.getUser(), totalFee);
        } catch (Exception e) {
            throw new RuntimeException("扣款失败，可能是余额不足！", e);
        }
        if (b) log.info("扣款成功");
        else{
            log.info("扣款失败");
        }
    }


}
