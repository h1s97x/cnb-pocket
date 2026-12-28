package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiAssetGroup
import dev.h1s97x.cnbpocket.api.generated.models.ApiBodyRevision
import dev.h1s97x.cnbpocket.api.generated.models.ApiBodyRevisionDetail
import dev.h1s97x.cnbpocket.api.generated.models.ApiDeleteIssueAssigneesForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiIssue
import dev.h1s97x.cnbpocket.api.generated.models.ApiIssueActivity
import dev.h1s97x.cnbpocket.api.generated.models.ApiIssueAssetUploadURL
import dev.h1s97x.cnbpocket.api.generated.models.ApiIssueComment
import dev.h1s97x.cnbpocket.api.generated.models.ApiIssueDetail
import dev.h1s97x.cnbpocket.api.generated.models.ApiIssueProperty
import dev.h1s97x.cnbpocket.api.generated.models.ApiIssuePropertyUpdateResult
import dev.h1s97x.cnbpocket.api.generated.models.ApiLabel
import dev.h1s97x.cnbpocket.api.generated.models.ApiPatchIssueAssigneesForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPatchIssueCommentForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPatchIssueForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostAssetGroupForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostIssueAssetUploadURLForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostIssueAssigneesForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostIssueCommentForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostIssueForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostIssueLabelsForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPutIssueLabelsForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiRepoProperty
import dev.h1s97x.cnbpocket.api.generated.models.ApiUserInfo
import dev.h1s97x.cnbpocket.api.generated.models.ApiUserIssue
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiIssuePropertiesForm

interface IssuesApi {
    /**
     * GET {repo}/-/issues/{number}/assignees/{assignee}
     * 检查用户可分配性。Check user assignability.
     * 检查指定用户是否有权限被分配为该 Issue 的处理人。若该用户可被分配，返回 204 无内容响应；若不具分配资格（如非仓库协作者），返回 400 错误。可在分配处理人之前进行权限预校验。调用者需具有仓库 Reporter 及以上角色（保密仓库需 Master 及以上角色）。 Check whether a specific user can be assigned as an assignee of the issue. Returns 204 No Content if the user can be assigned; returns 400 if the user is not eligible (e.g., not a repository collaborator). Can be used to pre-validate permissions before assigning. Requires Reporter role or higher (Master or higher for secret repositories). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 204: No Content
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param assignee Issue处理人用户名。
     * @return [Unit]
     */
    @GET("{repo}/-/issues/{number}/assignees/{assignee}")
    suspend fun canUserBeAssignedToIssue(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Path("assignee") assignee: kotlin.String)

    /**
     * POST {repo}/-/issues
     * 创建 Issue。Create issue.
     * 在指定仓库中创建 Issue。需要通过请求体传入标题等必填信息，可选设置描述、标签、处理人、优先级等字段。创建成功后返回完整的 Issue 详情。 设置 labels 和 assignees 需要仓库 Reporter 及以上角色；设置 priority 需要 Reporter 及以上角色，保密仓库需要 Master 及以上角色。无相应权限时可移除这些字段后创建。 Create an issue in the specified repository. The request body must include title and other required fields. Setting labels or assignees requires the Reporter role or higher. Setting priority requires Reporter or higher, or Master or higher for secret repositories. If the caller lacks the required role, remove these fields and retry. Returns full issue details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 201: Created
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param postIssueForm 创建Issue表单。Post Issue Form.
     * @return [ApiIssueDetail]
     */
    @POST("{repo}/-/issues")
    suspend fun createIssue(@Path("repo", encoded = true) repo: kotlin.String, @Body postIssueForm: ApiPostIssueForm): ApiIssueDetail

    /**
     * DELETE {repo}/-/issues/{number}/assignees
     * 移除 Issue 处理人。Remove issue assignee.
     * 从指定 Issue 中移除一个或多个处理人。操作成功后返回更新后的 Issue 详情。如果传入的用户不在当前处理人列表中，该用户会被静默忽略。调用者需具有仓库 Reporter 及以上角色（保密仓库需 Master 及以上角色）。 Remove one or more assignees from the specified issue. Returns the updated issue details on success. Users not in the current assignee list will be silently ignored. Requires Reporter role or higher (Master or higher for secret repositories). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param deleteIssueAssigneesForm 删除Issue经办人表单。Delete Issue Assignees Form.
     * @return [ApiIssueDetail]
     */
    @HTTP(method = "DELETE", path = "{repo}/-/issues/{number}/assignees", hasBody = true)
    suspend fun deleteIssueAssignees(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body deleteIssueAssigneesForm: ApiDeleteIssueAssigneesForm): ApiIssueDetail

    /**
     * DELETE {repo}/-/issues/{number}/labels/{name}
     * 移除 Issue 标签。Remove issue label.
     * 从指定 Issue 中移除一个标签，并返回该 Issue 上剩余的标签列表。如果指定的标签不存在于该 Issue 上，将返回 404 错误。调用者需具有仓库 Reporter 及以上角色（保密仓库需 Master 及以上角色）。 Remove a single label from the specified issue and return the remaining labels. Returns 404 if the specified label does not exist on the issue. Requires Reporter role or higher (Master or higher for secret repositories). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param name 标签名称。Tag name.
     * @return [ApiLabel]
     */
    @DELETE("{repo}/-/issues/{number}/labels/{name}")
    suspend fun deleteIssueLabel(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Path("name") name: kotlin.String): ApiLabel

