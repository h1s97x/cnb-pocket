package dev.h1s97x.cnbpocket.core.net

import dev.h1s97x.cnbpocket.core.net.api.BuildApi
import dev.h1s97x.cnbpocket.core.net.api.EventApi
import dev.h1s97x.cnbpocket.core.net.api.GitApi
import dev.h1s97x.cnbpocket.core.net.api.IssueApi
import dev.h1s97x.cnbpocket.core.net.api.PullApi
import dev.h1s97x.cnbpocket.core.net.api.RankApi
import dev.h1s97x.cnbpocket.core.net.api.ReleaseApi
import dev.h1s97x.cnbpocket.core.net.api.RepoApi
import dev.h1s97x.cnbpocket.core.net.api.UserApi

interface CnbApi : UserApi, RankApi, RepoApi, IssueApi, PullApi, GitApi, BuildApi, ReleaseApi, EventApi
