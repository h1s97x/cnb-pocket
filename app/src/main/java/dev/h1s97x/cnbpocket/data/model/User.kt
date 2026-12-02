package dev.h1s97x.cnbpocket.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /user` → dto.UsersResult（只声明本端用到的字段）。 */
@Serializable
data class CnbUser(
    @SerialName("username") val username: String,
    @SerialName("nickname") val nickname: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("bio") val bio: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("site") val site: String? = null,
    @SerialName("repo_count") val repoCount: Int = 0,
    @SerialName("public_repo_count") val publicRepoCount: Int = 0,
    @SerialName("stars_count") val starsCount: Int = 0,
    @SerialName("follower_count") val followerCount: Int = 0,
    @SerialName("follow_count") val followCount: Int = 0,
) {
    val displayName: String get() = nickname?.takeIf { it.isNotBlank() } ?: username
}

/** `GET /user/token/introspect` → dto.TokenIntrospection，用于登录后的权限自检。 */
@Serializable
data class TokenInfo(
    @SerialName("token_type") val tokenType: String? = null,
    @SerialName("delegate_name") val delegateName: String? = null,
    @SerialName("delegate_type") val delegateType: String? = null,
    @SerialName("scopes") val scopes: List<String> = emptyList(),
)
