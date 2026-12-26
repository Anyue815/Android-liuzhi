package com.liuzhi.android.data.repo

import android.content.Context
import com.liuzhi.android.core.net.ApiCall
import com.liuzhi.android.core.net.ApiClient
import com.liuzhi.android.data.dto.HarvestRequest
import com.liuzhi.android.data.dto.HarvestResultDto
import com.liuzhi.android.data.dto.RecommendFeedbackRequest
import com.liuzhi.android.data.dto.RecommendationDto
import com.liuzhi.android.data.dto.RecommendationRequest

class RecommendRepo(context: Context) {

    private val api = ApiClient(context).api()

    suspend fun recommend(request: RecommendationRequest): RecommendationDto =
        ApiCall.run { api.recommendations(request) }

    suspend fun feedback(batchId: String, adopted: Boolean, reasonCode: String?, plotId: Long) {
        ApiCall.run {
            api.recommendFeedback(
                RecommendFeedbackRequest(
                    batchId = batchId,
                    adopted = if (adopted) 1 else 0,
                    reasonCode = reasonCode,
                    plotId = plotId
                )
            )
        }
    }

    suspend fun harvest(request: HarvestRequest): HarvestResultDto =
        ApiCall.run { api.harvestFeedback(request) }
}
