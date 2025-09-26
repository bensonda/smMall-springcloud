package com.hm.user.controller;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hm.api.client.ItemClient;
import com.hm.api.domain.dto.ItemDTO;
import com.hm.user.domain.dto.FriendRequestDTO;
import com.hm.user.domain.dto.LoginFormDTO;
import com.hm.user.domain.dto.RegisterDTO;
import com.hm.user.domain.dto.UserUpdateDTO;
import com.hm.user.domain.po.*;
import com.hm.user.domain.vo.*;
import com.hm.user.service.IAdminService;
import com.hm.user.service.IFavoritesService;
import com.hm.user.service.IFriendService;
import com.hm.user.service.IUserService;
import com.hm.user.websocket.Webtext;
import com.hmall.common.domain.PageDTO;
import com.hmall.common.utils.BeanUtils;
import com.hmall.common.utils.UserContext;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Api(tags = "用户相关接口")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final IUserService userService;

    private final IFriendService friendService;

    private final MongoTemplate mongoTemplate;

    private final IFavoritesService favoritesService;

    private final ItemClient itemClient;

    private final IAdminService adminService;

    @ApiOperation("用户登录接口")
    @PostMapping("/login")
    public UserLoginVO login(@RequestBody @Validated LoginFormDTO loginFormDTO){
        return userService.login(loginFormDTO);
    }

    @PostMapping("/loginAdmin")
    public UserLoginVO loginAdmin(@RequestBody @Validated LoginFormDTO loginFormDTO){
        return userService.loginAdmin(loginFormDTO);
    }
    @PostMapping("/register")
    public boolean register(@RequestBody RegisterDTO registerDTO) {
        return userService.register(registerDTO);
    }
    @PutMapping("/update")
    public boolean updateUser(@RequestBody @Validated UserUpdateDTO dto){
        // 验证操作者身份
        Long currentUserId = UserContext.getUser();
        if (!currentUserId.equals(dto.getId())) {
            throw new RuntimeException("无权修改他人信息");
        }

        // 调用Service层更新
        return userService.updateUserInfo(dto);
    }

    @GetMapping("/page")
    public PageDTO<UserConVo> pageUser(@RequestParam("pageNo") Long pageNo, @RequestParam("pageSize") Long pageSize){
        Page<User> page = userService.page(new Page<>(pageNo, pageSize));
        PageDTO<UserConVo> pageDTO = PageDTO.of(page, UserConVo.class);
        List<UserConVo> list = pageDTO.getList();
        for (UserConVo c : list){
            if (adminService.list(new LambdaQueryWrapper<Admin>().eq(Admin::getAdminId,c.getId())).isEmpty()) {
                c.setIsAdmin(false);
            }else{
                c.setIsAdmin(true);
            }
        }
        pageDTO.setList(list);
        return pageDTO;
    }

    @PostMapping("/aadd")
    public boolean aadd(@RequestBody UserConVo user){
        return userService.AdminAdd(user);
    }
    @PutMapping("/aupdate")
    public boolean aupdate(@RequestBody UserConVo user){
        return userService.AdminUpdate(user);
    }
    @DeleteMapping("/adelete/{id}")
    public boolean adelete(@PathVariable("id") Long id){

        return userService.AdminRemove(id);
    }
    @PutMapping("/status/{id}/{status}")
    public boolean astatus(@PathVariable("id")Long id,@PathVariable("status") Integer status){
        return userService.update(new UpdateWrapper<User>().eq("id",id).set("status",status));
    }


    @ApiOperation("扣减余额")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "pw", value = "支付密码"),
            @ApiImplicitParam(name = "amount", value = "支付金额")
    })
    @PutMapping("/money/deduct")
    public void deductMoney(@RequestParam("pw") String pw,@RequestParam("amount") Integer amount){
        userService.deductMoney(pw, amount);
    }
    @GetMapping
    public List<Webtext> loadHistoryMsg(@RequestParam("toUserId") Long toUserId){
        Query mquery = new Query();
        Criteria criteria1 = Criteria.where("userId").is(UserContext.getUser()).and("toUserId").is(toUserId);
        Criteria criteria2 = Criteria.where("userId").is(toUserId).and("toUserId").is(UserContext.getUser());
        mquery.addCriteria(new Criteria().orOperator(criteria1,criteria2))
                .with(Sort.by(Sort.Order.desc("localDateTime")));
//                .limit(10);
        return mongoTemplate.find(mquery, Webtext.class);
    }
    @GetMapping("/friend")
    public List<Long> getFriends() {
        return friendService.queryFriends();
    }
    @PostMapping("/friend")
    public boolean postFriends(@RequestBody FriendRequestDTO friendDto){
        Long f = friendDto.getForm();
        Long to = friendDto.getTo();
        List<Friend> list = friendService.list(new LambdaQueryWrapper<Friend>().eq(Friend::getUserId, f).eq(Friend::getFriendId, to));
        if (list.isEmpty()){
            Friend friend = new Friend();
            friend.setUserId(f);
            friend.setFriendId(to);
            friend.setCreateTime(LocalDateTime.now());
            friend.setUpdateTime(LocalDateTime.now());
            friendService.save(friend);
            friend.setUserId(to);
            friend.setFriendId(f);
            return friendService.save(friend);
        }else {
            friendService.update(new UpdateWrapper<Friend>().eq("user_id",f).eq("friend_id",to).set("update_time",LocalDateTime.now()));
            return  friendService.update(new UpdateWrapper<Friend>().eq("user_id",to).eq("friend_id",f).set("update_time",LocalDateTime.now()));
        }
    }
    @GetMapping("/favorites")
    public List<FavoritesVo> getFavorites(){return favoritesService.listFavorites();}

    @PostMapping("/favorites/add")
    public void addFav(@RequestParam("itemId") Long itemId){
        Favorites favorites = new Favorites();
        favorites.setUserId(UserContext.getUser());
        favorites.setItemId(itemId);
        favorites.setCreateTime(LocalDateTime.now());
        favoritesService.save(favorites);
    }
    @DeleteMapping("/favorites/remove")
    public boolean delFav(@RequestParam("itemId") Long itemId){
        return favoritesService.remove(new LambdaQueryWrapper<Favorites>()
                .eq(Favorites::getItemId,itemId)
                .eq(Favorites::getUserId,UserContext.getUser()));
    }
    @GetMapping("/favorites/{id}")
    public Boolean isFavorite(@PathVariable("id") Long itemId){
        return !favoritesService.list(new LambdaQueryWrapper<Favorites>().eq(Favorites::getUserId,UserContext.getUser()).eq(Favorites::getItemId,itemId)).isEmpty();
    }
    @GetMapping("/history")
    public HistoryVo queryHistoryPage(@RequestParam("page")Integer page,@RequestParam("size")Integer size){
        Query query = new Query();
        Criteria criteria1 = Criteria.where("userId").is(UserContext.getUser());
        query.addCriteria(criteria1);
        long total = mongoTemplate.count(query, History.class);
        query.with(Sort.by(Sort.Order.desc("localDateTime"))) // 按时间倒序
                .skip((long) (page - 1) * size)  // 跳过前面页的数据
                .limit(size);             // 限制每页数量
        List<History> histories = mongoTemplate.find(query, History.class);
        ArrayList<HistoryItem> ans = new ArrayList<>();
        for (History hist :histories){
            ItemDTO itemDTO = itemClient.queryItemById(hist.getItemId());
            HistoryItem hitem = new HistoryItem();
            hitem.setId(hist.getId());
            hitem.setName(itemDTO.getName());
            hitem.setImage(itemDTO.getImage());
            hitem.setPrice(itemDTO.getPrice());
            hitem.setSpec(itemDTO.getSpec());
            ans.add(hitem);
        }
        return new HistoryVo(ans, total);
    }
    @DeleteMapping("/history/delete/{id}")
    public Boolean deleteHistory(@PathVariable("id") String id){
        Query query = new Query();
        query.addCriteria(Criteria.where("_id").is(id));
        return mongoTemplate.remove(query,History.class).wasAcknowledged();
    }

    @GetMapping("/info")
    public UserVo info(@RequestParam("id")Long id){
        return BeanUtils.copyBean(userService.getById(id),UserVo.class);
    }
}

