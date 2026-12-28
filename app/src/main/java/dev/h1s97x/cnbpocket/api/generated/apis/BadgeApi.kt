package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoGetBadgeReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoGetBadgeResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoListBadgeResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoUploadBadgeReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoUploadBadgeResult

interface BadgeApi {
    /**
     * GET {repo}/-/badge/git/{sha}/{badge}
     * 获取徽章数据。Get badge data.
     * 根据 commit SHA 和徽章名称获取徽章 SVG 或 JSON 数据。 Get badge SVG or JSON data by commit SHA and badge name. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-commit-status:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库完整路径。Full repository path.
     * @param sha latest 或 commit 8 位短 hash（例如 89d48c07）。latest or 8-char short commit hash (e.g. 89d48c07).
     * @param badge 徽章名，例如 pr 事件徽章名为：ci/status/pull_request, 如需获取 JSON 数据，可加上 .json 后缀，如：ci/status/pull_request.json
     * @param request 获取徽章参数。GetBadge params.
     * @return [DtoGetBadgeResult]
     */
    @HTTP(method = "GET", path = "{repo}/-/badge/git/{sha}/{badge}", hasBody = true)
    suspend fun getBadge(@Path("repo", encoded = true) repo: kotlin.String, @Path("sha") sha: kotlin.String, @Path("badge") badge: kotlin.String, @Body request: DtoGetBadgeReq): DtoGetBadgeResult

    /**
     * GET {repo}/-/badge/list
     * 获取徽章列表。Get badge list.
     * 获取指定仓库下所有徽章的列表数据。 Get the list of all badges under the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-commit-status:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库完整路径。Full repository path.
     * @param request 徽章列表参数。ListBadge params.
     * @return [DtoListBadgeResult]
     */
    @HTTP(method = "GET", path = "{repo}/-/badge/list", hasBody = true)
    suspend fun listBadge(@Path("repo", encoded = true) repo: kotlin.String, @Body request: kotlin.Any): DtoListBadgeResult

    /**
     * POST {repo}/-/badge/upload
     * 上传徽章数据。Upload badge data.
     * 上传 CI/CD 徽章数据（如构建状态、覆盖率等）到指定仓库。 Upload CI/CD badge data (e.g., build status, coverage) to the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-commit-status:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库完整路径。Full repository path.
     * @param request 上传徽章参数。UploadBadge params.
     * @return [DtoUploadBadgeResult]
     */
    @POST("{repo}/-/badge/upload")
    suspend fun uploadBadge(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoUploadBadgeReq): DtoUploadBadgeResult

}
