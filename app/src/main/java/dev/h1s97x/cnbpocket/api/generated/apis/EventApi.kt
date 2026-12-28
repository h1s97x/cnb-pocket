package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


interface EventApi {
    /**
     * GET events/{repo}/-/{date}
     * 获取仓库动态内容。Get repository events content.
     * 获取指定仓库在特定日期的动态内容预签名 URL 并重定向。 Get the pre-signed URL for the specified repository&#39;s events on a specific date and redirect to it.
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param date 动态日期,格式yy-mm-dd-h或yy-mm-dd. Activity date, format: yy-mm-dd-h or yy-mm-dd, e.g. 2025-09-11-5.
     * @return [Unit]
     */
    @GET("events/{repo}/-/{date}")
    suspend fun getEvents(@Path("repo", encoded = true) repo: kotlin.String, @Path("date") date: kotlin.String)

}
