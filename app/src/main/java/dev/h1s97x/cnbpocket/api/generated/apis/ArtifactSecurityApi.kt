package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.DtoOpenAPIArtifactOverview

interface ArtifactSecurityApi {
    /**
     * GET {slug}/-/sca-artifact-scan/{type}/{name}/-/tag/{tag}/security/overview
     * 查询制品安全概览。Get artifact security overview.
     * 获取指定制品的安全概览，包括漏洞、许可证、SBOM 等维度的统计。 Get artifact security overview, including statistics on vulnerabilities, licenses, and SBOM. 容器制品（docker）不返回 artifact_sbom 字段，返回体为 OpenAPIArtifactOciOverview。 Container artifacts (docker) return OpenAPIArtifactOciOverview without artifact_sbom. 访问令牌调用此接口需包含以下权限。Required permissions for access token. registry-security:r 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-security:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 500: Internal Server Error
     *
     * @param slug 仓库路径。Repo path.
     * @param type 制品类型。通用: maven, npm, pypi 等；容器: docker。Artifact type. Common: maven, npm, pypi etc.; Container: docker
     * @param name 包名/仓库名。Package or repository name.
     * @param tag 版本名(tag)。Artifact version tag.
     * @param filename 文件名（pypi 类型建议传入；未传时以 artifactID 作为默认值）。File name (recommended for pypi; defaults to artifactID if omitted). (optional)
     * @param types 类型: artifact_vulnerability,artifact_license,artifact_sbom，逗号分隔。容器制品不支持 sbom。 (optional)
     * @return [DtoOpenAPIArtifactOverview]
     */
    @GET("{slug}/-/sca-artifact-scan/{type}/{name}/-/tag/{tag}/security/overview")
    suspend fun getArtifactSecurityOverview(@Path("slug") slug: kotlin.String, @Path("type") type: kotlin.String, @Path("name") name: kotlin.String, @Path("tag") tag: kotlin.String, @Query("filename") filename: kotlin.String? = null, @Query("types") types: kotlin.String? = null): DtoOpenAPIArtifactOverview

}
