package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoEmbeddingModel
import dev.h1s97x.cnbpocket.api.generated.models.DtoKnowledgeBaseInfoRes
import dev.h1s97x.cnbpocket.api.generated.models.DtoQueryKnowledgeBaseReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoQueryKnowledgeBaseRes
import dev.h1s97x.cnbpocket.api.generated.models.DtoSearchNpcRes

interface KnowledgeBaseApi {
    /**
     * DELETE {repo}/-/knowledge/base
     * 删除知识库。Delete knowledge base.
     * 删除指定仓库的知识库及所有关联的文档索引数据。 Delete the knowledge base and all associated document index data for the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 仓库。Repo.
     * @return [Unit]
     */
    @DELETE("{repo}/-/knowledge/base")
    suspend fun deleteKnowledgeBase(@Path("repo", encoded = true) repo: kotlin.String)

    /**
     * GET {repo}/-/knowledge/base
     * 获取知识库信息。Get knowledge base info.
     * 获取指定仓库的知识库配置、Embedding 模型信息和文档统计。 Get knowledge base configuration, embedding model info, and document statistics for the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 仓库。Repo.
     * @return [DtoKnowledgeBaseInfoRes]
     */
    @GET("{repo}/-/knowledge/base")
    suspend fun getKnowledgeBaseInfo(@Path("repo", encoded = true) repo: kotlin.String): DtoKnowledgeBaseInfoRes

    /**
     * GET {repo}/-/knowledge/embedding/models
     * 获取 Embedding 模型。List embedding models.
     * 获取平台可用的 Embedding 模型列表，包括模型名称和向量维度。 Get the list of available embedding models on the platform, including model name and vector dimension. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 500: Internal Server Error
     *
     * @param repo 仓库。Repo.
     * @return [kotlin.collections.List<DtoEmbeddingModel>]
     */
    @GET("{repo}/-/knowledge/embedding/models")
    suspend fun getModels(@Path("repo", encoded = true) repo: kotlin.String): kotlin.collections.List<DtoEmbeddingModel>

    /**
     * POST {repo}/-/knowledge/base/query
     * 查询知识库（已废弃）。Query knowledge base (deprecated).
     * 已废弃，请使用 GET 方法。 Deprecated, use GET instead. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 500: Internal Server Error
     *
     * @param repo 仓库。Repo.
     * @param query 查询内容。Query content.
     * @return [kotlin.collections.List<DtoQueryKnowledgeBaseRes>]
     */
    @POST("{repo}/-/knowledge/base/query")
    suspend fun queryKnowledgeBase(@Path("repo", encoded = true) repo: kotlin.String, @Body query: DtoQueryKnowledgeBaseReq): kotlin.collections.List<DtoQueryKnowledgeBaseRes>

    /**
     * GET {repo}/-/knowledge/base/query
     * 查询知识库。Query knowledge base.
     * 查询知识库，供 AI 模型检索相关文档使用。 Documentation: https://docs.cnb.cool/zh/ai/knowledge-base.html Query the knowledge base for AI model document retrieval. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 500: Internal Server Error
     *
     * @param repo 仓库。Repo.
     * @param query 查询语句。Query text.
     * @param topK 返回结果数量，默认 5。Number of results to return, default 5. (optional)
     * @param scoreThreshold 分数阈值，默认 0。Score threshold, default 0. (optional)
     * @param metadataFilteringConditions 元数据过滤条件，JSON 字符串 (optional)
     * @return [kotlin.collections.List<DtoQueryKnowledgeBaseRes>]
     */
    @GET("{repo}/-/knowledge/base/query")
    suspend fun queryKnowledgeBaseGet(@Path("repo", encoded = true) repo: kotlin.String, @Query("query") query: kotlin.String, @Query("top_k") topK: kotlin.Int? = null, @Query("score_threshold") scoreThreshold: java.math.BigDecimal? = null, @Query("metadata_filtering_conditions") metadataFilteringConditions: kotlin.String? = null): kotlin.collections.List<DtoQueryKnowledgeBaseRes>

    /**
     * GET search/npc
     * 搜索 NPC 角色。Search NPC characters.
     * 根据关键词全局语义搜索 NPC 角色，返回匹配结果按相关性排序。 Semantically search NPC characters by keyword, returning results sorted by relevance. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r,repo-code:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 500: Internal Server Error
     *
     * @param key 搜索关键词。Search keyword.
     * @param topN 返回结果数量，最大20。Number of results to return, max 20. (optional)
     * @return [kotlin.collections.List<DtoSearchNpcRes>]
     */
    @GET("search/npc")
    suspend fun searchNpc(@Query("key") key: kotlin.String, @Query("top_n") topN: kotlin.Int? = null): kotlin.collections.List<DtoSearchNpcRes>

}
