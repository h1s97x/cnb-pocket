package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiRelease
import dev.h1s97x.cnbpocket.api.generated.models.ApiReleaseAsset
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiPatchReleaseAssetForm
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiPatchReleaseForm
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiPostReleaseAssetUploadURLForm
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiPostReleaseForm
import dev.h1s97x.cnbpocket.api.generated.models.OpenapiReleaseAssetUploadURL

interface ReleasesApi {
    /**
     * DELETE {repo}/-/releases/{release_id}
     * 删除版本。Delete release.
     * 删除指定的版本发布记录。删除版本不会删除对应的 Git 标签，标签仍会保留在仓库中。如需同时删除标签，需单独调用删除标签接口。 Delete the specified release. Note: Deleting a release does not delete the corresponding Git tag; the tag will remain in the repository. To delete the tag as well, call the delete tag endpoint separately. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param releaseId 版本唯一标识符。Version unique identifier.
     * @return [Unit]
     */
    @DELETE("{repo}/-/releases/{release_id}")
    suspend fun deleteRelease(@Path("repo", encoded = true) repo: kotlin.String, @Path("release_id") releaseId: kotlin.String)

    /**
     * DELETE {repo}/-/releases/{release_id}/assets/{asset_id}
     * 删除版本附件。Delete release asset.
     * 删除指定版本下的单个附件。删除后该附件将无法恢复。操作成功后返回 204 无内容响应。 Delete a single asset from the specified release. The asset cannot be recovered after deletion. Returns 204 No Content on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param releaseId 版本唯一标识符。Version unique identifier.
     * @param assetId 附件唯一标识符。Attachment unique identifier.
     * @return [Unit]
     */
    @DELETE("{repo}/-/releases/{release_id}/assets/{asset_id}")
    suspend fun deleteReleaseAsset(@Path("repo", encoded = true) repo: kotlin.String, @Path("release_id") releaseId: kotlin.String, @Path("asset_id") assetId: kotlin.String)

    /**
     * GET {repo}/-/releases/latest
     * 获取最新版本。Get latest release.
     * 获取指定仓库中最新的正式版本发布。仅返回标记为最新（latest）的版本。如果仓库没有任何符合条件的版本发布，将返回 404 错误。 Get the latest formal release of the specified repository. Only returns the release marked as latest. Returns 404 if the repository has no eligible release. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @return [ApiRelease]
     */
    @GET("{repo}/-/releases/latest")
    suspend fun getLatestRelease(@Path("repo", encoded = true) repo: kotlin.String): ApiRelease

    /**
     * GET {repo}/-/releases/{release_id}/assets/{asset_id}
     * 获取版本附件。Get release asset.
     * 根据附件 ID 获取指定版本下单个附件的详细信息，包括文件名、大小、下载地址等。 Get detailed information of a single asset by asset ID under the specified release, including file name, size, and download URL. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param releaseId 版本唯一标识符。Version unique identifier.
     * @param assetId 附件唯一标识符。Attachment unique identifier.
     * @return [ApiReleaseAsset]
     */
    @GET("{repo}/-/releases/{release_id}/assets/{asset_id}")
    suspend fun getReleaseAsset(@Path("repo", encoded = true) repo: kotlin.String, @Path("release_id") releaseId: kotlin.String, @Path("asset_id") assetId: kotlin.String): ApiReleaseAsset

    /**
     * GET {repo}/-/releases/{release_id}
     * 获取版本。Get release.
     * 根据版本 ID 获取指定版本的详细信息，包括标签名称、标题、描述、发布状态、附件列表等完整信息。 Get detailed information of the specified release by ID, including tag name, title, description, release status, asset list, and other complete information. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param releaseId 版本唯一标识符。Version unique identifier.
     * @return [ApiRelease]
     */
    @GET("{repo}/-/releases/{release_id}")
    suspend fun getReleaseByID(@Path("repo", encoded = true) repo: kotlin.String, @Path("release_id") releaseId: kotlin.String): ApiRelease

    /**
     * GET {repo}/-/releases/tags/{tag}
     * 根据标签获取版本。Get release by tag.
     * 根据 Git 标签名称获取对应的版本发布详情，包括标题、描述、发布状态、附件列表等完整信息。如果该标签没有关联的版本发布，将返回 404 错误。 Get the release details corresponding to a Git tag name, including title, description, release status, asset list, etc. Returns 404 if the tag has no associated release. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param tag 标签名称。Tag name.
     * @return [ApiRelease]
     */
    @GET("{repo}/-/releases/tags/{tag}")
    suspend fun getReleaseByTag(@Path("repo", encoded = true) repo: kotlin.String, @Path("tag") tag: kotlin.String): ApiRelease

