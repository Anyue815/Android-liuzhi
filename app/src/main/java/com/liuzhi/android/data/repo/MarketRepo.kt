package com.liuzhi.android.data.repo

import android.content.Context
import com.liuzhi.android.core.net.ApiCall
import com.liuzhi.android.core.net.ApiClient
import com.liuzhi.android.data.dto.MarketDto
import com.liuzhi.android.data.dto.QuotesDto
import com.liuzhi.android.data.dto.VarietyOptionsDto

class MarketRepo(context: Context) {

    private val api = ApiClient(context).api()

    suspend fun varietyOptions(): VarietyOptionsDto = ApiCall.run { api.varietyOptions() }

    suspend fun market(
        cropName: String,
        varietyName: String,
        region: String,
        startYear: Int,
        endYear: Int
    ): MarketDto = ApiCall.run { api.marketData(cropName, varietyName, region, startYear, endYear) }

    suspend fun quotes(region: String, variety: String?): QuotesDto =
        ApiCall.run { api.quotes(region, variety, 20) }
}
