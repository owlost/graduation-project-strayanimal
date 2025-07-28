package com.javawxy.backendstrayanimals.utils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class Constants {
    public static final String LOGIN_CODE_PREFIX = "login:code:";
    public static final long  LOGIN_CODE_TIME = 2L;
    public static final String LOGIN_USER_KEY = "login:token:";
    public static final Long LOGIN_USER_TTL = 30L; // 设置为30分钟
    public static final String GROUPACTIVITY_GEO_KEY = "groupActivity:geo:";
    
    // 测试环境标志，设置为true开启测试模式
    public static final boolean TEST_MODE = true;
    
    // 测试手机号白名单，这些号码无需验证码校验 (英国手机号格式)
    public static final Set<String> TEST_PHONE_NUMBERS = new HashSet<>(Arrays.asList(
        "07700000001", "07700000002", "07700000003", "07700000004", "07700000005",
        "07700000006", "07700000007", "07700000008", "07700000009", "07700000010",
        "07700000011", "07700000012", "07700000013", "07700000014", "07700000015",
        "07700000016", "07700000017", "07700000018", "07700000019", "07700000020",
        "07700000021", "07700000022", "07700000023", "07700000024", "07700000025",
        "07700000026", "07700000027", "07700000028", "07700000029", "07700000030",
        "07700000031", "07700000032", "07700000033", "07700000034", "07700000035",
        "07700000036", "07700000037", "07700000038", "07700000039", "07700000040",
        "07700000041", "07700000042", "07700000043", "07700000044", "07700000045",
        "07700000046", "07700000047", "07700000048", "07700000049", "07700000050"
    ));
    
    // 测试用固定验证码
    public static final String TEST_CODE = "123456";
}
