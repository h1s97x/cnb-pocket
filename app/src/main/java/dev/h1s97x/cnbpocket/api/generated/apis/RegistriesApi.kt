package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.DtoPackage
import dev.h1s97x.cnbpocket.api.generated.models.DtoPackageDetail
import dev.h1s97x.cnbpocket.api.generated.models.DtoProvenance
import dev.h1s97x.cnbpocket.api.generated.models.DtoRegistry4User
import dev.h1s97x.cnbpocket.api.generated.models.DtoTagDetail
import dev.h1s97x.cnbpocket.api.generated.models.DtoUpdatePackageRequest
import dev.h1s97x.cnbpocket.api.generated.models.PlatformServiceApiInternalModelsArtifactoryDtoTag

interface RegistriesApi {

    /**
    * enum for parameter type
    */
    @Serializable
    enum class TypeDeletePackage(val value: kotlin.String) {
        @SerialName(value = "docker") docker("docker"),
        @SerialName(value = "helm") helm("helm"),
        @SerialName(value = "oci") oci("oci"),
        @SerialName(value = "maven") maven("maven"),
        @SerialName(value = "npm") npm("npm"),
        @SerialName(value = "ohpm") ohpm("ohpm"),
        @SerialName(value = "pypi") pypi("pypi"),
        @SerialName(value = "nuget") nuget("nuget"),
        @SerialName(value = "composer") composer("composer"),
        @SerialName(value = "conan") conan("conan"),
        @SerialName(value = "cargo") cargo("cargo")
    }

    /**
     * DELETE {slug}/-/packages/{type}/{name}
     * 删除制品。Delete the specific package.
     * 删除指定制品仓库下的指定包及其所有标签。 Delete the specified package and all its tags. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-package-delete:rw
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。 Slug.
     * @param type 制品类型。Type.
     * @param name 制品名称。Package name.
     * @return [Unit]
     */
    @DELETE("{slug}/-/packages/{type}/{name}")
    suspend fun deletePackage(@Path("slug") slug: kotlin.String, @Path("type") type: kotlin.String, @Path("name") name: kotlin.String)


    /**
    * enum for parameter type
    */
    @Serializable
    enum class TypeDeletePackageTag(val value: kotlin.String) {
        @SerialName(value = "docker") docker("docker"),
        @SerialName(value = "helm") helm("helm"),
        @SerialName(value = "oci") oci("oci"),
        @SerialName(value = "maven") maven("maven"),
        @SerialName(value = "npm") npm("npm"),
        @SerialName(value = "ohpm") ohpm("ohpm"),
        @SerialName(value = "pypi") pypi("pypi"),
        @SerialName(value = "nuget") nuget("nuget"),
        @SerialName(value = "composer") composer("composer"),
        @SerialName(value = "conan") conan("conan"),
        @SerialName(value = "cargo") cargo("cargo")
    }

    /**
     * DELETE {slug}/-/packages/{type}/{name}/-/tag/{tag}
     * 删除制品标签。Delete package tag.
     * 删除制品指定标签。 Delete the specified tag. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-package-delete:rw
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param type 类型。Type.
     * @param name 名称。Name.
     * @param tag 标签。Tag.
     * @return [Unit]
     */
    @DELETE("{slug}/-/packages/{type}/{name}/-/tag/{tag}")
    suspend fun deletePackageTag(@Path("slug") slug: kotlin.String, @Path("type") type: kotlin.String, @Path("name") name: kotlin.String, @Path("tag") tag: kotlin.String)

    /**
     * DELETE {registry}
     * 删除制品库。Delete the registry.
     * 删除指定的制品仓库及其所有制品数据。 Delete the specified artifact registry and all its artifact data. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-delete:rw
     * Responses:
     *  - 200: OK
     *
     * @param registry 制品库路径。Registry path.
     * @param xCnbIdentityTicket 微信身份验证票据，首次请求不传会返回新票据。WeChat auth ticket, will return new ticket if not provided in first request. (optional)
     * @return [Unit]
     */
    @DELETE("{registry}")
    suspend fun deleteRegistry(@Path("registry") registry: kotlin.String, @Header("x-cnb-identity-ticket") xCnbIdentityTicket: kotlin.String? = null)


