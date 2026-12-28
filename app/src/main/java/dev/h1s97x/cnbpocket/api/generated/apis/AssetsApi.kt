package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.DtoAssetRecords

interface AssetsApi {
    /**
     * DELETE {repo}/-/assets/{assetID}
     * 删除 asset 记录。Delete an asset record by ID.
     * 通过 asset 记录 ID 删除附件（Release 和 Commit 附件不适用）。 Delete an asset by record ID (not applicable to release and commit assets). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *  - 422: release和commit附件不能通过该接口删除
     *
     * @param repo 仓库。Repo.
     * @param assetID 资源 ID。Asset ID.
     * @return [Unit]
     */
    @DELETE("{repo}/-/assets/{assetID}")
    suspend fun deleteAsset(@Path("repo", encoded = true) repo: kotlin.String, @Path("assetID") assetID: kotlin.Long)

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
     * GET {slug}/-/list-assets
     * 获取仓库 asset 记录列表。Get repository asset records.
     * 分页查询指定仓库中所有资源附件的上传记录。 Paginate the upload records of all resource attachments in the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param page 第几页，从1开始。Page number, starting from 1. (optional, default to 1)
     * @param pageSize 每页多少条数据。Number of items per page. (optional, default to 10)
     * @return [kotlin.collections.List<DtoAssetRecords>]
     */
    @GET("{slug}/-/list-assets")
    suspend fun listAssets(@Path("slug") slug: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<DtoAssetRecords>

}