    /**
     * GET {repo}/-/releases/download/{tag}/{filename}
     * 下载 Release 附件。Download release attachments.
     * 302 重定向到有时效的下载地址。 302 redirect to a time-limited download URL. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 302: Found
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param tag 标签名称。示例：&#x60;v1.0.0&#x60;。Tag name. Example: &#x60;v1.0.0&#x60;
     * @param filename 文件名称。示例：&#x60;test.png&#x60;
     * @param share 是否可下载;302跳转12h有效最多10次。Downloadable;302 valid 12h,max 10 downloads. (optional, default to false)
     * @return [Unit]
     */
    @GET("{repo}/-/releases/download/{tag}/{filename}")
    suspend fun getReleasesAsset(@Path("repo", encoded = true) repo: kotlin.String, @Path("tag") tag: kotlin.String, @Path("filename") filename: kotlin.String, @Query("share") share: kotlin.Boolean? = false)

    /**
     * HEAD {repo}/-/releases/download/{tag}/{filename}
     * 检查 Release 附件。Check release attachment.
     * 检查 Release 附件是否存在，存在返回 200，不存在返回 404。 Check if the release attachment exists. Returns 200 if exists, 404 otherwise. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param tag 标签名称。示例：&#x60;v1.0.0&#x60;。Tag name. Example: &#x60;v1.0.0&#x60;
     * @param filename 文件名称。示例：&#x60;test.png&#x60;
     * @return [Unit]
     */
    @HEAD("{repo}/-/releases/download/{tag}/{filename}")
    suspend fun headReleasesAsset(@Path("repo", encoded = true) repo: kotlin.String, @Path("tag") tag: kotlin.String, @Path("filename") filename: kotlin.String)

