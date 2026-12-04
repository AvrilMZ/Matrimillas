package ar.uba.fi.ingsoft1.product_example.config.security;

import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final String secret;
    private final Long expiration;

    @Autowired
    public JwtService(
            @Value("${jwt.access.secret}") String secret, @Value("${jwt.access.expiration}") Long expiration) {
        this.secret = secret;
        this.expiration = expiration;
    }

    public String createToken(JwtUserDetails claims) {
        return Jwts.builder()
                .subject(claims.username())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .claim("userId", claims.userId())
                .claim("role", claims.role())
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    public JwtUserDetails extractVerifiedUserDetails(String token) {
        try {
            var claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (!(claims.getSubject() instanceof String subject)
                    || !(claims.get("userId") instanceof Number userId)
                    || !(claims.get("role") instanceof String role)
                    || userId.doubleValue() <= 0
                    || userId.doubleValue() != Math.rint(userId.doubleValue())) {
                throw new JwtTokenException("JWT is missing required claims");
            }
            try {
                return new JwtUserDetails(userId.longValue(), subject, UserRole.valueOf(role));
            } catch (IllegalArgumentException exception) {
                throw new JwtTokenException("JWT contains an invalid role", exception);
            }
        } catch (JwtException | IllegalArgumentException exception) {
            throw new JwtTokenException("JWT could not be verified", exception);
        }
    }

    private SecretKey getSigningKey() {
        byte[] bytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(bytes);
    }
}