    /**
     * DELETE {repo}/-/issues/{number}/labels
     * 删除 Issue 标签。Delete issue labels.
     * 移除指定 Issue 上的所有标签。操作成功后返回 204 无内容响应。此操作不可逆，执行后该 Issue 将不再关联任何标签。调用者需具有仓库 Reporter 及以上角色（保密仓库需 Master 及以上角色）。 Remove all labels from the specified issue. Returns 204 No Content on success. This operation is irreversible; the issue will no longer have any labels associated. Requires Reporter role or higher (Master or higher for secret repositories). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 204: No Content
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @return [Unit]
     */
    @DELETE("{repo}/-/issues/{number}/labels")
    suspend fun deleteIssueLabels(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int)

    /**
     * DELETE {repo}/-/files/{filePath}
     * 删除上传附件。Delete uploaded file.
     * 删除 UploadFiles 上传的附件。 Delete a file uploaded via UploadFiles. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param filePath 文件访问链接的files后半部分，比如链接是 https://cnb.cool/cnb/feedback/-/files/abc/1234abcd/test.zip，filePath 就是 abc/1234abcd/test.zip。
     * @return [Unit]
     */
    @DELETE("{repo}/-/files/{filePath}")
    suspend fun deleteRepoFiles(@Path("repo", encoded = true) repo: kotlin.String, @Path("filePath") filePath: kotlin.String)

    /**
     * DELETE {repo}/-/imgs/{imgPath}
     * 删除上传图片。Delete uploaded image.
     * 删除 UploadImgs 上传的图片。 Delete an image uploaded via UploadImgs. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param imgPath 图片访问链接的imgs后半部分，比如链接是 https://cnb.cool/cnb/feedback/-/imgs/abc/1234abcd.png，imgPath 就是 abc/1234abcd.png。
     * @return [Unit]
     */
    @DELETE("{repo}/-/imgs/{imgPath}")
    suspend fun deleteRepoImgs(@Path("repo", encoded = true) repo: kotlin.String, @Path("imgPath") imgPath: kotlin.String)

    /**
     * GET {repo}/-/files/{filePath}
     * 获取 Issue/PR 文件。Get issue/PR files.
     * 获取与 Issue/PR 无关联的文件二进制内容。有关联的文件使用 GetIssueFiles 和 GetPrFiles。 后续版本可能移出 Assets 分类。 This endpoint only retrieves files not associated with any issue or pull request. For associated files, use GetIssueFiles and GetPrFiles. This endpoint may be moved out of the Assets category in future versions. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repository path.
     * @param filePath 文件路径，从完整 URL 中提取的路径部分。File path extracted from the full URL, e.g. path/to/file.txt.
     * @return [Unit]
     */
    @GET("{repo}/-/files/{filePath}")
    suspend fun getFiles(@Path("repo", encoded = true) repo: kotlin.String, @Path("filePath") filePath: kotlin.String)

    /**
     * GET {repo}/-/imgs/{imgPath}
     * 获取 Issue/PR 图片。Get issue/PR images.
     * 获取与 Issue/PR 无关联的图片二进制内容。有关联的图片使用 GetIssueImgs 和 GetPrImgs。 后续版本可能移出 Assets 分类。 This endpoint only retrieves images not associated with any issue or pull request. For associated images, use GetIssueImgs and GetPrImgs. This endpoint may be moved out of the Assets category in future versions. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repository path.
     * @param imgPath 图片路径，从完整 URL 中提取的路径部分。Image path extracted from the full URL, e.g. to/img.png.
     * @return [Unit]
     */
    @GET("{repo}/-/imgs/{imgPath}")
    suspend fun getImgs(@Path("repo", encoded = true) repo: kotlin.String, @Path("imgPath") imgPath: kotlin.String)

    /**
     * GET {repo}/-/issues/{number}
     * 获取 Issue。Get issue.
     * 根据 Issue 编号获取指定仓库中的单个 Issue 详情，包括标题、描述、状态、标签、处理人、优先级等完整信息。如果 Issue 不存在或当前用户无权访问，将返回 404 错误。 Get the full details of a single issue in the specified repository by issue number, including title, description, state, labels, assignees, priority, etc. Returns 404 if the issue does not exist or the user lacks access. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @return [ApiIssueDetail]
     */
    @GET("{repo}/-/issues/{number}")
    suspend fun getIssue(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int): ApiIssueDetail

    /**
     * GET {repo}/-/issues/{number}/comments/{comment_id}
     * 查询 Issue 评论。List issue comments.
     * 根据评论 ID 获取指定 Issue 下的单条评论详情，包括评论内容、作者及创建/更新时间等信息。 Get details of a single comment in the specified issue by comment ID, including comment content, author, and creation/update time. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param commentId Issue评论唯一标识编号。
     * @return [ApiIssueComment]
     */
    @GET("{repo}/-/issues/{number}/comments/{comment_id}")
    suspend fun getIssueComment(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Path("comment_id") commentId: kotlin.Int): ApiIssueComment