    /**
     * GET {repo}/-/releases
     * 查询版本列表。List releases.
     * 分页查询指定仓库中的版本发布列表。返回每个版本的标签名称、标题、描述、发布状态等信息，按创建时间倒序排列。 Paginate releases of the specified repository. Returns the tag name, title, description, release status, etc. for each release, ordered by creation time in descending order. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [kotlin.collections.List<ApiRelease>]
     */
    @GET("{repo}/-/releases")
    suspend fun listReleases(@Path("repo", encoded = true) repo: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<ApiRelease>

    /**
     * PATCH {repo}/-/releases/{release_id}
     * 更新版本。Update release.
     * 更新指定版本的基本信息。支持修改版本标题、描述、草稿状态、预发布状态及是否为最新版本等字段。支持部分更新，仅传入需要修改的字段即可。 Update basic information of the specified release. Supports modifying title, description, draft status, prerelease status, and latest release flag. Supports partial updates; only pass the fields that need to be changed. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param releaseId 版本唯一标识符。Version unique identifier.
     * @param patchReleaseForm 发行版更新表单。Patch release form.
     * @return [Unit]
     */
    @PATCH("{repo}/-/releases/{release_id}")
    suspend fun patchRelease(@Path("repo", encoded = true) repo: kotlin.String, @Path("release_id") releaseId: kotlin.String, @Body patchReleaseForm: OpenapiPatchReleaseForm)

    /**
     * PATCH {repo}/-/releases/{release_id}/assets/{asset_id}
     * 更新版本附件。Update release asset.
     * 更新指定版本下已有附件的属性，目前支持设置附件保留时间（&#x60;ttl&#x60;，单位天）：&#x60;0&#x60; 表示永久保留，最大不能超过 180 天。 新的过期时间从本次调用时刻开始计算，不在原过期时间上顺延；已经过期的附件不允许再设置保留时间。 Update attributes of an existing asset under the specified release. Currently supports setting the retention days (&#x60;ttl&#x60;): &#x60;0&#x60; means permanent, max 180 days. The new expiration time is calculated from the moment of this call rather than extended from the previous one. Expired assets cannot be updated. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param releaseId 版本唯一标识符。Version unique identifier.
     * @param assetId 附件唯一标识符。Attachment unique identifier.
     * @param patchReleaseAssetForm 附件更新表单。Patch release asset form.
     * @return [ApiReleaseAsset]
     */
    @PATCH("{repo}/-/releases/{release_id}/assets/{asset_id}")
    suspend fun patchReleaseAsset(@Path("repo", encoded = true) repo: kotlin.String, @Path("release_id") releaseId: kotlin.String, @Path("asset_id") assetId: kotlin.String, @Body patchReleaseAssetForm: OpenapiPatchReleaseAssetForm): ApiReleaseAsset

    /**
     * POST {repo}/-/releases
     * 创建版本。Create release.
     * 在指定仓库中创建版本发布。需指定标签名称和目标提交（commitish），可选设置版本标题、描述、是否为草稿、是否为预发布等。 如果指定的标签不存在，将基于 &#x60;target_commitish&#x60; 自动创建标签。通过 &#x60;make_latest&#x60; 参数 If the specified tag does not exist, a tag will be automatically created based on 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param createReleaseForm 创建版本发布表单，附件可选。Post Release Form, attachment is optional.
     * @return [ApiRelease]
     */
    @POST("{repo}/-/releases")
    suspend fun postRelease(@Path("repo", encoded = true) repo: kotlin.String, @Body createReleaseForm: OpenapiPostReleaseForm): ApiRelease

    /**
     * POST {repo}/-/releases/{release_id}/asset-upload-confirmation/{upload_token}/{asset_path}
     * 确认附件上传。Confirm asset upload.
     * 确认版本附件已上传完成。在文件通过预签名 URL 上传成功后，必须调用此接口完成上传确认，附件才会正式关联到版本中。 Confirm that the release asset has been uploaded. After the file is uploaded via the pre-signed URL, you must call this endpoint to complete the upload confirmation. The asset will only be formally associated with the release after confirmation. &#x60;upload_token&#x60; 和 &#x60;asset_path&#x60; 参数从获取上传地址接口返回的 &#x60;verify_url&#x60; 中提取。 The &#x60;upload_token&#x60; and &#x60;asset_path&#x60; parameters are extracted from the &#x60;verify_url&#x60; returned by the upload URL endpoint. 通过 &#x60;ttl&#x60; 参数设置附件保留天数（0 表示永久，最大 180 天）。 Use the &#x60;ttl&#x60; parameter to set the number of days to retain the asset (0 for permanent, max 180 days). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param releaseId 版本唯一标识符。Version unique identifier.
     * @param uploadToken PostReleaseAssetUploadURL接口返回值verify_url字段提取的upload_token。
     * @param assetPath PostReleaseAssetUploadURL接口返回值verify_url字段提取的asset_path。
     * @param ttl 附件保持的天数。0 表示永久，最大不能超过 180 天. Attachment retention days. 0 means permanent, max 180 days. (optional)
     * @return [Unit]
     */
    @POST("{repo}/-/releases/{release_id}/asset-upload-confirmation/{upload_token}/{asset_path}")
    suspend fun postReleaseAssetUploadConfirmation(@Path("repo", encoded = true) repo: kotlin.String, @Path("release_id") releaseId: kotlin.String, @Path("upload_token") uploadToken: kotlin.String, @Path("asset_path") assetPath: kotlin.String, @Query("ttl") ttl: kotlin.Long? = null)

    /**
     * POST {repo}/-/releases/{release_id}/asset-upload-url
     * 获取附件上传地址。Get asset upload URL.
     * 为指定版本生成附件上传的预签名 URL。返回上传地址（upload_url）、过期时间及上传确认地址（verify_url）。 Generate a pre-signed URL for uploading an asset to the specified release. Returns the upload URL (upload_url), expiration time, and upload confirmation URL (verify_url). 上传流程为：先调用此接口获取上传地址，然后将文件 PUT 到上传地址，最后调用确认接口完成上传。 Upload process: first call this endpoint to get the upload URL, then PUT the file to the upload URL, and finally call the confirmation endpoint to complete the upload. 支持通过 &#x60;overwrite&#x60; 参数覆盖同名附件，通过 &#x60;ttl&#x60; 参数设置附件保留天数。 Supports overwriting assets with the same name via the &#x60;overwrite&#x60; parameter, and setting asset retention days via the &#x60;ttl&#x60; parameter. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-release:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param releaseId 版本唯一标识符。Version unique identifier.
     * @param createReleaseAssetUploadUrlForm 发布制品上传URL表单。Release asset upload URL form.
     * @return [OpenapiReleaseAssetUploadURL]
     */
    @POST("{repo}/-/releases/{release_id}/asset-upload-url")
    suspend fun postReleaseAssetUploadURL(@Path("repo", encoded = true) repo: kotlin.String, @Path("release_id") releaseId: kotlin.String, @Body createReleaseAssetUploadUrlForm: OpenapiPostReleaseAssetUploadURLForm): OpenapiReleaseAssetUploadURL

}
