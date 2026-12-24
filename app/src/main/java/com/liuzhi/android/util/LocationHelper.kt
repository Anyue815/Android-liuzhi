package com.liuzhi.android.util

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.HandlerThread
import android.os.Looper
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.liuzhi.android.ui.common.CommonUi

/**
 * 定位与权限工具（成员2 维护，供地块、首页、登录共用）。
 *
 * 对齐小程序 pages/plot/index.js 的 useGps：
 * - 权限被拒时引导开启或降级为手动输地址，不崩溃、不静默失败；
 * - 拿到坐标后由调用方格式化提示，region 仍需资料或手动地址提供。
 *
 * TODO(m1): AndroidManifest.xml 公共权限由成员1 维护，合流时需确认已声明
 *   ACCESS_FINE_LOCATION 与 ACCESS_COARSE_LOCATION；未声明时本工具直接走降级分支。
 */
object LocationHelper {

    const val REQUEST_LOCATION = 2102

    private val REQUIRED = arrayOf(
        android.Manifest.permission.ACCESS_FINE_LOCATION,
        android.Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun hasPermission(context: Context): Boolean =
        REQUIRED.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    /** 返回 true 表示已发起系统权限申请，结果在 Activity.onRequestPermissionsResult 中回调。 */
    fun requestPermission(activity: Activity): Boolean {
        if (hasPermission(activity)) return false
        ActivityCompat.requestPermissions(activity, REQUIRED, REQUEST_LOCATION)
        return true
    }

    /** 在 Activity.onRequestPermissionsResult 中调用，按结果走定位或降级手选。 */
    fun handlePermissionResult(
        requestCode: Int,
        grantResults: IntArray,
        onGranted: () -> Unit,
        onDenied: () -> Unit
    ): Boolean {
        if (requestCode != REQUEST_LOCATION) return false
        val granted = grantResults.any { it == PackageManager.PERMISSION_GRANTED }
        if (granted) onGranted() else onDenied()
        return true
    }

    fun deniedDialog(activity: Activity, onManualInput: () -> Unit) {
        CommonUi.showConfirm(
            activity,
            title = "需要位置权限",
            message = "开启「位置信息」权限后才能用当前 GPS 定位，也可以手动输入地址。",
            confirmText = "手动输地址",
            danger = false,
            onConfirm = onManualInput
        )
    }

    /** 单次获取当前位置；无权限或失败时回调 null，由调用方降级为手选。 */
    fun currentLocation(context: Context, onResult: (Location?) -> Unit) {
        if (!hasPermission(context)) {
            onResult(null)
            return
        }
        val manager = ContextCompat.getSystemService(context, LocationManager::class.java)
        if (manager == null) {
            onResult(null)
            return
        }
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) {
            onResult(null)
            return
        }
        val last = providers.firstNotNullOfOrNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
        if (last != null) {
            onResult(last)
            return
        }
        val thread = HandlerThread("liuzhi-location").apply { start() }
        var delivered = false
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (delivered) return
                delivered = true
                manager.removeUpdates(this)
                thread.quitSafely()
                onResult(location)
            }

            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        try {
            providers.forEach { provider ->
                manager.requestLocationUpdates(provider, 0L, 0f, listener, thread.looper)
            }
            android.os.Handler(Looper.getMainLooper()).postDelayed({
                if (!delivered) {
                    delivered = true
                    manager.removeUpdates(listener)
                    thread.quitSafely()
                    onResult(null)
                }
            }, 8000L)
        } catch (e: SecurityException) {
            delivered = true
            thread.quitSafely()
            onResult(null)
        }
    }
}
