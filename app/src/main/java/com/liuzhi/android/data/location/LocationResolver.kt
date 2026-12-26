package com.liuzhi.android.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat

/**
 * 只用系统 LocationManager 取"最后一次已知位置"，不引入 Google Play 服务，
 * 也不主动发起持续定位：天气页只需要城市级精度，省电且不会因定位未回传而卡住。
 * 权限未授予时立即返回 null，由 CoordinatePolicy 退回地块坐标。
 */
class LocationResolver(private val context: Context) {

    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    fun lastKnown(): GeoPoint? {
        if (!hasPermission()) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null

        val best = runCatching {
            manager.getProviders(true)
                .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
                // 取最新的一次；全是旧缓存也没关系，天气接口本身有 stale 标记
                .maxByOrNull { it.time }
        }.getOrNull() ?: return null

        if (!best.hasAccuracy() && best.latitude == 0.0 && best.longitude == 0.0) return null
        return GeoPoint(best.latitude, best.longitude, GeoPoint.Source.GPS)
    }
}