    /**
     * GET {repo}/-/files/issues/{file_path}
     * 获取 Issue 文件。Get issue files.
     * 获取与 Issue 关联的文件二进制内容。 Returns the binary content of the file. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param filePath 文件路径，从完整 URL 中提取的路径部分。File path extracted from the full URL, e.g. path/to/file.txt.
     * @return [Unit]
     */
    @GET("{repo}/-/files/issues/{file_path}")
    suspend fun getIssueFiles(@Path("repo", encoded = true) repo: kotlin.String, @Path("file_path") filePath: kotlin.String)

    /**
     * GET {repo}/-/imgs/issues/{img_path}
     * 获取 Issue 图片。Get issue images.
     * 获取与 Issue 关联的图片二进制内容。 Returns the binary content of the image. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param imgPath 图片路径，从完整 URL 中提取的路径部分。Image path extracted from the full URL, e.g. path/to/image.png.
     * @return [Unit]
     */
    @GET("{repo}/-/imgs/issues/{img_path}")
    suspend fun getIssueImgs(@Path("repo", encoded = true) repo: kotlin.String, @Path("img_path") imgPath: kotlin.String)

    /**
     * GET {repo}/-/issues/{number}/property
     * 获取 Issue 自定义属性。Get issue custom properties.
     * 查询指定 Issue 的自定义属性及其当前值。返回仓库中所有可见属性（未赋值时 value 为空），以及该 Issue 上已赋值的不可见属性。支持通过 key 全匹配查询。 Get custom properties and their current values of the specified issue. Returns all visible properties (empty value if unassigned) and invisible properties assigned on the issue. Supports exact match by key. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param key 自定义属性键名，全匹配。Custom property key, exact match. (optional)
     * @return [kotlin.collections.List<ApiIssueProperty>]
     */
    @GET("{repo}/-/issues/{number}/property")
    suspend fun getIssueProperties(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Query("key") key: kotlin.String? = null): kotlin.collections.List<ApiIssueProperty>

    /**
     * GET {repo}/-/issues/{number}/revisions/{revision_id}
     * 获取 Issue 内容修订详情。Get issue revision details.
     * 获取指定 Issue 正文某次修订的详细内容。已软删除的修订仅返回元数据，正文内容为空字符串。 Get detailed content of a specific revision of the issue body. Soft-deleted revisions return metadata only with an empty body. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。Issue number.
     * @param revisionId 修订 ID。Revision ID.
     * @return [ApiBodyRevisionDetail]
     */
    @GET("{repo}/-/issues/{number}/revisions/{revision_id}")
    suspend fun getIssueRevision(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Path("revision_id") revisionId: kotlin.String): ApiBodyRevisionDetail

    /**
     * GET {repo}/-/issues/batch
     * 批量查询 Issue。Batch get issues.
     * 根据 Issue 编号列表批量查询指定仓库中的多个 Issue 概要信息（不含正文内容），一次最多支持 100 个编号。返回顺序未定义，调用方需按 &#x60;number&#x60; 自行组装。 Batch get summary information of multiple issues in the specified repository by their numbers (body content is not included). A maximum of 100 numbers per request. Response order is unspecified; callers should key results by &#x60;number&#x60;. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param numbers Issue 编号列表，多个编号用英文逗号分隔，一次最多 100 个。示例：&#x60;?numbers&#x3D;1,2,3&#x60;。Issue number list, comma-separated; up to 100 per request. Example: &#x60;?numbers&#x3D;1,2,3&#x60;.
     * @return [kotlin.collections.List<ApiIssue>]
     */
    @GET("{repo}/-/issues/batch")
    suspend fun getIssuesInBatch(@Path("repo", encoded = true) repo: kotlin.String, @Query("numbers") numbers: CSVParams): kotlin.collections.List<ApiIssue>

