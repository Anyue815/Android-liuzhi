package com.liuzhi.android.data.repo

import android.content.Context
import com.liuzhi.android.core.net.ApiCall
import com.liuzhi.android.core.net.ApiClient
import com.liuzhi.android.data.dto.GraftCandidatesDto
import com.liuzhi.android.data.dto.GraftRequest
import com.liuzhi.android.data.dto.GraftResultDto
import com.liuzhi.android.data.dto.PestRiskDto
import com.liuzhi.android.data.dto.ReferenceCaseWrapperDto

class GraftRepo(context: Context) {

    private val api = ApiClient(context).api()

    suspend fun candidates(): GraftCandidatesDto = ApiCall.run { api.graftingCandidates() }

    suspend fun evaluate(plotId: Long, cropName: String, experienceLevel: String): GraftResultDto =
        ApiCall.run { api.graftingEvaluate(GraftRequest(plotId, cropName, experienceLevel)) }

    suspend fun pestRisk(): PestRiskDto =
        ApiCall.run { api.pestRisk(emptyMap<String, Any?>()) }

    suspend fun referenceCases(model: String): ReferenceCaseWrapperDto =
        ApiCall.run { api.referenceCases(model) }
}
