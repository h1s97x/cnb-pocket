package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoAiChatCompletionsReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoAiChatCompletionsResult

interface AIApi {
    /**
     * POST {repo}/-/ai/chat/completions
     * AI 对话。AI chat completions.
     * 仅允许在 CNB 流水线中使用 CNB_TOKEN 调用。 CNB_TOKEN may only be used to call this API from within a CNB pipeline. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库完整路径。Full repository path.
     * @param request 对话参数，遵循 OpenAI 标准，部分字段可能因模型而异
     * @return [DtoAiChatCompletionsResult]
     */
    @POST("{repo}/-/ai/chat/completions")
    suspend fun aiChatCompletions(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoAiChatCompletionsReq): DtoAiChatCompletionsResult

}
