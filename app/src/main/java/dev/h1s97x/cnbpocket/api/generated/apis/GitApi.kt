package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiBlob
import dev.h1s97x.cnbpocket.api.generated.models.ApiBranch
import dev.h1s97x.cnbpocket.api.generated.models.ApiBranchDetail
import dev.h1s97x.cnbpocket.api.generated.models.ApiCommit
import dev.h1s97x.cnbpocket.api.generated.models.ApiCommitAsset
import dev.h1s97x.cnbpocket.api.generated.models.ApiCompareResponse
import dev.h1s97x.cnbpocket.api.generated.models.ApiContent
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostBlobForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostTagFrom
import dev.h1s97x.cnbpocket.api.generated.models.ApiTag
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.GitInternalDtoApiCommitStatus
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiCommitAssetUploadURL
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiCreateBranchForm
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiHeadRef
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiPatchCommitAssetForm
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiPostCommitAssetUploadURLForm
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiPutCommitAnnotationsForm
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiPutTagAnnotationsForm
import dev.h1s97x.cnbpocket.api.generated.models.WebCommitAnnotation
import dev.h1s97x.cnbpocket.api.generated.models.WebCommitAnnotationInBatch
import dev.h1s97x.cnbpocket.api.generated.models.WebGetCommitAnnotationsInBatchForm
import dev.h1s97x.cnbpocket.api.generated.models.WebTagAnnotation

interface GitApi {
    /**
     * POST {repo}/-/git/blobs
     * 创建 Blob 对象。Create blob object.
     * 在指定仓库中创建一个新的 Git Blob 对象。通过请求体传入文件内容（Base64 编码），返回创建后的 Blob SHA 值。通常与创建 Tree 和 Commit 接口配合使用，实现通过 API 提交文件。 Create a new Git Blob object in the specified repository. Pass file content (Base64 encoded) in the request body, returns the created Blob SHA. Typically used together with Create Tree and Create Commit endpoints to submit files via the API. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param postBlobForm Blob上传表单。Post blob form.
     * @return [ApiBlob]
     */
    @POST("{repo}/-/git/blobs")
    suspend fun createBlob(@Path("repo", encoded = true) repo: kotlin.String, @Body postBlobForm: ApiPostBlobForm): ApiBlob

    /**
     * POST {repo}/-/git/branches
     * 创建分支。Create branch.
     * 基于指定起始点创建一个新分支。起始点可为分支名称、提交哈希或标签名称。创建成功后返回 201 状态码。 Create a new branch based on the specified starting point. The starting point can be a branch name, commit hash, or tag name. Returns 201 on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param createBranchForm 创建分支表单。Create Branch Form.
     * @return [Unit]
     */
    @POST("{repo}/-/git/branches")
    suspend fun createBranch(@Path("repo", encoded = true) repo: kotlin.String, @Body createBranchForm: OpenapiCreateBranchForm)

    /**
     * POST {repo}/-/git/branch-locks/{branch}
     * 锁定分支。Lock branch.
     * 锁定指定分支，锁定后禁止推送。适用于版本发布前需临时冻结分支的场景。 Lock the specified branch. Push operations will be blocked after locking. Suitable for scenarios requiring temporary branch freeze, such as pre-release code freeze. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param branch 分支名称. Branch name.
     * @return [Unit]
     */
    @POST("{repo}/-/git/branch-locks/{branch}")
    suspend fun createBranchLock(@Path("repo", encoded = true) repo: kotlin.String, @Path("branch") branch: kotlin.String)

    /**
     * POST {repo}/-/git/tags
     * 创建标签。Create tag.
     * 在指定仓库中创建 Git 标签。支持创建轻量标签和附注标签，需要通过请求体指定标签名称和目标对象。创建成功后返回标签详情。 Create a Git tag in the specified repository. Supports lightweight and annotated tags. Specify the tag name and target object in the request body. Returns tag details on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param postTagForm 创建标签表单。PostTagForm.
     * @return [ApiTag]
     */
    @POST("{repo}/-/git/tags")
    suspend fun createTag(@Path("repo", encoded = true) repo: kotlin.String, @Body postTagForm: ApiPostTagFrom): ApiTag

