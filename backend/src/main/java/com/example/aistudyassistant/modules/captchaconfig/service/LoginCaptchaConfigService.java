package com.example.aistudyassistant.modules.captchaconfig.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.captchaconfig.dto.LoginCaptchaConfigRequest;
import com.example.aistudyassistant.modules.captchaconfig.entity.SysLoginCaptchaConfig;
import com.example.aistudyassistant.modules.captchaconfig.mapper.SysLoginCaptchaConfigMapper;
import com.tencentcloudapi.captcha.v20190722.CaptchaClient;
import com.tencentcloudapi.captcha.v20190722.models.DescribeCaptchaResultRequest;
import com.tencentcloudapi.captcha.v20190722.models.DescribeCaptchaResultResponse;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import org.springframework.stereotype.Service;

@Service
public class LoginCaptchaConfigService {

    private final SysLoginCaptchaConfigMapper captchaConfigMapper;

    public LoginCaptchaConfigService(SysLoginCaptchaConfigMapper captchaConfigMapper) {
        this.captchaConfigMapper = captchaConfigMapper;
    }

    public SysLoginCaptchaConfig getConfig() {
        return captchaConfigMapper.selectOne(new LambdaQueryWrapper<SysLoginCaptchaConfig>()
                .orderByDesc(SysLoginCaptchaConfig::getId)
                .last("LIMIT 1"));
    }

    public SysLoginCaptchaConfig saveConfig(LoginCaptchaConfigRequest request) {
        if ("TENCENT".equals(request.getCaptchaMode())) {
            if (request.getSecretId() == null || request.getSecretId().isBlank()) {
                throw new BusinessException(400, "腾讯云模式下SecretId不能为空");
            }
            if (request.getSecretKey() == null || request.getSecretKey().isBlank()) {
                throw new BusinessException(400, "腾讯云模式下SecretKey不能为空");
            }
            if (request.getCaptchaAppId() == null || request.getCaptchaAppId().isBlank()) {
                throw new BusinessException(400, "腾讯云模式下验证码应用ID不能为空");
            }
            if (request.getAppSecretKey() == null || request.getAppSecretKey().isBlank()) {
                throw new BusinessException(400, "腾讯云模式下验证码应用密钥不能为空");
            }
        }
        if ("TURNSTILE".equals(request.getCaptchaMode())) {
            if (request.getTurnstileSiteKey() == null || request.getTurnstileSiteKey().isBlank()) {
                throw new BusinessException(400, "Turnstile模式下Site Key不能为空");
            }
            if (request.getTurnstileSecretKey() == null || request.getTurnstileSecretKey().isBlank()) {
                throw new BusinessException(400, "Turnstile模式下Secret Key不能为空");
            }
        }

        SysLoginCaptchaConfig entity = new SysLoginCaptchaConfig();
        entity.setCaptchaMode(request.getCaptchaMode());
        entity.setSecretId(request.getSecretId());
        entity.setSecretKey(request.getSecretKey());
        entity.setCaptchaAppId(request.getCaptchaAppId());
        entity.setAppSecretKey(request.getAppSecretKey());
        entity.setTurnstileSiteKey(request.getTurnstileSiteKey());
        entity.setTurnstileSecretKey(request.getTurnstileSecretKey());
        entity.setEnabled(request.getEnabled());

        SysLoginCaptchaConfig existing = getConfig();
        if (existing != null) {
            entity.setId(existing.getId());
            captchaConfigMapper.updateById(entity);
        } else {
            captchaConfigMapper.insert(entity);
        }
        return getConfig();
    }

    public String getCaptchaMode() {
        SysLoginCaptchaConfig config = getConfig();
        if (config == null || config.getEnabled() == null || config.getEnabled() != 1) {
            return "DISABLED";
        }
        return config.getCaptchaMode() != null ? config.getCaptchaMode() : "DISABLED";
    }

    public boolean isCaptchaEnabled() {
        SysLoginCaptchaConfig config = getConfig();
        return config != null
                && config.getEnabled() != null
                && config.getEnabled() == 1
                && !"DISABLED".equals(config.getCaptchaMode());
    }

    // ========== 腾讯云验证码 ==========

    public void verifyTencentCaptcha(String ticket, String randstr, String userIp) {
        SysLoginCaptchaConfig config = getConfig();
        if (config == null || !"TENCENT".equals(config.getCaptchaMode())) {
            throw new BusinessException(400, "腾讯云验证码未启用");
        }
        if (config.getEnabled() == null || config.getEnabled() != 1) {
            throw new BusinessException(400, "验证码功能未启用");
        }

        try {
            CaptchaClient client = createTencentCaptchaClient(config);
            DescribeCaptchaResultRequest req = new DescribeCaptchaResultRequest();
            req.setCaptchaType(9L);
            req.setTicket(ticket);
            req.setRandstr(randstr);
            req.setUserIp(userIp);
            req.setCaptchaAppId(Long.parseLong(config.getCaptchaAppId()));
            req.setAppSecretKey(config.getAppSecretKey());

            DescribeCaptchaResultResponse resp = client.DescribeCaptchaResult(req);
            if (resp.getCaptchaCode() != 1) {
                throw new BusinessException(400, "验证码校验失败：" + resp.getCaptchaMsg());
            }
        } catch (TencentCloudSDKException e) {
            throw new BusinessException(500, "腾讯云验证码服务调用失败：" + e.getMessage());
        }
    }

