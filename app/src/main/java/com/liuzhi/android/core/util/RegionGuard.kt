package com.liuzhi.android.core.util

/**
 * 会理服务范围判定：与服务端 services/region-scope.js 口径一致——
 * 有经纬度按坐标落在会理市域范围内判断，没有坐标再看 region 文本。
 * 仅用于客户端兜底展示：服务端已返回 evaluationMode 时以服务端为准。
 */
object RegionGuard {

    private const val MIN_LAT = 25.5
    private const val MAX_LAT = 27.5
    private const val MIN_LNG = 100.8
    private const val MAX_LNG = 103.2

    fun isInHuili(region: String?, lat: String?, lng: String?): Boolean {
        val latitude = lat?.toDoubleOrNull()
        val longitude = lng?.toDoubleOrNull()
        if (latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0) {
            return latitude in MIN_LAT..MAX_LAT && longitude in MIN_LNG..MAX_LNG
        }
        return region?.contains("会理") == true
    }
}
