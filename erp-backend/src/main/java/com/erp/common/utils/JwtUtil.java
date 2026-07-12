package com.erp.common.utils;

import cn.hutool.core.date.DateUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT签发、解析工具
 */
public class JwtUtil {
    // 密钥 项目上线放入环境变量
    private static final String SECRET_STR = "erp2026secretkey123456erpbackend";
    // token有效期 7天 毫秒
    private static final long EXPIRE_TIME = 7 * 24 * 60 * 60 * 1000;

    private static SecretKey getSecretKey() {
        byte[] bytes = SECRET_STR.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(bytes);
    }

    /**
     * 生成token，存储userId
     */
    public static String createToken(Long userId) {
        Date now = new Date();
        Date expireDate = DateUtil.offsetMillisecond(now, (int) EXPIRE_TIME);
        return Jwts.builder()
                .setSubject(userId.toString())
                .setIssuedAt(now)
                .setExpiration(expireDate)
                .signWith(getSecretKey())
                .compact();
    }

    /**
     * 解析token获取userId
     */
    public static Long getUserId(String token) {
        // 过滤所有非法字符（保留JWT必需的字符：A-Z, a-z, 0-9, -, _, =, .）
        // JWT格式为 header.payload.signature，必须保留点号（.）
        String cleanToken = token.replaceAll("[^A-Za-z0-9\\-_.=]", "");
        
        // 验证token格式是否正确（JWT必须包含两个点分隔符）
        if (!cleanToken.contains(".")) {
            throw new IllegalArgumentException("无效的JWT格式，缺少分隔符");
        }
        
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getSecretKey())
                .build()
                .parseClaimsJws(cleanToken)
                .getBody();
        return Long.parseLong(claims.getSubject());
    }
}