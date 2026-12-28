package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiCommit
import dev.h1s97x.cnbpocket.api.generated.models.ApiCommitStatuses
import dev.h1s97x.cnbpocket.api.generated.models.ApiDeletePullAssigneesForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiDeletePullReviewersForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiLabel
import dev.h1s97x.cnbpocket.api.generated.models.ApiMergePullRequest
import dev.h1s97x.cnbpocket.api.generated.models.ApiMergePullResponse
import dev.h1s97x.cnbpocket.api.generated.models.ApiPatchPullCommentForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPatchPullRequest
import dev.h1s97x.cnbpocket.api.generated.models.ApiPatchPullReviewCommentForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPatchPullReviewForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostPullAssigneesForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostPullLabelsForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostPullRequestReviewReplyForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostPullReviewersForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPull
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullCommentCreationForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullCreationForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullFile
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullRequest
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullRequestComment
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullRequestInfo
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullReview
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullReviewComment
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullReviewCreationForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPutPullLabelsForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiUserInfo
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.DtoUploadAssetsResponse
import dev.h1s97x.cnbpocket.api.generated.models.DtoUploadRequestParams

interface PullsApi {
    /**
     * GET {repo}/-/pulls/{number}/assignees/{assignee}
     * 检查用户可分配性。Check user assignability.
     * 检查指定用户是否可被添加为合并请求的处理人。若用户具有被分配的资格，返回 204 状态码；否则返回 404 错误。可在添加处理人前进行前置校验。 Check whether the specified user can be added as an assignee to the merge request. Returns 204 if the user is eligible; otherwise returns 404. Can be used for pre-validation before adding assignees. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 204: No Content
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param assignee 待检查的处理人用户名。Username of the assignee to check.
     * @return [Unit]
     */
    @GET("{repo}/-/pulls/{number}/assignees/{assignee}")
    suspend fun canUserBeAssignedToPull(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Path("assignee") assignee: kotlin.String)

    /**
     * DELETE {repo}/-/pulls/{number}/assignees
     * 移除合并请求处理人。Remove pull request assignee.
     * 从指定合并请求中移除一个或多个处理人。移除成功后返回更新后的合并请求详情。 Remove one or more assignees from the specified merge request. Returns updated merge request details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param deletePullAssigneesForm 删除合并请求经办人表单。Delete Pull Assignees Form.
     * @return [ApiPull]
     */
    @HTTP(method = "DELETE", path = "{repo}/-/pulls/{number}/assignees", hasBody = true)
    suspend fun deletePullAssignees(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body deletePullAssigneesForm: ApiDeletePullAssigneesForm): ApiPull

    /**
     * DELETE {repo}/-/pulls/{number}/labels/{name}
     * 移除合并请求标签。Remove pull request label.
     * 从指定合并请求中移除一个指定名称的标签。移除成功后返回该合并请求上剩余的标签列表。如果指定的标签不存在于该合并请求上，将返回 404 错误。 Remove a label with the specified name from the merge request. Returns the remaining label list on success. Returns 404 if the specified label does not exist on the merge request. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param name 标签名称。Tag name.
     * @return [ApiLabel]
     */
    @DELETE("{repo}/-/pulls/{number}/labels/{name}")
    suspend fun deletePullLabel(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Path("name") name: kotlin.String): ApiLabel

    /**
     * DELETE {repo}/-/pulls/{number}/labels
     * 删除全部合并请求标签。Clear all pull request labels.
     * 移除指定合并请求上的所有标签。操作成功后返回 204 无内容响应。此操作不可逆，执行后该合并请求将不再关联任何标签。 Remove all labels from the specified merge request. Returns 204 No Content on success. This operation is irreversible; after execution, the merge request will no longer be associated with any labels. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 204: No Content
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @return [Unit]
     */
    @DELETE("{repo}/-/pulls/{number}/labels")
    suspend fun deletePullLabels(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String)

