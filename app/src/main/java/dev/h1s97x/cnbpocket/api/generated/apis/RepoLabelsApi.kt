package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiLabel
import dev.h1s97x.cnbpocket.api.generated.models.ApiPatchLabelForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostLabelForm
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError

interface RepoLabelsApi {
    /**
     * DELETE {repo}/-/labels/{name}
     * 删除仓库标签。Delete repository label.
     * 删除指定名称的仓库标签。如果该标签已被 Issue 或合并请求引用，删除后相关引用将自动移除。操作成功后返回 204 无内容响应。 Delete the repository label with the specified name. If the label is referenced by issues 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 204: No Content
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param name 标签名称。Tag name.
     * @return [Unit]
     */
    @DELETE("{repo}/-/labels/{name}")
    suspend fun deleteLabel(@Path("repo", encoded = true) repo: kotlin.String, @Path("name") name: kotlin.String)

    /**
     * GET {repo}/-/labels
     * 查询仓库标签列表。List repository labels.
     * 分页查询指定仓库中定义的所有标签。通过关键词模糊搜索标签名称，返回每个标签的名称、颜色、描述等信息。 Paginate all labels defined in the specified repository. Supports fuzzy search by keyword. Returns the name, color, and description of each label. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @param keyword 标签搜索关键词，支持模糊匹配。Label search keyword, supports fuzzy matching. (optional)
     * @return [kotlin.collections.List<ApiLabel>]
     */
    @GET("{repo}/-/labels")
    suspend fun listLabels(@Path("repo", encoded = true) repo: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("keyword") keyword: kotlin.String? = null): kotlin.collections.List<ApiLabel>

    /**
     * PATCH {repo}/-/labels/{name}
     * 更新仓库标签。Update repository label.
     * 更新指定名称的仓库标签信息，包括名称、颜色、描述等字段。支持部分更新，仅传入需要修改的字段即可。 Update label information of the specified name in the repository, including name, color, description, etc. Supports partial updates; only pass the fields that need to be changed. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param name 标签名称。Tag name.
     * @param patchLabelForm Patch Label Form
     * @return [ApiLabel]
     */
    @PATCH("{repo}/-/labels/{name}")
    suspend fun patchLabel(@Path("repo", encoded = true) repo: kotlin.String, @Path("name") name: kotlin.String, @Body patchLabelForm: ApiPatchLabelForm): ApiLabel

    /**
     * POST {repo}/-/labels
     * 创建仓库标签。Create repository label.
     * 在指定仓库中创建一个新的标签。需要通过请求体指定标签名称、颜色等信息。创建成功后返回标签详情。 Create a new label in the specified repository. Specify label name, color, etc. in the request body. Returns label details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param postLabelForm 创建标签表单。Post Label Form.
     * @return [ApiLabel]
     */
    @POST("{repo}/-/labels")
    suspend fun postLabel(@Path("repo", encoded = true) repo: kotlin.String, @Body postLabelForm: ApiPostLabelForm): ApiLabel

}
