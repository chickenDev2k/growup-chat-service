package jp.newbie.service

import io.smallrye.jwt.auth.principal.JWTParser
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject

@ApplicationScoped
class JwtValidator {

    @Inject
    lateinit var jwtParser: JWTParser

    /**
     * JWT を検証し、userId を返す
     */
    fun validateAndGetUserId(token: String): String {
        try {
            val jwt = jwtParser.parse(token)

            // 'subject' ではなく、'userId' というカスタムクレームを取得する
            return jwt.getClaim<String>("userId")
                ?: throw Exception("Token does not contain 'userId' claim")

        } catch (e: Exception) {
            throw RuntimeException("JWT validation failed: ${e.message}", e)
        }
    }
}