    /**
     * DELETE {repo}/-/pulls/{number}/reviewers
     * 移除合并请求评审人。Remove pull request reviewer.
     * 从指定合并请求中移除一个或多个评审人。移除成功后返回更新后的合并请求详情。 Remove one or more reviewers from the specified merge request. Returns updated merge request details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param deletePullReviewersForm Delete Pull Reviewers Form
     * @return [ApiPull]
     */
    @HTTP(method = "DELETE", path = "{repo}/-/pulls/{number}/reviewers", hasBody = true)
    suspend fun deletePullReviewers(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body deletePullReviewersForm: ApiDeletePullReviewersForm): ApiPull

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
     * GET {repo}/-/files/pulls/{file_path}
     * 获取合并请求文件。Get pull request files.
     * 获取与合并请求关联的文件二进制内容。 Returns the binary content of the file. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param filePath 文件路径，从完整 URL 中提取的路径部分。File path extracted from the full URL, e.g. path/to/file.txt.
     * @return [Unit]
     */
    @GET("{repo}/-/files/pulls/{file_path}")
    suspend fun getPrFiles(@Path("repo", encoded = true) repo: kotlin.String, @Path("file_path") filePath: kotlin.String)

    /**
     * GET {repo}/-/imgs/pulls/{img_path}
     * 获取合并请求图片。Get pull request images.
     * 获取与合并请求关联的图片二进制内容。 Returns the binary content of the image. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param imgPath 图片路径，从完整 URL 中提取的路径部分。Image path extracted from the full URL, e.g. path/to/image.png.
     * @return [Unit]
     */
    @GET("{repo}/-/imgs/pulls/{img_path}")
    suspend fun getPrImgs(@Path("repo", encoded = true) repo: kotlin.String, @Path("img_path") imgPath: kotlin.String)

    /**
     * GET {repo}/-/pulls/{number}
     * 获取合并请求。Get pull request.
     * 根据编号获取指定合并请求的详细信息，包括标题、描述、状态、源分支、目标分支、作者及相关元数据。 Get detailed information of the specified merge request by number, including title, description, status, source branch, target branch, author, and related metadata. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @return [ApiPull]
     */
    @GET("{repo}/-/pulls/{number}")
    suspend fun getPull(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String): ApiPull

    /**
     * GET {repo}/-/pulls/{number}/comments/{comment_id}
     * 获取合并请求评论。Get pull request comment.
     * 根据评论 ID 获取指定合并请求下的单条评论详情，包括评论内容、作者信息及创建/更新时间等。 Get details of a single comment in the specified merge request by comment ID, including comment content, author information, and creation/update time. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param commentId PullComment唯一标识编号。
     * @return [ApiPullRequestComment]
     */
    @GET("{repo}/-/pulls/{number}/comments/{comment_id}")
    suspend fun getPullComment(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Path("comment_id") commentId: kotlin.Int): ApiPullRequestComment

    /**
     * GET {repo}/-/pulls/{number}/assignees
     * 查询合并请求处理人。List pull request assignees.
     * 查询指定合并请求当前分配的所有处理人列表，返回每个处理人的用户基本信息。 List all assignees currently assigned to the specified merge request. Returns basic user information for each assignee. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @return [kotlin.collections.List<ApiUserInfo>]
     */
    @GET("{repo}/-/pulls/{number}/assignees")
    suspend fun listPullAssignees(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String): kotlin.collections.List<ApiUserInfo>