    /**
     * GET {repo}/-/issues/{number}/activities
     * 查询 Issue 动态。List issue activities.
     * 分页查询指定 Issue 的时间线动态列表（Timeline Activity）。动态记录包括状态变更、标签变更、处理人变更、评论等所有与该 Issue 相关的历史操作事件，按时间顺序排列。 Paginate the timeline activity of the specified issue. Activities include state changes, label changes, assignee changes, comments, and all other historical events, ordered by time. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiIssueActivity>]
     */
    @GET("{repo}/-/issues/{number}/activities")
    suspend fun listIssueActivities(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiIssueActivity>

    /**
     * GET {repo}/-/issues/{number}/activities/latest/{id}
     * 查询 Issue 最新动态。Get latest issue activity.
     * 查询指定动态 ID 之后产生的所有新动态记录。适用于增量拉取场景：客户端已获取到某一动态 ID，通过此接口获取该 ID 之后的所有最新变更，无需重新拉取完整时间线。返回结果不分页，一次性返回所有新增动态。 Get all new timeline events after the specified event ID. Ideal for incremental fetching. Once the client has obtained a certain event ID, this endpoint retrieves all new changes after that ID without re-fetching the timeline. Results are not paginated; all new events are returned at once. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param id Activity ID，查询此 ID 之后的动态。
     * @return [kotlin.collections.List<ApiIssueActivity>]
     */
    @GET("{repo}/-/issues/{number}/activities/latest/{id}")
    suspend fun listIssueActivitiesLatest(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Path("id") id: kotlin.Int): kotlin.collections.List<ApiIssueActivity>

    /**
     * GET {repo}/-/issues/{number}/assignees
     * 查询 Issue 处理人。List issue assignees.
     * 查询指定 Issue 当前分配的所有处理人列表，返回每个处理人的用户基本信息。 Get the list of all currently assigned assignees for the specified issue, returning basic user information for each. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @return [kotlin.collections.List<ApiUserInfo>]
     */
    @GET("{repo}/-/issues/{number}/assignees")
    suspend fun listIssueAssignees(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String): kotlin.collections.List<ApiUserInfo>

    /**
     * GET {repo}/-/issues/{number}/comments
     * 查询 Issue 评论。List issue comments.
     * 分页查询指定 Issue 下的所有评论列表。支持按创建时间或更新时间进行升序或降序排列。返回结果包含评论内容、作者信息及时间戳等。 Paginate all comments under the specified issue. Supports ascending or descending ordering by creation or update time. Returns comment content, author information, and timestamps. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param sort 排序方式。支持 created, updated 升序; -created, -updated 降序 (optional, default to "created")
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiIssueComment>]
     */
    @GET("{repo}/-/issues/{number}/comments")
    suspend fun listIssueComments(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Query("sort") sort: kotlin.String? = "created", @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiIssueComment>

    /**
     * GET {repo}/-/issues/{number}/labels
     * 查询 Issue 标签。List issue labels.
     * 分页查询指定 Issue 上关联的所有标签列表。返回每个标签的名称、颜色、描述等信息。 Paginate all labels associated with the specified issue. Returns each label&#39;s name, color, description, and other information. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiLabel>]
     */
    @GET("{repo}/-/issues/{number}/labels")
    suspend fun listIssueLabels(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiLabel>

    /**
     * GET {repo}/-/issues/{number}/revisions
     * 查询 Issue 内容修订历史。List issue revisions.
     * 查询指定 Issue 正文的所有修订历史记录（按时间倒序排列，最新在前）。 List all revision history records of the specified issue body in reverse chronological order. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。Issue number.
     * @return [kotlin.collections.List<ApiBodyRevision>]
     */
    @GET("{repo}/-/issues/{number}/revisions")
    suspend fun listIssueRevisions(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int): kotlin.collections.List<ApiBodyRevision>

    /**
     * GET {repo}/-/issues
     * 查询仓库 Issue 列表。List repository issues.
     * 分页查询指定仓库中的 Issue 列表。支持按状态、关键词、优先级、标签、创建者、处理人、关单人等条件进行筛选，并可指定排序方式。关键词搜索支持在标题和内容中模糊匹配。标签过滤支持\&quot;包含任一\&quot;和\&quot;包含全部\&quot;两种操作模式。 Paginate the issue list of the specified repository. Supports filtering by state, keyword, priority, labels, author, assignees, closers, and specifying sort order. Keyword search supports fuzzy matching in title and content. Label filtering supports \&quot;contains any\&quot; and \&quot;contains all\&quot; modes. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param page 分页页码，输入值小于1，则调整为1。Page number. Values less than 1 are adjusted to 1. (optional, default to 1)
     * @param pageSize 分页大小,&lt;0为10,&gt;100为100. Page size, clamped to 10 if &lt;0 or 100 if &gt;100. (optional, default to 10)
     * @param state Issue状态过滤。可选值：&#x60;open&#x60;、&#x60;closed&#x60; (optional)
     * @param keyword Issue搜索关键词，支持在标题和内容中模糊搜索。 (optional)
     * @param priority Issue优先级过滤。示例：&#x60;-2P,-1P,P0,P1,P2,P3&#x60; (optional)
     * @param labels Issue标签过滤，多个标签用英文逗号分隔，-表示无标签；&#x60;contains_all&#x60;时-不可与其它标签同时使用。示例：&#x60;git,bug,feature&#x60;,&#x60;-&#x60; (optional)
     * @param labelsOperator 标签过滤操作符。可选值：&#x60;contains_any&#x60;,&#x60;contains_all&#x60; (optional, default to "contains_any")
     * @param authors Issue创建者过滤，多个作者用英文逗号分隔。示例：&#x60;张三,李四&#x60; (optional)
     * @param assignees Issue处理人过滤，多个处理人用英文逗号分隔，-表示未分配处理人。示例：&#x60;张三,李四&#x60;,&#x60;-&#x60; (optional)
     * @param closers Issue关单人过滤，多个关单人用英文逗号分隔，需配合&#x60;state&#x3D;closed&#x60;使用，均无法识别时返回空列表。示例：&#x60;张三,李四&#x60; (optional)
     * @param updatedTimeBegin Issue更新时间范围开始。示例：&#x60;2022-01-31&#x60; (optional)
     * @param updatedTimeEnd Issue更新时间范围结束。示例：&#x60;2022-02-16&#x60; (optional)
     * @param closeTimeBegin Issue关闭时间范围开始。示例：&#x60;2022-01-31&#x60; (optional)
     * @param closeTimeEnd Issue关闭时间范围结束。示例：&#x60;2022-02-16&#x60; (optional)
     * @param createdTimeBegin Issue创建时间范围开始。示例：&#x60;2022-01-31&#x60; (optional)
     * @param createdTimeEnd Issue创建时间范围结束。示例：&#x60;2022-02-16&#x60; (optional)
     * @param orderBy Issue排序字段，-前缀表示倒序。可选值：&#x60;created_at&#x60;,&#x60;-created_at&#x60;,&#x60;-updated_at&#x60;,&#x60;-last_acted_at&#x60; (optional)
     * @return [kotlin.collections.List<ApiIssue>]
     */
    @GET("{repo}/-/issues")
    suspend fun listIssues(@Path("repo", encoded = true) repo: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("state") state: kotlin.String? = null, @Query("keyword") keyword: kotlin.String? = null, @Query("priority") priority: kotlin.String? = null, @Query("labels") labels: kotlin.String? = null, @Query("labels_operator") labelsOperator: kotlin.String? = "contains_any", @Query("authors") authors: kotlin.String? = null, @Query("assignees") assignees: kotlin.String? = null, @Query("closers") closers: kotlin.String? = null, @Query("updated_time_begin") updatedTimeBegin: kotlin.String? = null, @Query("updated_time_end") updatedTimeEnd: kotlin.String? = null, @Query("close_time_begin") closeTimeBegin: kotlin.String? = null, @Query("close_time_end") closeTimeEnd: kotlin.String? = null, @Query("created_time_begin") createdTimeBegin: kotlin.String? = null, @Query("created_time_end") createdTimeEnd: kotlin.String? = null, @Query("order_by") orderBy: kotlin.String? = null): kotlin.collections.List<ApiIssue>

    /**
     * GET {repo}/-/property/invisible
     * 查询仓库隐藏自定义属性。Get hidden custom properties.
     * 分页查询该仓库中已设置为\&quot;隐藏\&quot;的自定义属性定义列表。隐藏属性不会在 Issue 列表和详情页中默认展示，但可通过管理接口查看和配置。支持通过关键字搜索属性名称，便于在大量属性中快速定位。 Paginate custom property definitions set to \&quot;hidden\&quot; in the repository. Hidden properties are not displayed by default in Issue list and detail pages, but can be viewed and configured via the management interface. Supports searching by keyword to quickly locate properties among a large set. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param page 页码，默认1。Page number, default 1. (optional)
     * @param pageSize 每页数量，默认10。Page size, default 10. (optional)
     * @param keyword 搜索关键字。Search keyword. (optional)
     * @return [kotlin.collections.List<ApiRepoProperty>]
     */
    @GET("{repo}/-/property/invisible")
    suspend fun listRepoInvisibleProperties(@Path("repo", encoded = true) repo: kotlin.String, @Query("page") page: kotlin.Int? = null, @Query("page_size") pageSize: kotlin.Int? = null, @Query("keyword") keyword: kotlin.String? = null): kotlin.collections.List<ApiRepoProperty>

    /**
     * GET {repo}/-/property
     * 查询仓库可见自定义属性。Get repository visible custom properties.
     * 查询该仓库中已设置为\&quot;可见\&quot;的自定义属性定义列表。返回每个属性的 key、显示名称、值类型等定义信息。可见属性会在 Issue 列表和详情页中展示给用户，便于快速了解 Issue 的扩展信息。 Get the list of custom property definitions set to \&quot;visible\&quot; in the repository. Returns the key, display name, value type, and other definition info for each property. Visible properties are shown in Issue list and detail pages, helping users understand extended Issue info. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @return [kotlin.collections.List<ApiRepoProperty>]
     */
    @GET("{repo}/-/property")
    suspend fun listRepoVisibleProperties(@Path("repo", encoded = true) repo: kotlin.String): kotlin.collections.List<ApiRepoProperty>

    /**
     * GET user/issues
     * 查询我的 Issue 列表。List my issues.
     * 跨仓库查询当前认证用户相关的 Issue 列表。通过 &#x60;filter&#x60; 参数筛选\&quot;我创建的\&quot;或\&quot;分配给我的\&quot; Issue。 Search across repositories for issues relevant to the authenticated user. Supports filtering by &#x60;filter&#x60; parameter to show \&quot;created\&quot; or \&quot;assigned\&quot; issues. 支持按状态、优先级、标签、时间范围等条件进一步过滤。 Supports further filtering by status, priority, label, time range, etc. 排序参数中 &#x60;-updated_at&#x60; 在内部会映射为 &#x60;-last_acted_at&#x60;（最后活跃时间）进行排序。 Note: The &#x60;-updated_at&#x60; sort parameter is internally mapped to &#x60;-last_acted_at&#x60; (last active time) for sorting. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:r
     * Responses:
     *  - 200: OK
     *  - 401: Unauthorized
     *  - 500: Internal Server Error
     *
     * @param page 分页页码，输入值小于1，则调整为1。Page number. Values less than 1 are adjusted to 1. (optional, default to 1)
     * @param pageSize 分页大小,&lt;0为10,&gt;100为100. Page size, clamped to 10 if &lt;0 or 100 if &gt;100. (optional, default to 10)
     * @param filter Issue筛选类型。可选值：&#x60;created&#x60;（我创建的）、&#x60;assigned&#x60;（分配给我的） (optional, default to "assigned")
     * @param state Issue状态过滤。可选值：&#x60;open&#x60;、&#x60;closed&#x60; (optional, default to "open")
     * @param priority Issue优先级过滤。示例：&#x60;-2P,-1P,P0,P1,P2,P3&#x60; (optional)
     * @param labels Issue标签过滤，多个标签用英文逗号分隔，-表示无标签；&#x60;contains_all&#x60;时-不可与其它标签同时使用。示例：&#x60;git,bug,feature&#x60;,&#x60;-&#x60; (optional)
     * @param labelsOperator 标签过滤操作符。可选值：&#x60;contains_any&#x60;,&#x60;contains_all&#x60; (optional, default to "contains_any")
     * @param updatedTimeBegin Issue更新时间范围开始。示例：&#x60;2022-01-31&#x60; (optional)
     * @param updatedTimeEnd Issue更新时间范围结束。示例：&#x60;2022-02-16&#x60; (optional)
     * @param closeTimeBegin Issue关闭时间范围开始。示例：&#x60;2022-01-31&#x60; (optional)
     * @param closeTimeEnd Issue关闭时间范围结束。示例：&#x60;2022-02-16&#x60; (optional)
     * @param createdTimeBegin Issue创建时间范围开始。示例：&#x60;2022-01-31&#x60; (optional)
     * @param createdTimeEnd Issue创建时间范围结束。示例：&#x60;2022-02-16&#x60; (optional)
     * @param orderBy Issue排序字段，-前缀表示倒序。可选值：&#x60;created_at&#x60;,&#x60;-created_at&#x60;,&#x60;-updated_at&#x60; (optional, default to "-created_at")
     * @return [kotlin.collections.List<ApiUserIssue>]
     */
    @GET("user/issues")
    suspend fun listUserIssues(@Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("filter") filter: kotlin.String? = "assigned", @Query("state") state: kotlin.String? = "open", @Query("priority") priority: kotlin.String? = null, @Query("labels") labels: kotlin.String? = null, @Query("labels_operator") labelsOperator: kotlin.String? = "contains_any", @Query("updated_time_begin") updatedTimeBegin: kotlin.String? = null, @Query("updated_time_end") updatedTimeEnd: kotlin.String? = null, @Query("close_time_begin") closeTimeBegin: kotlin.String? = null, @Query("close_time_end") closeTimeEnd: kotlin.String? = null, @Query("created_time_begin") createdTimeBegin: kotlin.String? = null, @Query("created_time_end") createdTimeEnd: kotlin.String? = null, @Query("order_by") orderBy: kotlin.String? = "-created_at"): kotlin.collections.List<ApiUserIssue>

    /**
     * PATCH {repo}/-/issues/{number}/assignees
     * 更新 Issue 处理人。Update issue assignees.
     * 替换指定 Issue 的处理人列表。与添加接口不同，此操作会使用传入的处理人列表完全覆盖原有列表。适合需要重新设置全部处理人的场景。调用者需具有仓库 Reporter 及以上角色（保密仓库需 Master 及以上角色）。 Replace the assignees of the specified issue. Unlike the add endpoint, this completely overwrites the existing assignee list. Ideal for scenarios where you need to reset all assignees. Requires Reporter role or higher (Master or higher for secret repositories). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param patchIssueAssigneesForm Patch Issue Assignees Form
     * @return [ApiIssueDetail]
     */
    @PATCH("{repo}/-/issues/{number}/assignees")
    suspend fun patchIssueAssignees(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body patchIssueAssigneesForm: ApiPatchIssueAssigneesForm): ApiIssueDetail

    /**
     * PATCH {repo}/-/issues/{number}/comments/{comment_id}
     * 更新 Issue 评论。Update issue comment.
     * 修改指定 Issue 下某条已有评论的内容。仅评论的创建者或具有仓库管理权限的用户可执行此操作。更新成功后返回修改后的评论详情。 Modify the content of an existing comment under the specified issue. Only the comment author or users with repository management permissions may perform this operation. Returns the updated comment details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param commentId Issue评论唯一标识编号。
     * @param patchIssueCommentForm Issue 评论更新表单。Patch Issue Comment Form.
     * @return [ApiIssueComment]
     */
    @PATCH("{repo}/-/issues/{number}/comments/{comment_id}")
    suspend fun patchIssueComment(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Path("comment_id") commentId: kotlin.Int, @Body patchIssueCommentForm: ApiPatchIssueCommentForm): ApiIssueComment

    /**
     * POST {repo}/-/issues/asset-groups
     * 创建 Issue 附件组。Create issue asset group.
     * 创建 Issue 附件组，统一管理 Issue 相关的图片和文件附件。 Create an asset group for managing Issue-related images and file assets. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param postIssueAssetGroupForm Post Issue Asset Group Form
     * @return [ApiAssetGroup]
     */
    @POST("{repo}/-/issues/asset-groups")
    suspend fun postAssetGroup(@Path("repo", encoded = true) repo: kotlin.String, @Body postIssueAssetGroupForm: ApiPostAssetGroupForm): ApiAssetGroup

    /**
     * POST {repo}/-/issues/{number}/assignees
     * 添加 Issue 处理人。Add issue assignees.
     * 为指定 Issue 添加一个或多个处理人。已存在于该 Issue 上的处理人不会被重复添加或替换。添加成功后返回更新后的 Issue 详情。传入的用户必须是仓库的协作者或组织成员。调用者需具有仓库 Reporter 及以上角色（保密仓库需 Master 及以上角色）。 Add one or more assignees to the specified issue. Assignees already present will not be duplicated or replaced. Returns the updated issue details on success. The specified users must be collaborators of the repository or organization members. Requires Reporter role or higher (Master or higher for secret repositories). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 201: Created
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param postIssueAssigneesForm 创建Issue经办人表单。Post Issue Assignees Form.
     * @return [ApiIssueDetail]
     */
    @POST("{repo}/-/issues/{number}/assignees")
    suspend fun postIssueAssignees(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body postIssueAssigneesForm: ApiPostIssueAssigneesForm): ApiIssueDetail

    /**
     * POST {repo}/-/issues/{number}/comments
     * 创建 Issue 评论。Create issue comment.
     * 在指定 Issue 下创建一条新评论。请求体中需包含评论的文本内容。创建成功后返回评论详情，包括自动生成的评论 ID 和创建时间。调用者需具有仓库的读取权限。 Create a new comment under the specified issue. The request body must include the comment text. Returns comment details including the auto-generated comment ID and creation time on success. The caller must have read access to the repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param postIssueCommentForm 创建Issue评论表单。Post Issue Comment Form.
     * @return [ApiIssueComment]
     */
    @POST("{repo}/-/issues/{number}/comments")
    suspend fun postIssueComment(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Body postIssueCommentForm: ApiPostIssueCommentForm): ApiIssueComment

    /**
     * POST {repo}/-/issues/{number}/comment-file-asset-upload-url
     * 创建 Issue 评论文件上传链接。Create issue comment file upload URL.
     * 为指定 Issue 的评论生成一个文件附件上传 URL。 Generate a file asset upload URL for a comment on the specified issue. 获取到 &#x60;upload_url&#x60; 后，请使用 HTTP PUT 方法以流式方式将文件内容上传至该地址。 After obtaining &#x60;upload_url&#x60;, use HTTP PUT to upload file content as a stream to that address. 上传完成后，将返回的 &#x60;asset_link&#x60; 插入到创建或编辑评论请求的 body 中，即可在评论中添加该文件附件。 After uploading, insert the returned &#x60;asset_link&#x60; into the body of the create or edit comment request to add the file attachment in the comment. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param postIssueUploadUrlForm 创建Issue评论上传URL表单。Post Issue Comment Upload URL Form.
     * @return [ApiIssueAssetUploadURL]
     */
    @POST("{repo}/-/issues/{number}/comment-file-asset-upload-url")
    suspend fun postIssueCommentFileAssetUploadURL(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Body postIssueUploadUrlForm: ApiPostIssueAssetUploadURLForm): ApiIssueAssetUploadURL

    /**
     * POST {repo}/-/issues/{number}/comment-image-asset-upload-url
     * Issue 评论图片上传链接。Create comment image upload URL.
     * 为指定 Issue 的评论生成一个图片附件上传 URL。 Generate an image asset upload URL for a comment on the specified issue. 获取到 &#x60;upload_url&#x60; 后，请使用 HTTP PUT 方法以流式方式将图片内容上传至该地址。 After obtaining &#x60;upload_url&#x60;, use HTTP PUT to upload image content as a stream to that address. 上传完成后，将返回的 &#x60;asset_link&#x60; 插入到创建或编辑评论请求的 body 中，即可在评论中展示该图片。 After uploading, insert the returned &#x60;asset_link&#x60; into the body of the create or edit comment request to display the image in the comment. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param postIssueUploadUrlForm 创建Issue评论上传URL表单。Post Issue Comment Upload URL Form.
     * @return [ApiIssueAssetUploadURL]
     */
    @POST("{repo}/-/issues/{number}/comment-image-asset-upload-url")
    suspend fun postIssueCommentImageAssetUploadURL(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Body postIssueUploadUrlForm: ApiPostIssueAssetUploadURLForm): ApiIssueAssetUploadURL

    /**
     * POST {repo}/-/issues/asset-groups/{asset_group_id}/file-asset-upload-url
     * 创建附件组文件上传链接。Create asset group file upload URL.
     * 为已有附件组生成一个新的文件附件上传 URL。&#x60;asset_group_id&#x60; 参数从创建附件组接口的返回值中获取。 Generate a new file asset upload URL for an existing asset group. Obtain &#x60;asset_group_id&#x60; from the create asset group endpoint response. 获取到 &#x60;upload_url&#x60; 后，请使用 HTTP PUT 方法以流式方式上传文件内容。 After obtaining &#x60;upload_url&#x60;, use HTTP PUT to upload file content as a stream. 上传完成后，将返回的 &#x60;asset_link&#x60; 引用到 Issue 内容中即可添加文件附件。 After uploading, reference the returned &#x60;asset_link&#x60; in Issue content to add the file attachment. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param assetGroupId 附件组 ID，从创建附件组接口返回值中获取。Asset group ID, obtained from the create asset group API response.
     * @param postIssueUploadUrlForm 创建Issue评论上传URL表单。Post Issue Comment Upload URL Form.
     * @return [ApiIssueAssetUploadURL]
     */
    @POST("{repo}/-/issues/asset-groups/{asset_group_id}/file-asset-upload-url")
    suspend fun postIssueFileAssetUploadURL(@Path("repo", encoded = true) repo: kotlin.String, @Path("asset_group_id") assetGroupId: kotlin.String, @Body postIssueUploadUrlForm: ApiPostIssueAssetUploadURLForm): ApiIssueAssetUploadURL

    /**
     * POST {repo}/-/issues/asset-groups/{asset_group_id}/image-asset-upload-url
     * 创建附件组图片上传链接。Create asset group image upload URL.
     * 为已有附件组生成一个新的图片附件上传 URL。&#x60;asset_group_id&#x60; 参数从创建附件组接口的返回值中获取。 Generate a new image asset upload URL for an existing asset group. Obtain &#x60;asset_group_id&#x60; from the create asset group endpoint response. 获取到 &#x60;upload_url&#x60; 后，请使用 HTTP PUT 方法以流式方式上传图片文件内容。 After obtaining &#x60;upload_url&#x60;, use HTTP PUT to upload image file content as a stream. 上传完成后，将返回的 &#x60;asset_link&#x60; 引用到 Issue 内容中即可展示图片。 After uploading, reference the returned &#x60;asset_link&#x60; in Issue content to display the image. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param assetGroupId 附件组 ID，从创建附件组接口返回值中获取。Asset group ID, obtained from the create asset group API response.
     * @param postIssueUploadUrlForm 创建Issue评论上传URL表单。Post Issue Comment Upload URL Form.
     * @return [ApiIssueAssetUploadURL]
     */
    @POST("{repo}/-/issues/asset-groups/{asset_group_id}/image-asset-upload-url")
    suspend fun postIssueImageAssetUploadURL(@Path("repo", encoded = true) repo: kotlin.String, @Path("asset_group_id") assetGroupId: kotlin.String, @Body postIssueUploadUrlForm: ApiPostIssueAssetUploadURLForm): ApiIssueAssetUploadURL

    /**
     * POST {repo}/-/issues/{number}/labels
     * 添加 Issue 标签。Add issue labels.
     * 为指定 Issue 添加一个或多个标签。已存在于该 Issue 上的标签不会重复添加。添加成功后返回该 Issue 当前的完整标签列表。标签必须是仓库中已定义的标签。调用者需具有仓库 Reporter 及以上角色（保密仓库需 Master 及以上角色）。 Add one or more labels to the specified issue. Labels already present will not be duplicated. Returns the full label list of the issue on success. Labels must already be defined in the repository. Requires Reporter role or higher (Master or higher for secret repositories). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param postIssueLabelsForm 创建Issue标签表单。Post Issue Labels Form.
     * @return [ApiLabel]
     */
    @POST("{repo}/-/issues/{number}/labels")
    suspend fun postIssueLabels(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Body postIssueLabelsForm: ApiPostIssueLabelsForm): ApiLabel

    /**
     * PUT {repo}/-/issues/{number}/labels
     * 设置 Issue 标签。Set issue labels.
     * 替换指定 Issue 上的所有标签为新的标签集合。此操作会先移除该 Issue 上已有的全部标签，再设置传入的新标签列表。如需在保留已有标签的基础上追加，请使用添加标签接口（POST）。调用者需具有仓库 Reporter 及以上角色（保密仓库需 Master 及以上角色）。 Replace all labels on the specified issue with a new set. This operation first removes all existing labels, then applies the new label list. To append labels while preserving existing ones, use the add labels endpoint (POST). Requires Reporter role or higher (Master or higher for secret repositories). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param putIssueLabelsForm 更新Issue标签表单。Put Issue Labels Form.
     * @return [ApiLabel]
     */
    @PUT("{repo}/-/issues/{number}/labels")
    suspend fun putIssueLabels(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Body putIssueLabelsForm: ApiPutIssueLabelsForm): ApiLabel

    /**
     * PATCH {repo}/-/issues/{number}
     * 更新 Issue。Update issue.
     * 更新指定仓库中已有 Issue 的信息，包括标题、描述、状态、优先级等字段。支持部分更新，仅传入需要修改的字段即可。 Update an existing issue in the specified repository, including title, description, state, priority, and other fields. Supports partial updates; only pass the fields that need to be changed. &#x60;state&#x60; 和 &#x60;state_reason&#x60; 必须同时提供或同时不提供，否则会返回参数错误。 Note: &#x60;state&#x60; and &#x60;state_reason&#x60; must be provided together or omitted together, otherwise a parameter error will be returned. 修改状态时需指定合理的状态原因（如\&quot;已完成\&quot;或\&quot;不计划修复\&quot;）。设置 priority 需要仓库 Reporter 及以上角色，保密仓库需要 Master 及以上角色。 When changing state, specify a valid state reason (e.g., \&quot;completed\&quot; or \&quot;not planned\&quot;). Setting priority requires the Reporter role or higher, or Master or higher for secret repositories. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param patchIssueForm 更新Issue表单。Patch Issue Form.
     * @return [ApiIssueDetail]
     */
    @PATCH("{repo}/-/issues/{number}")
    suspend fun updateIssue(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Body patchIssueForm: ApiPatchIssueForm): ApiIssueDetail

    /**
     * PATCH {repo}/-/issues/{number}/property
     * 更新 Issue 属性。Update issue properties.
     * 为指定 Issue 批量更新一个或多个自定义属性的值。要求属性 key 必须是仓库中已定义的自定义属性，value 长度不超过 50 个字符。 支持部分成功：如果某些属性更新失败（如 key 不存在），不影响其他属性的更新，最终返回每个属性的更新结果。 Supports partial success: if some property updates fail (e.g., key does not exist), other property updates are not affected. The update result for each property is returned. key 仅支持字母、数字和下划线，长度有上限限制。 Key only supports letters, numbers, and underscores. Length is limited. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-issue:rw
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Issue唯一标识编号。
     * @param issuePropertiesForm Issue Properties Form
     * @return [ApiIssuePropertyUpdateResult]
     */
    @PATCH("{repo}/-/issues/{number}/property")
    suspend fun updateIssueProperties(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Body issuePropertiesForm: OpenapiIssuePropertiesForm): ApiIssuePropertyUpdateResult

}
