package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiBranchProtection
import dev.h1s97x.cnbpocket.api.generated.models.ApiPipelineSettings
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullRequestSettings
import dev.h1s97x.cnbpocket.api.generated.models.ApiPushLimitSettings
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError

interface GitSettingsApi {
    /**
     * DELETE {repo}/-/settings/branch-protections/{id}
     * 删除保护分支规则。Delete branch protection rule.
     * 删除指定的保护分支规则。需要仓库 Master 权限。删除后该规则匹配的分支将不再受到保护。 Delete a branch protection rule. Requires Master permission. Branches matching the rule will no longer be protected after deletion. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param id 保护分支规则唯一标识符。Branch protection rule unique identifier.
     * @return [Unit]
     */
    @DELETE("{repo}/-/settings/branch-protections/{id}")
    suspend fun deleteBranchProtection(@Path("repo", encoded = true) repo: kotlin.String, @Path("id") id: kotlin.String)

    /**
     * GET {repo}/-/settings/branch-protections/{id}
     * 获取保护分支规则。Get branch protection rule.
     * 根据规则 ID 获取指定保护分支规则的详细配置，包括匹配模式、合并要求、推送管控、状态检查要求等。 Get detailed configuration of a specified branch protection rule by rule ID. Includes match pattern, merge requirements, push restrictions, and status check requirements. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param id 保护分支规则唯一标识符。Branch protection rule unique identifier.
     * @return [ApiBranchProtection]
     */
    @GET("{repo}/-/settings/branch-protections/{id}")
    suspend fun getBranchProtection(@Path("repo", encoded = true) repo: kotlin.String, @Path("id") id: kotlin.String): ApiBranchProtection

    /**
     * GET {repo}/-/settings/cloud-native-build
     * 查询云原生构建设置。Get cloud native build settings.
     * 查询指定仓库的云原生构建（Pipeline）配置信息。 Query the cloud native build (Pipeline) configuration of the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @return [ApiPipelineSettings]
     */
    @GET("{repo}/-/settings/cloud-native-build")
    suspend fun getPipelineSettings(@Path("repo", encoded = true) repo: kotlin.String): ApiPipelineSettings

    /**
     * GET {repo}/-/settings/pull-request
     * 查询合并请求设置。Get pull request settings.
     * 查询指定仓库的合并请求配置，包括合并方式、是否允许压缩合并、是否要求线性历史等设置。 Get the merge request configuration of the specified repository, including merge methods, squash merge allowed, linear history required, etc. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @return [ApiPullRequestSettings]
     */
    @GET("{repo}/-/settings/pull-request")
    suspend fun getPullRequestSettings(@Path("repo", encoded = true) repo: kotlin.String): ApiPullRequestSettings

    /**
     * GET {repo}/-/settings/push-limit
     * 查询推送管控设置。Get push control settings.
     * 查询指定仓库的推送管控配置，包括文件大小限制、提交大小限制等推送约束条件。 Get the push control configuration of the specified repository, including file size limit, commit size limit, and other push constraints. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @return [ApiPushLimitSettings]
     */
    @GET("{repo}/-/settings/push-limit")
    suspend fun getPushLimitSettings(@Path("repo", encoded = true) repo: kotlin.String): ApiPushLimitSettings

    /**
     * GET {repo}/-/settings/branch-protections
     * 查询保护分支规则列表。List branch protection rules.
     * 查询指定仓库中配置的所有保护分支规则列表。返回每条规则的匹配模式、合并要求、推送管控等信息。 List all configured branch protection rules in the specified repository. Returns the match pattern, merge requirements, push restrictions, etc. for each rule. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @return [kotlin.collections.List<ApiBranchProtection>]
     */
    @GET("{repo}/-/settings/branch-protections")
    suspend fun listBranchProtections(@Path("repo", encoded = true) repo: kotlin.String): kotlin.collections.List<ApiBranchProtection>

    /**
     * PATCH {repo}/-/settings/branch-protections/{id}
     * 更新保护分支规则。Update branch protection rule.
     * 更新指定的保护分支规则配置。需要仓库 Master 权限。支持修改匹配模式、合并要求、推送管控等所有规则字段。 Update the configuration of a branch protection rule. Requires Master permission. Supports modifying all rule fields including match pattern, merge requirements, and push restrictions. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param id 保护分支规则唯一标识符。Branch protection rule unique identifier.
     * @param branchProtectionForm 分支保护表单。Branch Protection Form.
     * @return [Unit]
     */
    @PATCH("{repo}/-/settings/branch-protections/{id}")
    suspend fun patchBranchProtection(@Path("repo", encoded = true) repo: kotlin.String, @Path("id") id: kotlin.String, @Body branchProtectionForm: ApiBranchProtection)

    /**
     * POST {repo}/-/settings/branch-protections
     * 创建保护分支规则。Create branch protection rule.
     * 为指定仓库创建保护分支规则。每个仓库最多支持 10 条保护分支规则。需要仓库 Master 权限。创建成功后返回 201 状态码。 Create a branch protection rule for the specified repository. Maximum 10 rules per repository. Requires Master permission. Returns 201 on success. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param branchProtectionForm 分支保护表单。Branch Protection Form.
     * @return [Unit]
     */
    @POST("{repo}/-/settings/branch-protections")
    suspend fun postBranchProtection(@Path("repo", encoded = true) repo: kotlin.String, @Body branchProtectionForm: ApiBranchProtection)

    /**
     * PUT {repo}/-/settings/cloud-native-build
     * 更新云原生构建设置。Update cloud native build settings.
     * 更新指定仓库的云原生构建（Pipeline）配置信息。 Update the cloud native build (Pipeline) configuration of the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param pipelineForm 云原生构建表单。Cloud Native Build Form.
     * @return [Unit]
     */
    @PUT("{repo}/-/settings/cloud-native-build")
    suspend fun putPipelineSettings(@Path("repo", encoded = true) repo: kotlin.String, @Body pipelineForm: ApiPipelineSettings)

    /**
     * PUT {repo}/-/settings/pull-request
     * 更新合并请求设置。Update pull request settings.
     * 更新指定仓库的合并请求配置。支持设置允许的合并方式、是否要求线性历史、是否自动删除源分支等。 Update the merge request configuration of the specified repository. Supports setting allowed merge methods, requiring linear history, auto-deleting source branches, etc. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param pullRequestForm 合并请求表单。Pull Request Form.
     * @return [Unit]
     */
    @PUT("{repo}/-/settings/pull-request")
    suspend fun putPullRequestSettings(@Path("repo", encoded = true) repo: kotlin.String, @Body pullRequestForm: ApiPullRequestSettings)

    /**
     * PUT {repo}/-/settings/push-limit
     * 设置推送管控。Set push control.
     * 设置指定仓库的推送管控配置，可约束单文件大小、单次推送总大小等限制条件，控制仓库的推送行为。 Set the push control configuration of the specified repository. Configurable constraints include single file size limit, total push size limit, etc., to control repository push behavior. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param pushLimitForm 推送管控表单。Push Control Form.
     * @return [Unit]
     */
    @PUT("{repo}/-/settings/push-limit")
    suspend fun putPushLimitSettings(@Path("repo", encoded = true) repo: kotlin.String, @Body pushLimitForm: ApiPushLimitSettings)

}