    /**
     * DELETE {repo}/-/git/branches/{branch}
     * 删除分支。Delete branch.
     * 删除指定名称的分支。受保护分支禁止删除。删除后该分支上未合并的提交可能无法通过分支名称访问。 Delete the branch with the specified name. Protected branches cannot be deleted. Unmerged commits on the branch may become inaccessible after deletion. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param branch 分支名称。Branch name.
     * @return [Unit]
     */
    @DELETE("{repo}/-/git/branches/{branch}")
    suspend fun deleteBranch(@Path("repo", encoded = true) repo: kotlin.String, @Path("branch") branch: kotlin.String)

    /**
     * DELETE {repo}/-/git/branch-locks/{branch}
     * 解锁分支。Unlock branch.
     * 解除指定分支的锁定状态，恢复正常的推送操作。操作成功后返回 204 无内容响应。 Unlock the specified branch and restore normal push operations. Returns 204 No Content on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 204: No Content
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param branch 分支名称. Branch name.
     * @return [Unit]
     */
    @DELETE("{repo}/-/git/branch-locks/{branch}")
    suspend fun deleteBranchLock(@Path("repo", encoded = true) repo: kotlin.String, @Path("branch") branch: kotlin.String)

    /**
     * DELETE {repo}/-/git/commit-annotations/{sha}/{key}
     * 删除提交元数据。Delete commit annotations.
     * 删除指定提交上的单个元数据条目。需要同时指定提交哈希和元数据键名。 Delete a single metadata entry from the specified commit. Both the commit hash and metadata key name are required. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha 提交的哈希值。Commit hash.
     * @param key 提交的元数据键名。Commit metadata key.
     * @return [Unit]
     */
    @DELETE("{repo}/-/git/commit-annotations/{sha}/{key}")
    suspend fun deleteCommitAnnotation(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha") sha: kotlin.String, @Path("key") key: kotlin.String)

    /**
     * DELETE {repo}/-/git/commit-assets/{sha1}/{asset_id}
     * 删除提交附件。Delete commit asset.
     * 删除指定提交下的单个附件。操作成功后返回 204 无内容响应。 Delete a single asset from the specified commit. Returns 204 No Content on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 204: No Content
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha1 提交的哈希值。Commit hash.
     * @param assetId 附件唯一标识符。Attachment unique identifier.
     * @return [Unit]
     */
    @DELETE("{repo}/-/git/commit-assets/{sha1}/{asset_id}")
    suspend fun deleteCommitAsset(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha1") sha1: kotlin.String, @Path("asset_id") assetId: kotlin.String)

    /**
     * DELETE {repo}/-/git/tags/{tag}
     * 删除标签。Delete tag.
     * 删除指定名称的 Git 标签。若该标签关联了版本发布（Release），删除标签不会自动删除对应的版本发布记录。操作成功后返回 204 无内容响应。 Delete the Git tag with the specified name. Note: If the tag is associated with a release, 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 204: No Content
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param tag 标签名称。示例：&#x60;v1.0.0&#x60;. Tag name. Example: &#x60;v1.0.0&#x60;
     * @return [Unit]
     */
    @DELETE("{repo}/-/git/tags/{tag}")
    suspend fun deleteTag(@Path("repo", encoded = true) repo: kotlin.String, @Path("tag") tag: kotlin.String)

    /**
     * DELETE {repo}/-/git/tag-annotations/{tag_with_key}
     * 删除标签元数据。Delete tag annotations.
     * 删除指定标签上的单个元数据条目。&#x60;tag_with_key&#x60; 参数格式为 &#x60;标签名称/元数据key&#x60;，例如 &#x60;v1.0.0/build-number&#x60;。 Delete a single metadata entry from the specified tag. The &#x60;tag_with_key&#x60; parameter 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param tagWithKey tag元数据名称。格式：&#x60;标签名称/元数据key&#x60;
     * @return [Unit]
     */
    @DELETE("{repo}/-/git/tag-annotations/{tag_with_key}")
    suspend fun deleteTagAnnotation(@Path("repo", encoded = true) repo: kotlin.String, @Path("tag_with_key") tagWithKey: kotlin.String)

    /**
     * GET {repo}/-/git/archive/{ref_with_path}
     * 下载仓库归档。Download repository archive.
     * 打包下载仓库指定引用（分支、标签或提交）下的文件内容。支持指定子路径仅下载部分目录。 Download repository files as an archive for the specified reference (branch, tag, or commit). Supports specifying a sub-path to download only part of the directory. 秘密仓库禁止使用此接口。 Secret repositories are forbidden from using this endpoint. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param refWithPath 包含路径的Git引用。格式：&#x60;分支名&#x60;,&#x60;标签名&#x60;,&#x60;提交哈希&#x60;,&#x60;分支名/文件路径&#x60;,&#x60;标签名/文件路径&#x60;,&#x60;提交哈希/文件路径&#x60;
     * @return [Unit]
     */
    @GET("{repo}/-/git/archive/{ref_with_path}")
    suspend fun getArchive(@Path("repo", encoded = true) repo: kotlin.String, @Path("ref_with_path") refWithPath: kotlin.String)

    /**
     * GET {repo}/-/git/archive-commit-changed-files/{sha1}
     * 下载提交变更文件。Download changed files.
     * 打包下载指定提交中变更的文件，仅包含该提交相对于父提交新增或修改的文件内容，适合获取单次提交变更内容的场景。 Download changed files in the specified commit as an archive, only including files added or modified in this commit relative to its parent. Ideal for obtaining changed files from a single commit. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha1 提交的哈希值。Commit hash.
     * @return [Unit]
     */
    @GET("{repo}/-/git/archive-commit-changed-files/{sha1}")
    suspend fun getArchiveCommitChangedFiles(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha1") sha1: kotlin.String)

    /**
     * GET {repo}/-/git/archive-compare-changed-files/{base_head}
     * 下载比较变更文件。Download compared changed files.
     * 打包下载两个引用之间变更的文件内容。&#x60;base_head&#x60; 参数格式为 &#x60;base...head&#x60;，下载包中包含 head 相对于 base 新增或修改的所有文件。 Download files changed between two references as an archive. The &#x60;base_head&#x60; parameter format is &#x60;base...head&#x60;. The archive contains all files added or modified in head relative to base. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param baseHead 用于Git比较操作的基准和头部分支或提交的SHA值。格式：&#x60;base...head&#x60;
     * @return [Unit]
     */
    @GET("{repo}/-/git/archive-compare-changed-files/{base_head}")
    suspend fun getArchiveCompareChangedFiles(@Path("repo", encoded = true) repo: kotlin.String, @Path("base_head") baseHead: kotlin.String)

    /**
     * GET {repo}/-/git/branches/{branch}
     * 获取分支。Get branch.
     * 根据分支名称获取指定分支的详细信息，包括分支名称、最近提交、保护状态等。 Get detailed information of the specified branch by name, including branch name, latest commit, and protection status. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param branch 分支名称。Branch name.
     * @return [ApiBranchDetail]
     */
    @GET("{repo}/-/git/branches/{branch}")
    suspend fun getBranch(@Path("repo", encoded = true) repo: kotlin.String, @Path("branch") branch: kotlin.String): ApiBranchDetail

    /**
     * GET {repo}/-/git/commits/{ref}
     * 获取提交。Get commit.
     * 根据提交哈希或分支名称获取单次提交的详细信息，包括提交消息、作者、提交者、父提交及变更文件统计等。 Get detailed information of a single commit by commit hash or branch name, including commit message, author, committer, parent commits, and changed file statistics. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param ref 提交的哈希值或分支名称。Commit hash or branch name.
     * @return [ApiCommit]
     */
    @GET("{repo}/-/git/commits/{ref}")
    suspend fun getCommit(@Path("repo", encoded = true) repo: kotlin.String, @Path("ref") ref: kotlin.String): ApiCommit

    /**
     * GET {repo}/-/git/commit-annotations/{sha}
     * 查询提交元数据。Get commit annotations.
     * 查询指定提交上附加的所有自定义元数据（Annotations）列表。元数据以键值对形式存储，可记录构建信息、CI 状态等额外数据。 List all custom metadata (Annotations) attached to the specified commit. Metadata is stored as key-value pairs for recording build information, CI status, and other additional data. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha 提交的哈希值。Commit hash.
     * @return [kotlin.collections.List<WebCommitAnnotation>]
     */
    @GET("{repo}/-/git/commit-annotations/{sha}")
    suspend fun getCommitAnnotations(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha") sha: kotlin.String): kotlin.collections.List<WebCommitAnnotation>

    /**
     * POST {repo}/-/git/commit-annotations-in-batch
     * 批量查询提交元数据。Batch get commit annotations.
     * 批量查询多个提交的元数据信息。通过请求体传入提交哈希列表（最多 20 个）和可选的键名过滤（最多 5 个），一次性返回所有匹配的元数据。适合列表页需要同时展示多个提交附加信息的场景。 Batch query metadata for multiple commits. Pass a list of commit hashes (up to 20) and optional key name filters (up to 5) in the request body. Returns all matching metadata at once. Ideal for list pages that need to display additional information for multiple commits simultaneously. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param getCommitAnnotationsForm 批量获取提交注解表单。Get Commit Annotations In Batch Form.
     * @return [kotlin.collections.List<WebCommitAnnotationInBatch>]
     */
    @POST("{repo}/-/git/commit-annotations-in-batch")
    suspend fun getCommitAnnotationsInBatch(@Path("repo", encoded = true) repo: kotlin.String, @Body getCommitAnnotationsForm: WebGetCommitAnnotationsInBatchForm): kotlin.collections.List<WebCommitAnnotationInBatch>

    /**
     * GET {repo}/-/commit-assets/download/{commit_id}/{filename}
     * 下载 Commit 附件。Download commit attachments.
     * 302 重定向到有时效的下载地址。 302 redirect to a time-limited download URL. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 302: Found
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param commitId 提交的哈希值。Commit hash.
     * @param filename 文件名称。示例：&#x60;test.png&#x60;
     * @param share 是否可下载;302跳转12h有效最多10次。Downloadable;302 valid 12h,max 10 downloads. (optional, default to false)
     * @return [Unit]
     */
    @GET("{repo}/-/commit-assets/download/{commit_id}/{filename}")
    suspend fun getCommitAssets(@Path("repo", encoded = true) repo: kotlin.String, @Path("commit_id") commitId: kotlin.String, @Path("filename") filename: kotlin.String, @Query("share") share: kotlin.Boolean? = false)

    /**
     * GET {repo}/-/git/commit-assets/{sha1}
     * 查询提交附件列表。List commit assets.
     * 查询指定提交上关联的所有附件列表。返回每个附件的名称、大小、下载地址等信息。 List all assets associated with the specified commit. Returns the name, size, and download URL of each asset. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha1 提交的哈希值。Commit hash.
     * @return [kotlin.collections.List<ApiCommitAsset>]
     */
    @GET("{repo}/-/git/commit-assets/{sha1}")
    suspend fun getCommitAssetsBySha(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha1") sha1: kotlin.String): kotlin.collections.List<ApiCommitAsset>

    /**
     * GET {repo}/-/git/commit-statuses/{commitish}
     * 查询提交状态检查。Get commit statuses.
     * 查询指定提交关联的所有 CI/CD 状态检查结果。 List all CI/CD status check results for the specified commit. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param commitish 提交哈希。Commit SHA.
     * @return [kotlin.collections.List<GitInternalDtoApiCommitStatus>]
     */
    @GET("{repo}/-/git/commit-statuses/{commitish}")
    suspend fun getCommitStatuses(@Path("repo", encoded = true) repo: kotlin.String, @Path("commitish") commitish: kotlin.String): kotlin.collections.List<GitInternalDtoApiCommitStatus>

    /**
     * GET {repo}/-/git/compare/{base_head}
     * 比较提交差异。Compare commits.
     * 比较两个提交、分支或标签之间的差异。&#x60;base_head&#x60; 参数格式为 &#x60;base...head&#x60;，返回两者之间的提交列表和文件变更信息。 Compare the differences between two commits, branches, or tags. The &#x60;base_head&#x60; parameter format is &#x60;base...head&#x60;. Returns the commit list and file change information between them. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param baseHead 用于Git比较操作的基准和头部分支或提交的SHA值。格式：&#x60;base...head&#x60;
     * @return [ApiCompareResponse]
     */
    @GET("{repo}/-/git/compare/{base_head}")
    suspend fun getCompareCommits(@Path("repo", encoded = true) repo: kotlin.String, @Path("base_head") baseHead: kotlin.String): ApiCompareResponse

    /**
     * GET {repo}/-/git/contents/{file_path}
     * 查询仓库文件内容。Get repository file content.
     * 根据文件路径查询仓库中的文件内容或目录列表。如果路径指向文件，返回文件内容（Base64 编码）及元数据；如果路径指向目录，返回该目录下的条目列表。通过 &#x60;ref&#x60; 参数指定分支或提交。 Query file content or directory listing in the repository by file path. If the path points to a file, returns the file content (Base64 encoded) and metadata; if it points to a directory, returns the entries in that directory. Use the &#x60;ref&#x60; parameter to specify a branch or commit. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param filePath 文件路径。File path.
     * @param ref 提交的哈希值或分支名称。Commit hash or branch name. (optional)
     * @return [ApiContent]
     */
    @GET("{repo}/-/git/contents/{file_path}")
    suspend fun getContent(@Path("repo", encoded = true) repo: kotlin.String, @Path("file_path") filePath: kotlin.String, @Query("ref") ref: kotlin.String? = null): ApiContent

    /**
     * GET {repo}/-/git/contents
     * 查询仓库根目录内容。Get repository root contents.
     * 查询指定仓库根目录下的文件和子目录列表。通过 &#x60;ref&#x60; 参数指定分支或提交，默认为 HEAD。返回目录条目的类型、名称、大小等信息。 List files and subdirectories in the root directory of the specified repository. Use the &#x60;ref&#x60; parameter to specify a branch or commit (default: HEAD). Returns the type, name, and size of each directory entry. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param ref 提交的哈希值或分支名称。Commit hash or branch name. (optional)
     * @return [ApiContent]
     */
    @GET("{repo}/-/git/contents")
    suspend fun getContentWithoutPath(@Path("repo", encoded = true) repo: kotlin.String, @Query("ref") ref: kotlin.String? = null): ApiContent

    /**
     * GET {repo}/-/git/head
     * 获取默认分支。Get default branch.
     * 获取仓库的默认分支（HEAD 指向）信息，包括分支名称及是否为保护分支。 Get the default branch (HEAD) information of the repository, including branch name and whether it is a protected branch. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @return [OpenapiHeadRef]
     */
    @GET("{repo}/-/git/head")
    suspend fun getHead(@Path("repo", encoded = true) repo: kotlin.String): OpenapiHeadRef

    /**
     * GET {slug}/-/lfs/{oid}
     * 获取 LFS 文件下载链接。Get LFS file download URL.
     * 获取 Git LFS 大文件的预签名下载链接。通过 OID 定位文件，返回 302 重定向到实际的下载地址。使用 &#x60;name&#x60; 参数指定下载时的文件名，未提供时默认使用 OID。 Get a pre-signed download URL for a Git LFS large file. Locates the file by OID and returns a 302 redirect to the actual download URL. Supports specifying a filename via the &#x60;name&#x60; parameter; defaults to OID if not provided. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param slug 仓库标识符。格式：&#x60;组织名称/仓库名称&#x60;. Repository identifier. Format: &#x60;org_name/repo_name&#x60;
     * @param oid LFS文件的唯一标识符。
     * @param name LFS文件名称。未提供时默认使用oid作为文件名。 (optional)
     * @return [Unit]
     */
    @GET("{slug}/-/lfs/{oid}")
    suspend fun getPresignedLFSDownloadLink(@Path("slug") slug: kotlin.String, @Path("oid") oid: kotlin.String, @Query("name") name: kotlin.String? = null)

    /**
     * GET {repo}/-/git/raw/{ref_with_path}
     * 获取文件原始内容。Get raw file content.
     * 获取仓库中指定引用（分支、标签或提交）下某个文件的原始内容。通过 &#x60;max_in_byte&#x60; 参数限制返回内容的大小。秘密仓库禁止使用。设置 &#x60;download&#x60; 参数可触发浏览器下载行为。 Get the raw content of a file under a specified reference (branch, tag, or commit). Supports limiting the returned content size via &#x60;max_in_byte&#x60;. Not available for secret repositories. Supports triggering browser download via the &#x60;download&#x60; parameter. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param refWithPath 包含路径的Git引用。格式：&#x60;分支名/文件路径&#x60;,&#x60;标签名/文件路径&#x60;,&#x60;提交哈希/文件路径&#x60;
     * @param maxInByte 获得文件内容大小限制（字节），0表示使用gitConfig.RawFileLimitInByte配置值。 (optional, default to 0)
     * @return [kotlin.String]
     */
    @GET("{repo}/-/git/raw/{ref_with_path}")
    suspend fun getRaw(@Path("repo", encoded = true) repo: kotlin.String, @Path("ref_with_path") refWithPath: kotlin.String, @Query("max_in_byte") maxInByte: kotlin.Int? = 0): kotlin.String

    /**
     * GET {repo}/-/git/tags/{tag}
     * 获取标签。Get tag.
     * 根据标签名称获取指定标签的详细信息，包括标签类型（轻量标签或附注标签）、关联的提交哈希、标签消息及创建者信息等。 Get detailed information of the specified tag by name, including tag type (lightweight or annotated), associated commit hash, tag message, and creator information. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param tag 标签名称。示例：&#x60;v1.0.0&#x60;. Tag name. Example: &#x60;v1.0.0&#x60;
     * @return [ApiTag]
     */
    @GET("{repo}/-/git/tags/{tag}")
    suspend fun getTag(@Path("repo", encoded = true) repo: kotlin.String, @Path("tag") tag: kotlin.String): ApiTag

    /**
     * GET {repo}/-/git/tag-annotations/{tag}
     * 查询标签元数据。Get tag annotations.
     * 查询指定标签上附加的所有自定义元数据（Annotations）列表。元数据以键值对形式存储，用于记录标签的额外信息。 List all custom metadata (Annotations) attached to the specified tag. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param tag 标签名称。示例：&#x60;v1.0.0&#x60;. Tag name. Example: &#x60;v1.0.0&#x60;
     * @return [kotlin.collections.List<WebTagAnnotation>]
     */
    @GET("{repo}/-/git/tag-annotations/{tag}")
    suspend fun getTagAnnotations(@Path("repo", encoded = true) repo: kotlin.String, @Path("tag") tag: kotlin.String): kotlin.collections.List<WebTagAnnotation>

    /**
     * GET {repo}/-/git/branches
     * 查询分支列表。List branches.
     * 分页查询指定仓库中的分支列表。返回每个分支的名称、保护与锁定状态，以及分支指向的最新提交对象。 Paginate the branch list of the specified repository. Returns each branch name, protection and lock status, and the latest commit object the branch points to. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @param query 分支名称关键字，按分支名过滤。Branch name keyword, filter by branch name. (optional)
     * @return [kotlin.collections.List<ApiBranch>]
     */
    @GET("{repo}/-/git/branches")
    suspend fun listBranches(@Path("repo", encoded = true) repo: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("query") query: kotlin.String? = null): kotlin.collections.List<ApiBranch>

    /**
     * GET {repo}/-/git/commits
     * 查询提交列表。List commits.
     * 分页查询指定仓库中的提交记录。支持按分支或提交哈希指定起始点，按作者、提交者筛选，按时间范围过滤。返回每条提交的哈希值、消息、作者、时间等信息。 Paginate commits of the specified repository. Supports specifying a starting point by branch or commit hash, filtering by author/committer, and filtering by time range. Returns hash, message, author, and time for each commit. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha 提交标识符。格式：&#x60;分支名称&#x60;,&#x60;提交哈希值&#x60;. Commit identifier. Format: &#x60;branch_name&#x60;,&#x60;commit_hash&#x60; (optional)
     * @param author 作者匹配模式，支持Git原生正则表达式匹配作者信息。 (optional)
     * @param committer 提交者匹配模式，支持Git原生正则表达式匹配提交者信息。 (optional)
     * @param since 提交时间起始范围。示例：&#x60;2025-01-01T00:00:00Z&#x60;. Commit time range start. Example: &#x60;2025-01-01T00:00:00Z&#x60; (optional)
     * @param until 提交时间结束范围。示例：&#x60;2025-12-31T23:59:59Z&#x60;. Commit time range end. Example: &#x60;2025-12-31T23:59:59Z&#x60; (optional)
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiCommit>]
     */
    @GET("{repo}/-/git/commits")
    suspend fun listCommits(@Path("repo", encoded = true) repo: kotlin.String, @Query("sha") sha: kotlin.String? = null, @Query("author") author: kotlin.String? = null, @Query("committer") committer: kotlin.String? = null, @Query("since") since: kotlin.String? = null, @Query("until") until: kotlin.String? = null, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiCommit>

    /**
     * GET {repo}/-/git/tags
     * 查询标签列表。List tags.
     * 分页查询指定仓库中的 Git 标签列表。返回每个标签的名称、关联的提交信息及标签消息等。 Paginate the Git tag list of the specified repository. Returns the name, associated commit information, and tag message for each tag. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiTag>]
     */
    @GET("{repo}/-/git/tags")
    suspend fun listTags(@Path("repo", encoded = true) repo: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiTag>

    /**
     * PATCH {repo}/-/git/commit-assets/{sha1}/{asset_id}
     * 更新提交附件。Update commit asset.
     * 更新指定提交下已有附件的属性，目前支持设置附件保留时间（&#x60;ttl&#x60;，单位天）：&#x60;0&#x60; 表示永久保留，最大不能超过 180 天。 新的过期时间从本次调用时刻开始计算，不在原过期时间上顺延；已经过期的附件不允许再设置保留时间。 Update attributes of an existing asset under the specified commit. Currently supports setting the retention days (&#x60;ttl&#x60;): &#x60;0&#x60; means permanent, max 180 days. The new expiration time is calculated from the moment of this call rather than extended from the previous one. Expired assets cannot be updated. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha1 提交的哈希值。Commit hash.
     * @param assetId 附件唯一标识符。Attachment unique identifier.
     * @param patchCommitAssetForm 附件更新表单。Patch commit asset form.
     * @return [ApiCommitAsset]
     */
    @PATCH("{repo}/-/git/commit-assets/{sha1}/{asset_id}")
    suspend fun patchCommitAsset(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha1") sha1: kotlin.String, @Path("asset_id") assetId: kotlin.String, @Body patchCommitAssetForm: OpenapiPatchCommitAssetForm): ApiCommitAsset

    /**
     * POST {repo}/-/git/commit-assets/{sha1}/asset-upload-confirmation/{upload_token}/{asset_path}
     * 确认提交附件上传。Confirm commit asset upload.
     * 确认提交附件已上传完成。在文件通过预签名 URL 上传成功后，必须调用此接口完成上传确认，附件才会正式关联到提交中。 Confirm that the commit asset has been uploaded. After the file is uploaded via the pre-signed URL, you must call this endpoint to complete the upload confirmation. The asset will only be formally associated with the commit after confirmation. &#x60;upload_token&#x60; 和 &#x60;asset_path&#x60; 参数从获取上传地址接口返回的 &#x60;verify_url&#x60; 中提取。 通过 &#x60;ttl&#x60; 参数设置附件保留天数（0 表示永久，最大 180 天）。 Use the &#x60;ttl&#x60; parameter to set the number of days to retain the asset (0 for permanent, max 180 days). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha1 提交的哈希值。Commit hash.
     * @param uploadToken PostCommitAssetUploadURL接口返回值verify_url字段提取的upload_token。
     * @param assetPath PostCommitAssetUploadURL接口返回值verify_url字段提取的asset_path。
     * @param ttl 附件保持的天数。0 表示永久，最大不能超过 180 天. Attachment retention days. 0 means permanent, max 180 days. (optional)
     * @return [Unit]
     */
    @POST("{repo}/-/git/commit-assets/{sha1}/asset-upload-confirmation/{upload_token}/{asset_path}")
    suspend fun postCommitAssetUploadConfirmation(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha1") sha1: kotlin.String, @Path("upload_token") uploadToken: kotlin.String, @Path("asset_path") assetPath: kotlin.String, @Query("ttl") ttl: kotlin.Long? = null)

    /**
     * POST {repo}/-/git/commit-assets/{sha1}/asset-upload-url
     * 获取提交附件上传地址。Get commit asset upload URL.
     * 为指定提交生成附件上传的预签名 URL。返回上传地址（upload_url）、过期时间及上传确认地址（verify_url）。 Generate a pre-signed URL for uploading an asset to the specified commit. Returns the upload URL, expiration time, and upload confirmation URL. 上传流程为：先调用此接口获取上传地址，然后将文件 PUT 到上传地址，最后调用确认接口完成上传。 Upload process: first call this endpoint to get the upload URL, then PUT the file to the upload URL, and finally call the confirmation endpoint to complete the upload. 通过 &#x60;ttl&#x60; 参数可设置附件保留天数。 Use the &#x60;ttl&#x60; parameter to set the number of days to retain the asset. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha1 提交的哈希值。Commit hash.
     * @param createCommitAssetUploadUrlForm 创建提交制品上传URL表单。Post Commit Asset Upload URL Form.
     * @return [OpenapiCommitAssetUploadURL]
     */
    @POST("{repo}/-/git/commit-assets/{sha1}/asset-upload-url")
    suspend fun postCommitAssetUploadURL(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha1") sha1: kotlin.String, @Body createCommitAssetUploadUrlForm: OpenapiPostCommitAssetUploadURLForm): OpenapiCommitAssetUploadURL

    /**
     * PUT {repo}/-/git/commit-annotations/{sha}
     * 设置提交元数据。Set commit annotations.
     * 为指定提交设置自定义元数据。传入的元数据键值对将覆盖已有的同名键。可一次设置多个键值对。 Set custom metadata for the specified commit. Incoming key-value pairs will overwrite existing keys with the same name. Multiple key-value pairs can be set at once. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param sha 提交的哈希值。Commit hash.
     * @param putCommitAnnotationsForm 更新提交注解表单。Put Commit Annotations Form.
     * @return [Unit]
     */
    @PUT("{repo}/-/git/commit-annotations/{sha}")
    suspend fun putCommitAnnotations(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha") sha: kotlin.String, @Body putCommitAnnotationsForm: OpenapiPutCommitAnnotationsForm)

    /**
     * PUT {repo}/-/git/tag-annotations/{tag}
     * 设置标签元数据。Set tag annotations.
     * 为指定标签设置自定义元数据。传入的元数据键值对将覆盖已有的同名键。可一次设置多个键值对。 Set custom metadata for the specified tag. Incoming key-value pairs will overwrite existing keys with the same name. Multiple key-value pairs can be set at once. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param tag 标签名称。示例：&#x60;v1.0.0&#x60;. Tag name. Example: &#x60;v1.0.0&#x60;
     * @param putTagAnnotationsForm 标签注解更新表单。Put Tag Annotations Form.
     * @return [Unit]
     */
    @PUT("{repo}/-/git/tag-annotations/{tag}")
    suspend fun putTagAnnotations(@Path("repo", encoded = true) repo: kotlin.String, @Path("tag") tag: kotlin.String, @Body putTagAnnotationsForm: OpenapiPutTagAnnotationsForm)

}