    /**
    * enum for parameter registryType
    */
    @Serializable
    enum class RegistryTypeGetGroupSubRegistries(val value: kotlin.String) {
        @SerialName(value = "npm") npm("npm"),
        @SerialName(value = "maven") maven("maven"),
        @SerialName(value = "ohpm") ohpm("ohpm")
    }


    /**
    * enum for parameter filterType
    */
    @Serializable
    enum class FilterTypeGetGroupSubRegistries(val value: kotlin.String) {
        @SerialName(value = "private") `private`("private"),
        @SerialName(value = "public") `public`("public")
    }


    /**
    * enum for parameter orderBy
    */
    @Serializable
    enum class OrderByGetGroupSubRegistries(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "name") Name("name")
    }


    /**
    * enum for parameter descendant
    */
    @Serializable
    enum class DescendantGetGroupSubRegistries(val value: kotlin.String) {
        @SerialName(value = "all") all("all"),
        @SerialName(value = "sub") sub("sub"),
        @SerialName(value = "grand") grand("grand")
    }

    /**
     * GET {slug}/-/registries
     * 查询我的制品仓库。List my registries.
     * 查询用户在指定组织下有权限查看的所有制品库。 Query all registries that the user has permission to see under specific organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 组织 slug。Organization slug.
     * @param page 页码。Page number. (optional, default to 1L)
     * @param pageSize 每页数量。Number of items per page. (optional, default to 10L)
     * @param registryType 制品仓库类型。Registry type. (optional)
     * @param filterType 制品仓库可见性类型。Registry visibility type. (optional)
     * @param orderBy 排序类型，默认created_at。Sort order, default created_at. (optional)
     * @param desc 排序顺序。Sort order. (optional, default to true)
     * @param descendant 查询范围。Query scope: all/current org/sub-org registries. (optional)
     * @param search 搜索关键字。Search keyword. (optional)
     * @return [kotlin.collections.List<DtoRegistry4User>]
     */
    @GET("{slug}/-/registries")
    suspend fun getGroupSubRegistries(@Path("slug") slug: kotlin.String, @Query("page") page: kotlin.Long? = 1L, @Query("page_size") pageSize: kotlin.Long? = 10L, @Query("registry_type") registryType: RegistryTypeGetGroupSubRegistries? = null, @Query("filter_type") filterType: FilterTypeGetGroupSubRegistries? = null, @Query("order_by") orderBy: OrderByGetGroupSubRegistries? = null, @Query("desc") desc: kotlin.Boolean? = true, @Query("descendant") descendant: DescendantGetGroupSubRegistries? = null, @Query("search") search: kotlin.String? = null): kotlin.collections.List<DtoRegistry4User>


    /**
    * enum for parameter type
    */
    @Serializable
    enum class TypeGetPackage(val value: kotlin.String) {
        @SerialName(value = "docker") docker("docker"),
        @SerialName(value = "helm") helm("helm"),
        @SerialName(value = "oci") oci("oci"),
        @SerialName(value = "maven") maven("maven"),
        @SerialName(value = "npm") npm("npm"),
        @SerialName(value = "ohpm") ohpm("ohpm"),
        @SerialName(value = "pypi") pypi("pypi"),
        @SerialName(value = "nuget") nuget("nuget"),
        @SerialName(value = "composer") composer("composer"),
        @SerialName(value = "conan") conan("conan"),
        @SerialName(value = "cargo") cargo("cargo")
    }

    /**
     * GET {slug}/-/packages/{type}/{name}
     * 获取指定制品的详细信息。 Get the package detail.
     * 获取指定制品仓库中某个制品的详细信息，包括名称、描述、标签数、下载量等。 Get detailed info of a package in the specified registry, including name, description, tag count, and download count. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-package:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Slug.
     * @param type 制品类型。Type
     * @param name 制品名称。Name
     * @return [DtoPackageDetail]
     */
    @GET("{slug}/-/packages/{type}/{name}")
    suspend fun getPackage(@Path("slug") slug: kotlin.String, @Path("type") type: kotlin.String, @Path("name") name: kotlin.String): DtoPackageDetail


    /**
    * enum for parameter type
    */
    @Serializable
    enum class TypeGetPackageTagDetail(val value: kotlin.String) {
        @SerialName(value = "docker") docker("docker"),
        @SerialName(value = "helm") helm("helm"),
        @SerialName(value = "oci") oci("oci"),
        @SerialName(value = "maven") maven("maven"),
        @SerialName(value = "npm") npm("npm"),
        @SerialName(value = "ohpm") ohpm("ohpm"),
        @SerialName(value = "pypi") pypi("pypi"),
        @SerialName(value = "nuget") nuget("nuget"),
        @SerialName(value = "composer") composer("composer"),
        @SerialName(value = "conan") conan("conan"),
        @SerialName(value = "cargo") cargo("cargo")
    }

    /**
     * GET {slug}/-/packages/{type}/{name}/-/tag/{tag}
     * 获取制品标签详情。Get package tag details.
     * 获取指定制品标签的详细信息，包括大小、架构、推送时间等。 Get detailed info of the specified package tag, including size, architecture, and push time. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-package:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param type 类型。Type.
     * @param name 名称。Name.
     * @param tag 标签。Tag.
     * @param sha256 摘要。Digest. (optional)
     * @param arch 架构，docker制品必需，例: linux/amd64/v3。required for docker artifacts (optional)
     * @return [DtoTagDetail]
     */
    @GET("{slug}/-/packages/{type}/{name}/-/tag/{tag}")
    suspend fun getPackageTagDetail(@Path("slug") slug: kotlin.String, @Path("type") type: kotlin.String, @Path("name") name: kotlin.String, @Path("tag") tag: kotlin.String, @Query("sha256") sha256: kotlin.String? = null, @Query("arch") arch: kotlin.String? = null): DtoTagDetail


    /**
    * enum for parameter type
    */
    @Serializable
    enum class TypeGetPackageTagProvenance(val value: kotlin.String) {
        @SerialName(value = "docker") docker("docker"),
        @SerialName(value = "helm") helm("helm"),
        @SerialName(value = "oci") oci("oci"),
        @SerialName(value = "maven") maven("maven"),
        @SerialName(value = "npm") npm("npm"),
        @SerialName(value = "ohpm") ohpm("ohpm"),
        @SerialName(value = "pypi") pypi("pypi"),
        @SerialName(value = "nuget") nuget("nuget"),
        @SerialName(value = "composer") composer("composer"),
        @SerialName(value = "conan") conan("conan"),
        @SerialName(value = "cargo") cargo("cargo"),
        @SerialName(value = "generic") generic("generic")
    }

    /**
     * GET {slug}/-/packages/{type}/{name}/-/tag/{tag}/provenance
     * 获取制品标签溯源。Get package tag provenance.
     * 获取制品标签的溯源出生证明。 Get the provenance attestation of the package tag. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-package:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param type 类型。Type.
     * @param name 名称。Name.
     * @param tag 标签。Tag.
     * @return [DtoProvenance]
     */
    @GET("{slug}/-/packages/{type}/{name}/-/tag/{tag}/provenance")
    suspend fun getPackageTagProvenance(@Path("slug") slug: kotlin.String, @Path("type") type: kotlin.String, @Path("name") name: kotlin.String, @Path("tag") tag: kotlin.String): DtoProvenance


    /**
    * enum for parameter type
    */
    @Serializable
    enum class TypeListPackageTags(val value: kotlin.String) {
        @SerialName(value = "docker") docker("docker"),
        @SerialName(value = "helm") helm("helm"),
        @SerialName(value = "oci") oci("oci"),
        @SerialName(value = "maven") maven("maven"),
        @SerialName(value = "npm") npm("npm"),
        @SerialName(value = "ohpm") ohpm("ohpm"),
        @SerialName(value = "pypi") pypi("pypi"),
        @SerialName(value = "nuget") nuget("nuget"),
        @SerialName(value = "composer") composer("composer"),
        @SerialName(value = "conan") conan("conan"),
        @SerialName(value = "cargo") cargo("cargo")
    }


    /**
    * enum for parameter ordering
    */
    @Serializable
    enum class OrderingListPackageTags(val value: kotlin.String) {
        @SerialName(value = "pull_count") pull_count("pull_count"),
        @SerialName(value = "last_push_at") last_push_at("last_push_at")
    }

    /**
     * GET {slug}/-/packages/{type}/{name}/-/tags
     * 查询制品标签列表。List package tags.
     * 分页查询指定制品下的所有标签列表，支持按名称搜索和排序。 Paginate all tags of the specified package. Supports searching by name and sorting. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-package:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Slug.
     * @param type 制品类型。Type.
     * @param name 制品名称。Package name.
     * @param page 页码。Pagination page number. (optional, default to 1)
     * @param pageSize 页数。Pagination page size. (optional, default to 10)
     * @param ordering 顺序。Ordering type. (optional)
     * @param tagName 关键字。Key word to search tag name. (optional)
     * @return [PlatformServiceApiInternalModelsArtifactoryDtoTag]
     */
    @GET("{slug}/-/packages/{type}/{name}/-/tags")
    suspend fun listPackageTags(@Path("slug") slug: kotlin.String, @Path("type") type: kotlin.String, @Path("name") name: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("ordering") ordering: OrderingListPackageTags? = null, @Query("tag_name") tagName: kotlin.String? = null): PlatformServiceApiInternalModelsArtifactoryDtoTag


    /**
    * enum for parameter type
    */
    @Serializable
    enum class TypeListPackages(val value: kotlin.String) {
        @SerialName(value = "all") all("all"),
        @SerialName(value = "docker") docker("docker"),
        @SerialName(value = "helm") helm("helm"),
        @SerialName(value = "oci") oci("oci"),
        @SerialName(value = "maven") maven("maven"),
        @SerialName(value = "npm") npm("npm"),
        @SerialName(value = "ohpm") ohpm("ohpm"),
        @SerialName(value = "pypi") pypi("pypi"),
        @SerialName(value = "nuget") nuget("nuget"),
        @SerialName(value = "composer") composer("composer"),
        @SerialName(value = "conan") conan("conan"),
        @SerialName(value = "cargo") cargo("cargo")
    }


    /**
    * enum for parameter ordering
    */
    @Serializable
    enum class OrderingListPackages(val value: kotlin.String) {
        @SerialName(value = "pull_count") pull_count("pull_count"),
        @SerialName(value = "last_push_at") last_push_at("last_push_at"),
        @SerialName(value = "name_ascend") name_ascend("name_ascend"),
        @SerialName(value = "name_descend") name_descend("name_descend")
    }

    /**
     * GET {slug}/-/packages
     * 查询制品列表。 List all packages.
     * 分页查询指定制品仓库下的所有制品镜像列表，支持按类型、名称筛选和排序。 Paginate all packages in the specified registry. Supports filtering by type and name, and sorting. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-package:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *
     * @param slug 资源路径。Slug.
     * @param type 制品类型。Type.
     * @param page 页码。Pagination page number. (optional, default to 1)
     * @param pageSize 页数。Pagination page size. (optional, default to 10)
     * @param ordering 顺序类型。Ordering type. (optional)
     * @param name 关键字。Key word to search package name. (optional)
     * @return [kotlin.collections.List<DtoPackage>]
     */
    @GET("{slug}/-/packages")
    suspend fun listPackages(@Path("slug") slug: kotlin.String, @Query("type") type: TypeListPackages, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("ordering") ordering: OrderingListPackages? = null, @Query("name") name: kotlin.String? = null): kotlin.collections.List<DtoPackage>


    /**
    * enum for parameter type
    */
    @Serializable
    enum class TypeUpdatePackageDescription(val value: kotlin.String) {
        @SerialName(value = "docker") docker("docker"),
        @SerialName(value = "helm") helm("helm"),
        @SerialName(value = "oci") oci("oci"),
        @SerialName(value = "maven") maven("maven"),
        @SerialName(value = "npm") npm("npm"),
        @SerialName(value = "ohpm") ohpm("ohpm"),
        @SerialName(value = "pypi") pypi("pypi"),
        @SerialName(value = "nuget") nuget("nuget"),
        @SerialName(value = "composer") composer("composer"),
        @SerialName(value = "conan") conan("conan"),
        @SerialName(value = "cargo") cargo("cargo")
    }

    /**
     * PUT {slug}/-/packages/{type}/{name}/-/description
     * 更新制品描述。Update the description of the specific package.
     * 编辑指定制品的描述信息。 Edit the description of the specified package. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-package:rw
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *
     * @param slug 资源路径。Slug.
     * @param type 制品类型。Type.
     * @param name 制品名称。Package name.
     * @param request 请求参数。Request body.
     * @return [Unit]
     */
    @PUT("{slug}/-/packages/{type}/{name}/-/description")
    suspend fun updatePackageDescription(@Path("slug") slug: kotlin.String, @Path("type") type: kotlin.String, @Path("name") name: kotlin.String, @Body request: DtoUpdatePackageRequest)

}
