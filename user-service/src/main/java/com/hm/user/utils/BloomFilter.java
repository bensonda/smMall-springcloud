package com.hm.user.utils;

//@Component
//public class BloomFilter implements CommandLineRunner {
//    @Autowired
//    private RedissonClient redissonClient;
//    public volatile static RBloomFilter<String> login;
//    @Autowired
//    private IUserService userService;
//
//
//    @Override
//    public void run(String... args) throws Exception {
//        login = redissonClient.getBloomFilter("login");
//        login.tryInit(200000000,0.05);
//        List<User> list = userService.list();
//        for (User user:list){
//            login.add(user.getUsername());
//            login.add(user.getPhone());
//        }
//    }
//}
