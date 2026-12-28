package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoRepos4UserBase

interface SearchApi {

    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsListPublicRepos(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }


    /**
    * enum for parameter flagsMatch
    */
    @Serializable
    enum class FlagsMatchListPublicRepos(val value: kotlin.String) {
        @SerialName(value = "intersection") intersection("intersection"),
        @SerialName(value = "union") union("union")
    }


    /**
    * enum for parameter orderBy
    */
    @Serializable
    enum class OrderByListPublicRepos(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "last_updated_at") last_updated_at("last_updated_at"),
        @SerialName(value = "stars") stars("stars"),
        @SerialName(value = "forks") forks("forks")
    }

    /**
     * GET search/public-repos
     * 搜索资源。Search resources.
     * 根据关键字搜索公开仓库列表。 Search public repositories by keyword. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param key 键名。Key name. (optional)
     * @param flags 仓库类型标记，逗号分隔。Repository type flags, comma separated (optional)
     * @param flagsMatch flags 多值匹配：intersection 全部命中、union 任一命中。Multi-flag match mode. (optional, default to FlagsMatch.intersection)
     * @param orderBy 排序类型；仅在 key 为空时生效。Sort type; effective only when key is empty. (optional)
     * @param desc 排序顺序。Sort order. (optional, default to true)
     * @param topN 排行前N位，默认10，最大值100。Top N, default 10, max 100. (optional, default to 10)
     * @return [kotlin.collections.List<DtoRepos4UserBase>]
     */
    @GET("search/public-repos")
    suspend fun listPublicRepos(@Query("key") key: kotlin.String? = null, @Query("flags") flags: FlagsListPublicRepos? = null, @Query("flags_match") flagsMatch: FlagsMatchListPublicRepos? = FlagsMatchListPublicRepos.intersection, @Query("order_by") orderBy: OrderByListPublicRepos? = null, @Query("desc") desc: kotlin.Boolean? = true, @Query("topN") topN: kotlin.Int? = 10): kotlin.collections.List<DtoRepos4UserBase>

}