    /**
     * GET {repo}/-/pulls/{number}/comments
     * 查询合并请求评论列表。List pull request comments.
     * 分页查询指定合并请求下的所有评论，包括普通评论和代码行级评论。返回每条评论的内容、作者信息、创建时间等。 Paginate all comments under the specified merge request, including regular comments and inline code comments. Returns the content, author information, and creation time of each comment. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiPullRequestComment>]
     */
    @GET("{repo}/-/pulls/{number}/comments")
    suspend fun listPullComments(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiPullRequestComment>

    /**
     * GET {repo}/-/pulls/{number}/commit-statuses
     * 查询合并请求状态检查。Get pull request status checks.
     * 查询指定合并请求关联的 CI/CD 状态检查结果。返回该合并请求最新提交上所有状态检查的运行状态、上下文名称及详情链接等信息。 Get CI/CD status check results associated with the specified merge request. Returns the running status, context name, and details link of all status checks on the latest commit of the merge request. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @return [ApiCommitStatuses]
     */
    @GET("{repo}/-/pulls/{number}/commit-statuses")
    suspend fun listPullCommitStatuses(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int): ApiCommitStatuses

    /**
     * GET {repo}/-/pulls/{number}/commits
     * 查询合并请求提交列表。List pull request commits.
     * 分页查询指定合并请求中包含的所有提交记录。返回每条提交的 SHA、提交信息、作者及时间等信息，按提交时间排列。 Paginate all commits contained in the specified merge request. Returns the SHA, message, author, and time for each commit, ordered by commit time. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiCommit>]
     */
    @GET("{repo}/-/pulls/{number}/commits")
    suspend fun listPullCommits(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiCommit>

    /**
     * GET {repo}/-/pulls/{number}/files
     * 查询合并请求文件列表。List pull request files.
     * 查询指定合并请求中变更的文件列表。返回每个文件的路径、变更状态（新增、修改、删除、重命名）及变更统计信息。不分页，一次性返回所有变更文件。 List changed files in the specified merge request. Returns the path, change status (added, modified, deleted, renamed), and change statistics for each file. Not paginated; returns all changed files at once. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @return [kotlin.collections.List<ApiPullFile>]
     */
    @GET("{repo}/-/pulls/{number}/files")
    suspend fun listPullFiles(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String): kotlin.collections.List<ApiPullFile>

    /**
     * GET {repo}/-/pulls/{number}/labels
     * 查询合并请求标签。List pull request labels.
     * 分页查询指定合并请求上关联的所有标签列表。返回每个标签的名称、颜色、描述等信息。 Paginate all labels associated with the specified merge request. Returns the name, color, and description of each label. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiLabel>]
     */
    @GET("{repo}/-/pulls/{number}/labels")
    suspend fun listPullLabels(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiLabel>

    /**
     * GET {repo}/-/pulls/{number}/reviews/{review_id}/comments
     * 查询评审评论列表。List review comments.
     * 分页查询指定合并请求中某次评审下的所有代码行级评论。返回每条评论的文件路径、行号、内容及作者等信息。 Paginate all inline code comments under a specific review of the specified merge request. Returns the file path, line number, content, and author of each comment. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param reviewId PullReview唯一标识编号。
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiPullReviewComment>]
     */
    @GET("{repo}/-/pulls/{number}/reviews/{review_id}/comments")
    suspend fun listPullReviewComments(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Path("review_id") reviewId: kotlin.Int, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiPullReviewComment>

    /**
     * GET {repo}/-/pulls/{number}/reviews
     * 查询合并请求评审列表。List pull request reviews.
     * 分页查询指定合并请求的所有评审记录。每条评审包含评审者信息、评审状态（如已批准、请求更改、已评论）以及提交时间等。 Paginate all review records of the specified merge request. Each review includes reviewer information, review state (approved, changes requested, commented), and submission time. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:r
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiPullReview>]
     */
    @GET("{repo}/-/pulls/{number}/reviews")
    suspend fun listPullReviews(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiPullReview>

    /**
     * GET {repo}/-/pulls
     * 查询合并请求列表。List pull requests.
     * 分页查询指定仓库中的合并请求列表。支持按状态、作者、评审人、处理人、标签、目标分支等条件筛选，并可指定排序方式。 Paginate merge requests of the specified repository. Supports filtering by status, author, reviewer, assignee, label, target branch, etc., and allows specifying sort order. 多值过滤参数（评审人、处理人、标签）支持\&quot;包含任一\&quot;和\&quot;包含全部\&quot;两种操作模式。 Multi-value filter parameters (reviewer, assignee, label) support two operation modes: \&quot;contains any\&quot; and \&quot;contains all\&quot;. 排序参数 &#x60;-updated_at&#x60; 在内部会映射为 &#x60;-last_acted_at&#x60;（最后活跃时间）进行排序。 Note: The sort parameter &#x60;-updated_at&#x60; is internally mapped to &#x60;-last_acted_at&#x60; (last active time) for sorting. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @param state 合并请求状态过滤。可选值：&#x60;open&#x60;,&#x60;closed&#x60;,&#x60;all&#x60; (optional, default to "open")
     * @param authors 作者名称过滤。示例值：&#x60;张三,李四&#x60;. Author name filter. Example: &#x60;Zhang San,Li Si&#x60; (optional)
     * @param reviewers 评审人名称过滤，-表示无评审人。示例值：&#x60;张三,李四&#x60;,&#x60;-&#x60;. Reviewer name filter, - means no reviewer. Example: &#x60;Zhang San,Li Si&#x60;,&#x60;-&#x60; (optional)
     * @param reviewersOperator 评审者操作符。示例值：&#x60;contains_any&#x60;,&#x60;contains_all&#x60; (optional, default to "contains_any")
     * @param assignees 处理人名称过滤，-表示无处理人。示例值：&#x60;张三,李四&#x60;,&#x60;-&#x60;. Assignee name filter, - means no assignee. Example: &#x60;Zhang San,Li Si&#x60;,&#x60;-&#x60; (optional)
     * @param assigneesOperator 处理人操作符。示例值：&#x60;contains_any&#x60;,&#x60;contains_all&#x60; (optional, default to "contains_any")
     * @param labels 标签过滤，多个标签用英文逗号分隔，-表示无标签；&#x60;contains_all&#x60;时-不可与其它标签同时使用。示例值：&#x60;git,bug,feature&#x60;,&#x60;-&#x60; (optional)
     * @param labelsOperator 标签操作符。示例值：&#x60;contains_any&#x60;,&#x60;contains_all&#x60; (optional, default to "contains_any")
     * @param baseRef 目标分支引用。示例值：&#x60;master&#x60; (optional)
     * @param updatedTimeBegin 合并请求更新时间范围开始。示例：&#x60;2022-01-31&#x60;. PR update time range start. Example: &#x60;2022-01-31&#x60; (optional)
     * @param updatedTimeEnd 合并请求更新时间范围结束。示例：&#x60;2022-02-16&#x60;. PR update time range end. Example: &#x60;2022-02-16&#x60; (optional)
     * @param createdTimeBegin 合并请求创建时间范围开始。示例：&#x60;2022-01-31&#x60;. PR create time range start. Example: &#x60;2022-01-31&#x60; (optional)
     * @param createdTimeEnd 合并请求创建时间范围结束。示例：&#x60;2022-02-16&#x60;. PR create time range end. Example: &#x60;2022-02-16&#x60; (optional)
     * @param orderBy 合并请求排序字段，-前缀表示倒序。可选值：&#x60;created_at&#x60;,&#x60;-created_at&#x60;,&#x60;-updated_at&#x60; (optional, default to "-created_at")
     * @return [kotlin.collections.List<ApiPullRequest>]
     */
    @GET("{repo}/-/pulls")
    suspend fun listPulls(@Path("repo", encoded = true) repo: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("state") state: kotlin.String? = "open", @Query("authors") authors: kotlin.String? = null, @Query("reviewers") reviewers: kotlin.String? = null, @Query("reviewers_operator") reviewersOperator: kotlin.String? = "contains_any", @Query("assignees") assignees: kotlin.String? = null, @Query("assignees_operator") assigneesOperator: kotlin.String? = "contains_any", @Query("labels") labels: kotlin.String? = null, @Query("labels_operator") labelsOperator: kotlin.String? = "contains_any", @Query("base_ref") baseRef: kotlin.String? = null, @Query("updated_time_begin") updatedTimeBegin: kotlin.String? = null, @Query("updated_time_end") updatedTimeEnd: kotlin.String? = null, @Query("created_time_begin") createdTimeBegin: kotlin.String? = null, @Query("created_time_end") createdTimeEnd: kotlin.String? = null, @Query("order_by") orderBy: kotlin.String? = "-created_at"): kotlin.collections.List<ApiPullRequest>

    /**
     * GET {repo}/-/pull-in-batch
     * 批量查询合并请求。Batch get pull requests.
     * 根据多个编号批量查询指定仓库中的合并请求信息。通过 &#x60;n&#x60; 参数传入一个或多个合并请求编号（最多 50 个），一次性返回所有匹配的合并请求摘要信息。适合需要同时获取多个合并请求状态的场景。 Batch query merge request information in the specified repository by multiple numbers. Pass one or more merge request numbers (up to 50) via the &#x60;n&#x60; parameter. Returns summary information for all matching merge requests at once. Ideal for scenarios where you need to get the status of multiple merge requests simultaneously. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param n Pull唯一标识编号
     * @return [kotlin.collections.List<ApiPullRequestInfo>]
     */
    @GET("{repo}/-/pull-in-batch")
    suspend fun listPullsByNumbers(@Path("repo", encoded = true) repo: kotlin.String, @Query("n") n: CSVParams): kotlin.collections.List<ApiPullRequestInfo>

    /**
     * PUT {repo}/-/pulls/{number}/merge
     * 合并拉取请求。Merge pull request.
     * 将指定的合并请求合并到目标分支。通过请求体指定合并方式（如合并提交、压缩合并、变基合并）、合并提交信息以及是否强制合并。合并前会检查是否满足合并条件（如无冲突、评审通过等）。强制合并仅允许仓库负责人或管理员操作。合并成功后返回合并结果信息。 Merge the specified merge request into the target branch. The request body can specify the merge method (merge commit, squash, rebase), merge commit message, and whether to force merge. Pre-merge checks are performed (e.g., no conflicts, reviews passed). Force merge is only allowed for repository owners or admins. Returns merge result information on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param mergePullRequestForm 合并拉取请求表单。Merge Pull Request Form.
     * @return [ApiMergePullResponse]
     */
    @PUT("{repo}/-/pulls/{number}/merge")
    suspend fun mergePull(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body mergePullRequestForm: ApiMergePullRequest): ApiMergePullResponse

    /**
     * PATCH {repo}/-/pulls/{number}
     * 更新合并请求。Update pull request.
     * 更新指定合并请求的基本信息，包括标题、描述、状态等字段。支持部分更新，仅传入需要修改的字段即可。通过修改 &#x60;state&#x60; 字段来打开或关闭合并请求。 Update basic information of the specified pull request, including title, description, state, and other fields. Supports partial updates; only pass the fields that need to be changed. You can open or close the pull request by modifying the &#x60;state&#x60; field. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param updatePullRequestForm 更新合并请求表单。Update Pull Request Form.
     * @return [ApiPull]
     */
    @PATCH("{repo}/-/pulls/{number}")
    suspend fun patchPull(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body updatePullRequestForm: ApiPatchPullRequest): ApiPull

    /**
     * PATCH {repo}/-/pulls/{number}/comments/{comment_id}
     * 更新合并请求评论。Update pull request comment.
     * 修改指定合并请求下某条已有评论的内容。仅评论创建者或具有仓库管理权限的用户可执行此操作。更新成功后返回修改后的评论详情。 Update the content of an existing comment in the specified merge request. Only the comment author or users with repository management permissions may perform this operation. Returns the updated comment details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param commentId PullComment唯一标识编号。
     * @param patchPullCommentForm 更新合并请求评论表单。Patch Pull Comment Form.
     * @return [ApiPullRequestComment]
     */
    @PATCH("{repo}/-/pulls/{number}/comments/{comment_id}")
    suspend fun patchPullComment(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Path("comment_id") commentId: kotlin.Int, @Body patchPullCommentForm: ApiPatchPullCommentForm): ApiPullRequestComment

    /**
     * PATCH {repo}/-/pulls/{number}/reviews/{review_id}
     * 更新合并请求评论。Update pull request review.
     * 修改指定合并请求下某条已有评审的内容。仅评论创建者或具有仓库管理权限的用户可执行此操作。更新成功后返回修改后的评论详情。 Update the content of an existing review in the specified merge request. Only the comment author or users with repository management permissions may perform this operation. Returns the updated comment details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull 唯一标识编号。
     * @param reviewId Pull Review 唯一标识编号。
     * @param patchPullCommentForm 更新合并请求评审表单。Patch Pull Review Form.
     * @return [ApiPullReview]
     */
    @PATCH("{repo}/-/pulls/{number}/reviews/{review_id}")
    suspend fun patchPullReview(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Path("review_id") reviewId: kotlin.Int, @Body patchPullCommentForm: ApiPatchPullReviewForm): ApiPullReview

    /**
     * PATCH {repo}/-/pulls/{number}/reviews/{review_id}/comments/{review_comment_id}
     * 更新合并请求评审评论。Update pull request review comment.
     * 修改指定合并请求下某条已有评审评论的内容。仅评论创建者或具有仓库管理权限的用户可执行此操作。更新成功后返回修改后的评论详情。 Update the content of an existing review comment in the specified merge request. Only the comment author or users with repository management permissions may perform this operation. Returns the updated comment details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull 唯一标识编号。
     * @param reviewId Pull Review 唯一标识编号。
     * @param patchPullReviewCommentForm 更新合并请求评审评论表单。Patch Pull Review Comment Form.
     * @return [ApiPullReviewComment]
     */
    @PATCH("{repo}/-/pulls/{number}/reviews/{review_id}/comments/{review_comment_id}")
    suspend fun patchPullReviewComment(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Path("review_id") reviewId: kotlin.Int, @Body patchPullReviewCommentForm: ApiPatchPullReviewCommentForm): ApiPullReviewComment

    /**
     * POST {repo}/-/pulls
     * 创建合并请求。Create pull request.
     * 在指定仓库中创建合并请求。需要在请求体中指定源分支、目标分支、标题等必填信息，可选设置描述、标签、处理人等字段。创建成功后返回完整的合并请求详情。调用者需具有仓库的写入权限。 Create a merge request in the specified repository. The request body must specify source branch, target branch, title, and other required fields. Description, labels, assignees, etc. are optional. Returns full merge request details on success. The caller must have write access to the repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param postPullForm 创建合并请求表单。Post Pull Request Form.
     * @return [ApiPull]
     */
    @POST("{repo}/-/pulls")
    suspend fun postPull(@Path("repo", encoded = true) repo: kotlin.String, @Body postPullForm: ApiPullCreationForm): ApiPull

    /**
     * POST {repo}/-/pulls/{number}/assignees
     * 添加合并请求处理人。Add pull request assignees.
     * 为指定合并请求添加一个或多个处理人。已分配的处理人不会被替换或重复添加。添加成功后返回合并请求详情。 Add one or more assignees to the specified merge request. Existing assignees will not be replaced or duplicated. Returns merge request details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param postPullAssigneesForm 创建合并请求经办人表单。Post Pull Assignees Form.
     * @return [ApiPull]
     */
    @POST("{repo}/-/pulls/{number}/assignees")
    suspend fun postPullAssignees(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body postPullAssigneesForm: ApiPostPullAssigneesForm): ApiPull

    /**
     * POST {repo}/-/pulls/{number}/comments
     * 创建合并请求评论。Create pull request comment.
     * 在指定合并请求下创建一条新评论。支持创建普通评论和代码行级评论（Review Comment），创建代码行级评论时需指定文件路径和行号等定位信息。创建成功后返回评论详情。 Create a new comment under the specified pull request. Supports regular comments and inline code review comments. When creating a review comment, specify the file path, line number, and other position information. Returns comment details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param postPullCommentForm 创建合并请求评论表单。Post Pull Request Comment Form.
     * @return [ApiPullRequestComment]
     */
    @POST("{repo}/-/pulls/{number}/comments")
    suspend fun postPullComment(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body postPullCommentForm: ApiPullCommentCreationForm): ApiPullRequestComment

    /**
     * POST {repo}/-/pulls/{number}/labels
     * 添加合并请求标签。Add pull request labels.
     * 为指定合并请求添加一个或多个标签。已存在于该合并请求上的标签不会重复添加。标签必须是仓库中已定义的标签。添加成功后返回该合并请求当前的完整标签列表。 Add one or more labels to the specified merge request. Labels that already exist on the merge request will not be duplicated. Labels must be predefined in the repository. Returns the current full label list of the merge request on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param postPullLabelsForm 创建合并请求标签表单。Post Pull Labels Form.
     * @return [ApiLabel]
     */
    @POST("{repo}/-/pulls/{number}/labels")
    suspend fun postPullLabels(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body postPullLabelsForm: ApiPostPullLabelsForm): ApiLabel

    /**
     * POST {repo}/-/pulls/{number}/reviews/{review_id}/replies
     * 回复评审评论。Reply to review comment.
     * 对指定合并请求中某次评审的代码行级评论创建回复。回复会出现在该评审评论的对话线程中。创建成功后返回回复评论的详情。 Create a reply to an inline code comment under a review of the specified merge request. The reply will appear in the conversation thread of the review comment. Returns the reply comment details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param reviewId PullReview唯一标识编号。
     * @param postPullRequestReviewReplyForm 合并请求评审回复创建表单。Post pull request review reply form.
     * @return [ApiPullReviewComment]
     */
    @POST("{repo}/-/pulls/{number}/reviews/{review_id}/replies")
    suspend fun postPullRequestReviewReply(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.Int, @Path("review_id") reviewId: kotlin.Int, @Body postPullRequestReviewReplyForm: ApiPostPullRequestReviewReplyForm): ApiPullReviewComment

    /**
     * POST {repo}/-/pulls/{number}/reviews
     * 创建合并请求评审。Create pull request review.
     * 为指定合并请求提交一次评审。评审可包含整体评审意见和多条代码行级评论。评审提交后，评审状态（批准、请求更改或仅评论）将反映在合并请求的评审记录中。 Submit a review for the specified merge request. The review can include an overall review comment and multiple inline code comments. After submission, the review state (approved, changes requested, or commented) will be reflected in the merge request&#39;s review records. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 201: Created
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param postPullReviewForm 创建合并请求评审表单。Post Pull Review Form.
     * @return [Unit]
     */
    @POST("{repo}/-/pulls/{number}/reviews")
    suspend fun postPullReview(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body postPullReviewForm: ApiPullReviewCreationForm)

    /**
     * POST {repo}/-/pulls/{number}/reviewers
     * 添加合并请求评审人。Add pull request reviewers.
     * 为指定合并请求添加一个或多个评审人。已添加的评审人不会被替换或重复添加。添加成功后返回合并请求详情。 Add one or more reviewers to the specified merge request. Existing reviewers will not be replaced or duplicated. Returns merge request details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param postPullReviewersForm Post Pull Reviewers Form
     * @return [ApiPull]
     */
    @POST("{repo}/-/pulls/{number}/reviewers")
    suspend fun postPullReviewers(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body postPullReviewersForm: ApiPostPullReviewersForm): ApiPull

    /**
     * PUT {repo}/-/pulls/{number}/labels
     * 设置合并请求标签。Set pull request labels.
     * 替换指定合并请求上的所有标签为新的标签集合。此操作会先移除已有的全部标签，再设置传入的新标签列表。如需在保留已有标签的基础上追加，请使用添加标签接口（POST）。 Replace all labels on the specified pull request with a new set. This operation first removes all existing labels, then applies the new label list. To append labels while preserving existing ones, use the add labels endpoint (POST). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-pr:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param number Pull唯一标识编号。
     * @param putPullLabelsForm 更新合并请求标签表单。Put Pull Labels Form.
     * @return [ApiLabel]
     */
    @PUT("{repo}/-/pulls/{number}/labels")
    suspend fun putPullLabels(@Path("repo", encoded = true) repo: kotlin.String, @Path("number") number: kotlin.String, @Body putPullLabelsForm: ApiPutPullLabelsForm): ApiLabel

    /**
     * POST {repo}/-/upload/files
     * 上传文件。Upload files.
     * 获取上传文件的 URL，使用 PUT 流式上传。 Get the upload URL for the file. Use PUT to initiate a streaming upload. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-notes:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param request 上传请求参数。Upload request params.
     * @return [DtoUploadAssetsResponse]
     */
    @POST("{repo}/-/upload/files")
    suspend fun uploadFiles(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoUploadRequestParams): DtoUploadAssetsResponse

    /**
     * POST {repo}/-/upload/imgs
     * 上传图片。Upload images.
     * 获取上传文件的 URL，使用 PUT 流式上传。 Get the upload URL for the file. Use PUT to initiate a streaming upload. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param request 上传请求参数。Upload request params.
     * @return [DtoUploadAssetsResponse]
     */
    @POST("{repo}/-/upload/imgs")
    suspend fun uploadImgs(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoUploadRequestParams): DtoUploadAssetsResponse

}
