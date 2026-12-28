package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoRepoVolume
import dev.h1s97x.cnbpocket.api.generated.models.DtoSpecialAmount
import dev.h1s97x.cnbpocket.api.generated.models.DtoVolumeQuotaResp
import dev.h1s97x.cnbpocket.api.generated.models.DtoVolumeUsedResp
import dev.h1s97x.cnbpocket.api.generated.models.ErrorswebError

interface ChargeApi {
    /**
     * GET {slug}/-/charge/quota
     * 获取组织月度额度。Get organization monthly quotas.
     * 查询组织各资源类型的当月额度，包含总额度和免费额度。 Returns the current month quota for each resource type of the organization, including total quota and free quota. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:r
     * Responses:
     *  - 200: OK
     *  - 500: 服务器内部错误。Internal server error.
     *
     * @param slug 组织路径。Group slug.
     * @return [DtoVolumeQuotaResp]
     */
    @GET("{slug}/-/charge/quota")
    suspend fun getQuota(@Path("slug") slug: kotlin.String): DtoVolumeQuotaResp


    /**
    * enum for parameter type
    */
    @Serializable
    enum class TypeGetReposVolume(val value: kotlin.String) {
        @SerialName(value = "charge_type_git") charge_type_git("charge_type_git"),
        @SerialName(value = "charge_type_object") charge_type_object("charge_type_object"),
        @SerialName(value = "charge_type_ci") charge_type_ci("charge_type_ci"),
        @SerialName(value = "charge_type_dev") charge_type_dev("charge_type_dev"),
        @SerialName(value = "charge_type_ci_gpu") charge_type_ci_gpu("charge_type_ci_gpu"),
        @SerialName(value = "charge_type_dev_gpu") charge_type_dev_gpu("charge_type_dev_gpu"),
        @SerialName(value = "charge_type_credit") charge_type_credit("charge_type_credit"),
        @SerialName(value = "charge_type_token") charge_type_token("charge_type_token")
    }

    /**
     * GET {slug}/-/charge/repos-volume
     * 获取组织仓库用量。Get organization repository usage.
     * 分页获取组织仓库/制品库用量，需根组织负责人权限。 Paginate organization repository/artifact repository usage. Requires root organization owner permission. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 组织。Group.
     * @param type 资源类型. Resource type.
     * @param page 页码. Page number. (optional, default to 1)
     * @param pageSize 每页数量. Number of items per page. (optional, default to 10)
     * @return [kotlin.collections.List<DtoRepoVolume>]
     */
    @GET("{slug}/-/charge/repos-volume")
    suspend fun getReposVolume(@Path("slug") slug: kotlin.String, @Query("type") type: TypeGetReposVolume, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<DtoRepoVolume>

    /**
     * GET {slug}/-/charge/special-amount
     * 查看特权额度。View privilege quotas.
     * 查看根组织的特权额度，需根组织的 master 以上权限。 View privilege quotas of the root organization. Requires master or above permission. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 组织路径。Group slug.
     * @return [DtoSpecialAmount]
     */
    @GET("{slug}/-/charge/special-amount")
    suspend fun getSpecialAmount(@Path("slug") slug: kotlin.String): DtoSpecialAmount

    /**
     * GET {slug}/-/charge/volume
     * 获取组织资源用量。Get organization resource usage.
     * 查询根组织当月的各资源类型用量汇总，可指定月份查询历史用量。 Query the monthly resource usage summary of the root organization by resource type. Supports querying historical usage by month. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 组织。Group.
     * @param month 月份，默认是当前月份. Month, defaults to current month. (optional)
     * @return [DtoVolumeUsedResp]
     */
    @GET("{slug}/-/charge/volume")
    suspend fun getVolume(@Path("slug") slug: kotlin.String, @Query("month") month: kotlin.String? = null): DtoVolumeUsedResp

}
