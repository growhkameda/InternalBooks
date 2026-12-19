package com.example.internalbooks.utils;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.function.Function;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * JWT の発行と読み取り（jjwt 0.12 以降の書き方）
 *
 * HS256 の鍵は 32 バイト（256 ビット）以上が必要。短いと起動時に WeakKeyException になる。
 * 本番では環境変数 JWT_SECRET に、openssl rand -hex 32 などで作った値を入れる。
 */
@Component
public class JwtUtil {

    /** トークンの有効期間（10時間） */
    private static final long EXPIRATION_MILLIS = 1000L * 60 * 60 * 10;

    private final SecretKey secretKey;

    // 開発用の既定値は 32 バイト以上にしてある（本番では必ず jwt.secret を設定する）
    public JwtUtil(@Value("${jwt.secret:internalbooks-local-development-secret-key-0123456789}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // トークンからユーザー名を取得
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    // ユーザーIDを取得する
    public Integer extractUserId(String token) {
        Claims claims = extractAllClaims(token);
        return claims.get("userId", Integer.class);
    }

    // isAdminを取得する
    public Boolean extractIsAdmin(String token) {
        Claims claims = extractAllClaims(token);
        return claims.get("isAdmin", Boolean.class);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    // 署名を検証してから中身を取り出す（改ざん・期限切れは例外になる）
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    // ユーザー名からトークンを生成
    public String generateToken(String userName, int userId, boolean isAdmin) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(userName)
                .claim("userId", userId)     // ユーザーIDをトークンに含める
                .claim("isAdmin", isAdmin)   // isAdminをトークンに含める
                .issuedAt(new Date(now))
                .expiration(new Date(now + EXPIRATION_MILLIS))
                .signWith(secretKey)         // 鍵の長さから HS256 などを自動で選ぶ
                .compact();
    }

    // トークンの有効性を検証
    public Boolean validateToken(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

}
