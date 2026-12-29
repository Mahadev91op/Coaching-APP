package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

data class InstalledUpiApp(
    val id: String,
    val label: String,
    val packageName: String?,
    val isInstalled: Boolean,
)

private val KNOWN_UPI_APPS = listOf(
    Triple("phonepe", "PhonePe", "com.phonepe.app"),
    Triple("gpay", "Google Pay", "com.google.android.apps.nbu.paisa.user"),
    Triple("paytm", "Paytm", "net.one97.paytm"),
    Triple("bhim", "BHIM", "in.org.npci.upiapp"),
    Triple("amazon", "Amazon Pay", "in.amazon.mShop.android.shopping"),
    Triple("cred", "CRED", "com.dreamplug.androidapp"),
    Triple("navi", "Navi", "com.naviapp"),
)

fun discoverInstalledUpiApps(context: Context): List<InstalledUpiApp> {
    val pm = context.packageManager
    val resolvedPackages = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        activities.mapNotNull { it.activityInfo?.packageName }.toSet()
    }.getOrDefault(emptySet())

    return KNOWN_UPI_APPS.map { (id, label, pkg) ->
        val installed = pkg in resolvedPackages || runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            true
        }.getOrDefault(false)
        InstalledUpiApp(
            id = id,
            label = label,
            packageName = pkg,
            isInstalled = installed,
        )
    }
}
