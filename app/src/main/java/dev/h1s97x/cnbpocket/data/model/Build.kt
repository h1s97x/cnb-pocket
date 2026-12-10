package dev.h1s97x.cnbpocket.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BuildLogsResult(
    @SerialName("data") val data: List<BuildRecord> = emptyList(),
)

@Serializable
data class BuildRecord(
    @SerialName("sn") val sn: String,
    @SerialName("title") val title: String = "",
    @SerialName("status") val status: String,
    @SerialName("event") val event: String? = null,
    @SerialName("createTime") val createTime: String? = null,
    @SerialName("duration") val duration: Long = 0,
    @SerialName("sourceRef") val sourceRef: String? = null,
    @SerialName("targetRef") val targetRef: String? = null,
    @SerialName("sha") val sha: String? = null,
    @SerialName("userName") val userName: String? = null,
    @SerialName("nickName") val nickName: String? = null,
    @SerialName("commitTitle") val commitTitle: String? = null,
    @SerialName("buildLogUrl") val buildLogUrl: String? = null,
    @SerialName("eventUrl") val eventUrl: String? = null,
    @SerialName("sourceSlug") val sourceSlug: String? = null,
    @SerialName("pipelineTotalCount") val pipelineTotalCount: Int = 0,
    @SerialName("pipelineSuccessCount") val pipelineSuccessCount: Int = 0,
    @SerialName("pipelineFailCount") val pipelineFailCount: Int = 0,
)

@Serializable
data class BuildStatusResult(
    @SerialName("status") val status: String,
    @SerialName("pipelinesStatus") val pipelinesStatus: Map<String, PipelineStatus> = emptyMap(),
)

@Serializable
data class PipelineStatus(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("status") val status: String,
    @SerialName("duration") val duration: Long = 0,
    @SerialName("stages") val stages: List<Stage> = emptyList(),
)

@Serializable
data class Stage(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("status") val status: String,
    @SerialName("duration") val duration: Long = 0,
)

@Serializable
data class BuildStageResult(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("status") val status: String,
    @SerialName("duration") val duration: Long = 0,
    @SerialName("content") val content: List<String> = emptyList(),
    @SerialName("error") val error: String? = null,
    @SerialName("startTime") val startTime: Long = 0,
    @SerialName("endTime") val endTime: Long = 0,
)
