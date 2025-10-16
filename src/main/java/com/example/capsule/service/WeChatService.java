package com.example.capsule.service;

import com.example.capsule.config.WeChatConfig;
import com.example.capsule.dto.WeChatLoginResponse;
import com.example.capsule.entity.User;
import com.example.capsule.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class WeChatService {

    @Autowired
    private WeChatConfig weChatConfig;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Value("${app.mock-wechat-login:false}")
    private boolean mockWechatLogin;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 获取微信网页授权URL
     * @param redirectUri 回调地址
     * @param state 状态参数
     * @return 微信授权URL
     */
    public String getWebAuthUrl(String redirectUri, String state) {
        System.out.println("生成微信登录URL - AppID: " + weChatConfig.getAppId());
        System.out.println("回调地址: " + redirectUri);
        System.out.println("状态参数: " + state);
        System.out.println("测试模式: " + mockWechatLogin);

        // 如果启用测试模式，返回测试URL
        if (mockWechatLogin) {
            String testUrl = "http://localhost:8080/test-wechat-login.html" +
                    "?redirect_uri=" + redirectUri +
                    "&state=" + (state != null ? state : "/");
            System.out.println("测试模式URL: " + testUrl);
            return testUrl;
        }

        // 检查AppID是否配置
        if (weChatConfig.getAppId() == null || weChatConfig.getAppId().isEmpty()) {
            throw new RuntimeException("微信AppID未配置，请在application.yml中配置wechat.app-id");
        }

        // 完全手动拼接URL，避免编码问题
        try {
            // 对参数进行URL编码
            String encodedAppId = weChatConfig.getAppId(); // AppID通常不需要编码
            String encodedRedirectUri = URLEncoder.encode(redirectUri, StandardCharsets.UTF_8.toString());
            String encodedState = URLEncoder.encode(state != null ? state : "/", StandardCharsets.UTF_8.toString());

            // 手动构建URL
            StringBuilder urlBuilder = new StringBuilder();
            urlBuilder.append("https://open.weixin.qq.com/connect/qrconnect");
            urlBuilder.append("?appid=").append(encodedAppId);
            urlBuilder.append("&redirect_uri=").append(encodedRedirectUri);
            urlBuilder.append("&response_type=code");
            urlBuilder.append("&scope=snsapi_login");
            urlBuilder.append("&state=").append(encodedState);
            urlBuilder.append("#wechat_redirect");

            String url = urlBuilder.toString();

            System.out.println("生成的微信登录URL: " + url);

            // 验证关键参数
            if (!url.contains("scope=snsapi_login")) {
                System.err.println("警告：URL中可能缺少正确的scope参数！");
            }
            if (!url.contains("response_type=code")) {
                System.err.println("警告：URL中可能缺少response_type参数！");
            }

            return url;

        } catch (UnsupportedEncodingException e) {
            System.err.println("URL编码失败: " + e.getMessage());
            // 备用方案：不编码（在localhost环境下通常可以工作）
            String url = "https://open.weixin.qq.com/connect/qrconnect" +
                    "?appid=" + weChatConfig.getAppId() +
                    "&redirect_uri=" + redirectUri +
                    "&response_type=code" +
                    "&scope=snsapi_login" +
                    "&state=" + (state != null ? state : "/") +
                    "#wechat_redirect";

            System.out.println("备用方案URL: " + url);
            return url;
        }
    }

    /**
     * 通过授权码获取用户信息（网页登录）
     * @param code 授权码
     * @return 登录结果
     */
    public WeChatLoginResponse webLogin(String code) {
        System.out.println("开始网页登录，code: " + code);
        System.out.println("测试模式: " + mockWechatLogin);

        // 如果启用测试模式，使用模拟登录
        if (mockWechatLogin) {
            return mockWebLogin(code);
        }

        WeChatLoginResponse response = new WeChatLoginResponse();

        try {
            // 检查配置
            if (weChatConfig.getAppId() == null || weChatConfig.getAppId().isEmpty()) {
                response.setSuccess(false);
                response.setMessage("微信AppID未配置，请使用微信开放平台的网站应用AppID");
                return response;
            }

            if (weChatConfig.getAppSecret() == null || weChatConfig.getAppSecret().isEmpty()) {
                response.setSuccess(false);
                response.setMessage("微信AppSecret未配置");
                return response;
            }

            // 1. 通过code获取access_token和openid
            String accessTokenUrl = String.format(
                    "https://api.weixin.qq.com/sns/oauth2/access_token?appid=%s&secret=%s&code=%s&grant_type=authorization_code",
                    weChatConfig.getAppId(),
                    weChatConfig.getAppSecret(),
                    code
            );

            System.out.println("获取access_token URL: " + accessTokenUrl);
            ResponseEntity<String> tokenResponse = restTemplate.getForEntity(accessTokenUrl, String.class);
            System.out.println("access_token响应: " + tokenResponse.getBody());

            JsonNode tokenJson = objectMapper.readTree(tokenResponse.getBody());

            if (tokenJson.has("errcode") && tokenJson.get("errcode").asInt() != 0) {
                int errcode = tokenJson.get("errcode").asInt();
                String errmsg = tokenJson.has("errmsg") ? tokenJson.get("errmsg").asText() : "未知错误";

                // 提供更详细的错误信息
                String detailedMessage = getDetailedErrorMessage(errcode, errmsg);
                response.setSuccess(false);
                response.setMessage("获取access_token失败[" + errcode + "]: " + detailedMessage);
                return response;
            }

            String accessToken = tokenJson.get("access_token").asText();
            String openid = tokenJson.get("openid").asText();

            // 2. 获取用户信息
            String userInfoUrl = String.format(
                    "https://api.weixin.qq.com/sns/userinfo?access_token=%s&openid=%s",
                    accessToken, openid
            );

            System.out.println("获取用户信息 URL: " + userInfoUrl);
            ResponseEntity<String> userInfoResponse = restTemplate.getForEntity(userInfoUrl, String.class);
            System.out.println("用户信息响应: " + userInfoResponse.getBody());

            JsonNode userInfoJson = objectMapper.readTree(userInfoResponse.getBody());

            if (userInfoJson.has("errcode") && userInfoJson.get("errcode").asInt() != 0) {
                response.setSuccess(false);
                response.setMessage("获取用户信息失败: " + userInfoJson.get("errmsg").asText());
                return response;
            }

            // 3. 查找或创建用户
            Optional<User> optionalUser = userRepository.findByOpenid(openid);
            User user;
            if (optionalUser.isPresent()) {
                user = optionalUser.get();
                user.setUpdatedAt(LocalDateTime.now());
                System.out.println("找到现有用户: " + openid);
            } else {
                user = new User(openid);
                System.out.println("创建新用户: " + openid);
            }

            // 更新用户信息
            user.setNickname(userInfoJson.has("nickname") ? userInfoJson.get("nickname").asText() : "微信用户");
            user.setAvatarUrl(userInfoJson.has("headimgurl") ? userInfoJson.get("headimgurl").asText() : "");
            user.setGender(userInfoJson.has("sex") ? userInfoJson.get("sex").asInt() : 0);
            user.setCity(userInfoJson.has("city") ? userInfoJson.get("city").asText() : "");
            user.setProvince(userInfoJson.has("province") ? userInfoJson.get("province").asText() : "");
            user.setCountry(userInfoJson.has("country") ? userInfoJson.get("country").asText() : "");

            // 4. 保存用户信息
            user = userRepository.save(user);

            // 5. 生成JWT token
            String token = jwtTokenService.generateToken(user.getId(), openid);

            // 6. 返回成功响应
            response.setSuccess(true);
            response.setMessage("登录成功");
            response.setOpenid(openid);
            response.setToken(token);

        } catch (Exception e) {
            System.err.println("微信登录异常: " + e.getMessage());
            e.printStackTrace();
            response.setSuccess(false);
            response.setMessage("登录过程中发生错误: " + e.getMessage());
        }

        return response;
    }

    /**
     * 模拟网页登录（测试模式）
     */
    private WeChatLoginResponse mockWebLogin(String code) {
        WeChatLoginResponse response = new WeChatLoginResponse();

        try {
            System.out.println("使用模拟登录，code: " + code);

            // 生成模拟的openid
            String openid = "mock_openid_" + Math.abs(code.hashCode()) % 1000000;

            // 查找或创建用户
            Optional<User> optionalUser = userRepository.findByOpenid(openid);
            User user;
            if (optionalUser.isPresent()) {
                user = optionalUser.get();
                user.setUpdatedAt(LocalDateTime.now());
                System.out.println("找到现有模拟用户: " + openid);
            } else {
                user = new User(openid);
                user.setNickname("测试用户" + System.currentTimeMillis() % 10000);
                user.setAvatarUrl("");
                System.out.println("创建新模拟用户: " + openid);
            }

            // 保存用户信息
            user = userRepository.save(user);

            // 生成JWT token
            String token = jwtTokenService.generateToken(user.getId(), openid);

            // 返回成功响应
            response.setSuccess(true);
            response.setMessage("模拟登录成功");
            response.setOpenid(openid);
            response.setToken(token);

            System.out.println("模拟登录成功: " + openid);

        } catch (Exception e) {
            System.err.println("模拟登录异常: " + e.getMessage());
            response.setSuccess(false);
            response.setMessage("模拟登录过程中发生错误: " + e.getMessage());
        }

        return response;
    }

    /**
     * 获取详细的错误信息
     */
    private String getDetailedErrorMessage(int errcode, String errmsg) {
        switch (errcode) {
            case 40013:
                return "AppID无效，请确保使用微信开放平台的网站应用AppID，不要使用小程序或公众号的AppID";
            case 40125:
                return "AppSecret无效，请检查配置是否正确";
            case 40029:
                return "code无效，请重新获取微信登录二维码";
            case 40163:
                return "code已使用，请重新获取微信登录二维码";
            case 41001:
                return "缺少access_token参数";
            case 42001:
                return "access_token超时，请重新登录";
            case 40001:
                return "AppSecret错误或者AppID与AppSecret不匹配";
            default:
                return errmsg + " (请确保使用微信开放平台的网站应用进行配置)";
        }
    }

    /**
     * 微信小程序登录（原来的逻辑）
     * @param code 微信登录返回的临时票据
     * @return 登录结果
     */
    public WeChatLoginResponse login(String code) {
        // 如果启用测试模式，使用模拟登录
        if (mockWechatLogin) {
            return mockMiniProgramLogin(code);
        }

        WeChatLoginResponse response = new WeChatLoginResponse();

        try {
            // 1. 通过code获取openid和session_key
            String url = String.format(
                    "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                    weChatConfig.getAppId(),
                    weChatConfig.getAppSecret(),
                    code
            );

            ResponseEntity<String> weChatResponse = restTemplate.getForEntity(url, String.class);
            JsonNode jsonNode = objectMapper.readTree(weChatResponse.getBody());

            if (jsonNode.has("errcode")) {
                response.setSuccess(false);
                response.setMessage("微信登录失败: " + jsonNode.get("errmsg").asText());
                return response;
            }

            String openid = jsonNode.get("openid").asText();
            String sessionKey = jsonNode.get("session_key").asText();

            // 2. 查找或创建用户
            Optional<User> optionalUser = userRepository.findByOpenid(openid);
            User user;
            if (optionalUser.isPresent()) {
                user = optionalUser.get();
                user.setUpdatedAt(LocalDateTime.now());
            } else {
                user = new User(openid);
            }

            // 3. 保存用户信息
            user = userRepository.save(user);

            // 4. 生成JWT token
            String token = jwtTokenService.generateToken(user.getId(), openid);

            // 5. 返回成功响应
            response.setSuccess(true);
            response.setMessage("登录成功");
            response.setOpenid(openid);
            response.setSessionKey(sessionKey);
            response.setToken(token);

        } catch (Exception e) {
            response.setSuccess(false);
            response.setMessage("登录过程中发生错误: " + e.getMessage());
        }

        return response;
    }

    /**
     * 模拟小程序登录（测试模式）
     */
    private WeChatLoginResponse mockMiniProgramLogin(String code) {
        WeChatLoginResponse response = new WeChatLoginResponse();

        try {
            System.out.println("使用模拟小程序登录，code: " + code);

            // 生成模拟的openid和session_key
            String openid = "mock_miniprogram_openid_" + Math.abs(code.hashCode()) % 1000000;
            String sessionKey = "mock_session_key_" + System.currentTimeMillis();

            // 查找或创建用户
            Optional<User> optionalUser = userRepository.findByOpenid(openid);
            User user;
            if (optionalUser.isPresent()) {
                user = optionalUser.get();
                user.setUpdatedAt(LocalDateTime.now());
                System.out.println("找到现有模拟小程序用户: " + openid);
            } else {
                user = new User(openid);
                user.setNickname("小程序测试用户" + System.currentTimeMillis() % 10000);
                System.out.println("创建新模拟小程序用户: " + openid);
            }

            // 保存用户信息
            user = userRepository.save(user);

            // 生成JWT token
            String token = jwtTokenService.generateToken(user.getId(), openid);

            // 返回成功响应
            response.setSuccess(true);
            response.setMessage("模拟小程序登录成功");
            response.setOpenid(openid);
            response.setSessionKey(sessionKey);
            response.setToken(token);

            System.out.println("模拟小程序登录成功: " + openid);

        } catch (Exception e) {
            System.err.println("模拟小程序登录异常: " + e.getMessage());
            response.setSuccess(false);
            response.setMessage("模拟小程序登录过程中发生错误: " + e.getMessage());
        }

        return response;
    }

    /**
     * 更新用户信息
     * @param openid 用户openid
     * @param nickname 昵称
     * @param avatarUrl 头像URL
     * @param gender 性别
     * @param city 城市
     * @param province 省份
     * @param country 国家
     */
    public void updateUserInfo(String openid, String nickname, String avatarUrl,
                               Integer gender, String city, String province, String country) {
        Optional<User> optionalUser = userRepository.findByOpenid(openid);
        if (optionalUser.isPresent()) {
            User user = optionalUser.get();
            user.setNickname(nickname);
            user.setAvatarUrl(avatarUrl);
            user.setGender(gender);
            user.setCity(city);
            user.setProvince(province);
            user.setCountry(country);
            user.setUpdatedAt(LocalDateTime.now());
            userRepository.save(user);
        }
    }
}