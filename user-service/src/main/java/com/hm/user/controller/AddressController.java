package com.hm.user.controller;


import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.hm.user.domain.dto.AddressDTO;
import com.hm.user.domain.po.Address;
import com.hm.user.service.IAddressService;
import com.hmall.common.exception.BadRequestException;
import com.hmall.common.utils.BeanUtils;
import com.hmall.common.utils.CollUtils;
import com.hmall.common.utils.UserContext;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author 虎哥
 */
@RestController
@RequestMapping("/addresses")
@RequiredArgsConstructor
@Api(tags = "收货地址管理接口")
public class AddressController {

    private final IAddressService addressService;

    @ApiOperation("根据id查询地址")
    @GetMapping("{addressId}")
    public AddressDTO findAddressById(@ApiParam("地址id") @PathVariable("addressId") Long id) {
        // 1.根据id查询
        Address address = addressService.getById(id);
        // 2.判断当前用户
        Long userId = UserContext.getUser();
        if(!address.getUserId().equals(userId)){
            throw new BadRequestException("地址不属于当前登录用户");
        }
        return BeanUtils.copyBean(address, AddressDTO.class);
    }
    @ApiOperation("查询当前用户地址列表")
    @GetMapping
    public List<AddressDTO> findMyAddresses() {
        // 1.查询列表
        List<Address> list = addressService.query().eq("user_id", UserContext.getUser()).list();
        // 2.判空
        if (CollUtils.isEmpty(list)) {
            return CollUtils.emptyList();
        }
        // 3.转vo
        return BeanUtils.copyList(list, AddressDTO.class);
    }
    @PostMapping
    public boolean addAddress(@RequestBody AddressDTO addressDTO){
        Address address = BeanUtils.copyBean(addressDTO, Address.class);
        address.setUserId(UserContext.getUser());
        if (address.getIsDefault()==1){
            addressService.update(new UpdateWrapper<Address>().eq("is_default",1).set("is_default",0));
        }
        return addressService.save(address);
    }

    @PutMapping("/{id}")
    public boolean updateAddress(@PathVariable("id") Long id,@RequestBody AddressDTO addressDTO){
        Address address = BeanUtils.copyBean(addressDTO, Address.class);
        address.setId(id);
        if (address.getIsDefault()==1){
            addressService.update(new UpdateWrapper<Address>().eq("is_default",1).set("is_default",0));
        }
        return addressService.updateById(address);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public boolean deleteAddress(@PathVariable("id") Long id){
        Address byId = addressService.getById(id);
        if (byId.getIsDefault()==1) {
            List<Address> list = addressService.list();
            Address address = list.get(0);
            addressService.update(new UpdateWrapper<Address>().eq("id",address.getId()).set("is_default",1));
        }
        return addressService.removeById(id);
    }
}