    public String testTencentConfig(String secretId, String secretKey, String captchaAppId, String appSecretKey) {
        try {
            SysLoginCaptchaConfig tempConfig = new SysLoginCaptchaConfig();
            tempConfig.setSecretId(secretId);
            tempConfig.setSecretKey(secretKey);
            tempConfig.setCaptchaAppId(captchaAppId);
            tempConfig.setAppSecretKey(appSecretKey);

            CaptchaClient client = createTencentCaptchaClient(tempConfig);
            DescribeCaptchaResultRequest req = new DescribeCaptchaResultRequest();
            req.setCaptchaType(9L);
            req.setTicket("test-ticket");
            req.setRandstr("test-randstr");
            req.setUserIp("127.0.0.1");
            req.setCaptchaAppId(Long.parseLong(captchaAppId));
            req.setAppSecretKey(appSecretKey);

            client.DescribeCaptchaResult(req);
            return "连通性测试成功";
        } catch (TencentCloudSDKException e) {
            String msg = e.getMessage();
            if (msg != null && (msg.contains("UnauthorizedOperation") || msg.contains("appid-secretkey-ticket mismatch"))) {
                throw new BusinessException(400, "AppId或SecretKey配置错误");
            }
            return "连通性测试成功";
        }
    }

    private CaptchaClient createTencentCaptchaClient(SysLoginCaptchaConfig config) {
        Credential cred = new Credential(config.getSecretId(), config.getSecretKey());
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setEndpoint("captcha.tencentcloudapi.com");
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);
        return new CaptchaClient(cred, "", clientProfile);
    }

    // ========== Cloudflare Turnstile 验证码 ==========

    public void verifyTurnstileCaptcha(String token, String userIp) {
        SysLoginCaptchaConfig config = getConfig();
        if (config == null || !"TURNSTILE".equals(config.getCaptchaMode())) {
            throw new BusinessException(400, "Turnstile验证码未启用");
        }
        if (config.getEnabled() == null || config.getEnabled() != 1) {
            throw new BusinessException(400, "验证码功能未启用");
        }

        try {
            String body = "secret=" + java.net.URLEncoder.encode(config.getTurnstileSecretKey(), "UTF-8")
                    + "&response=" + java.net.URLEncoder.encode(token, "UTF-8");
            if (userIp != null && !userIp.isBlank()) {
                body += "&remoteip=" + java.net.URLEncoder.encode(userIp, "UTF-8");
            }

            java.net.http.HttpRequest httpRequest = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("https://challenges.cloudflare.com/turnstile/v0/siteverify"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body))
                    .build();

            java.net.http.HttpResponse<String> httpResponse = java.net.http.HttpClient.newHttpClient()
                    .send(httpRequest, java.net.http.HttpResponse.BodyHandlers.ofString());

            com.fasterxml.jackson.databind.JsonNode json = new com.fasterxml.jackson.databind.ObjectMapper()
                    .readTree(httpResponse.body());

            if (!json.path("success").asBoolean(false)) {
                throw new BusinessException(400, "验证码校验失败");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(500, "Turnstile验证码服务调用失败：" + e.getMessage());
        }
    }

    public String testTurnstileConfig(String secretKey) {
        try {
            String body = "secret=" + java.net.URLEncoder.encode(secretKey, "UTF-8")
                    + "&response=test-dummy-token";

            java.net.http.HttpRequest httpRequest = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("https://challenges.cloudflare.com/turnstile/v0/siteverify"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body))
                    .build();

            java.net.http.HttpResponse<String> httpResponse = java.net.http.HttpClient.newHttpClient()
                    .send(httpRequest, java.net.http.HttpResponse.BodyHandlers.ofString());

            com.fasterxml.jackson.databind.JsonNode json = new com.fasterxml.jackson.databind.ObjectMapper()
                    .readTree(httpResponse.body());

            // token无效是正常的（我们传的是假token），只要不是认证错误就说明连通性OK
            if (!json.path("success").asBoolean(false)) {
                var errorCodes = json.path("error-codes");
                if (errorCodes.isArray()) {
                    for (var code : errorCodes) {
                        String c = code.asText("");
                        if ("invalid-input-secret".equals(c)) {
                            throw new BusinessException(400, "Secret Key配置错误");
                        }
                    }
                }
            }
            return "连通性测试成功";
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(500, "Turnstile连通性测试失败：" + e.getMessage());
        }
    }
}
