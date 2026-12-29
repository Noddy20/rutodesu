package com.arupakaman.rutodesu.root

import android.content.Context
import android.os.Build
import com.arupakaman.rutodesu.R

/** The free app's list: the outcome of every check. Pro and F-Droid add paths, app names and device details. */
fun reportRows(context: Context, report: RootReport): List<InfoRow> = with(context) {
    fun foundOrNot(signal: RootSignal) =
        getString(if (signal in report.signals) R.string.msg_found else R.string.msg_not_found)
    listOf(
        deviceRow(this),
        getString(R.string.title_android_version) to "Android ${Build.VERSION.RELEASE}",
        getString(R.string.title_su) to foundOrNot(RootSignal.SU_BINARY),
        getString(R.string.title_magisk) to foundOrNot(RootSignal.MAGISK_BINARY),
        getString(R.string.title_kernelsu) to installedOrNot(report.hasKernelSu),
        getString(R.string.title_apatch) to installedOrNot(report.hasAPatch),
        getString(R.string.title_root_management_apps) to foundOrNot(RootSignal.ROOT_MANAGER_APP),
        getString(R.string.title_test_keys) to foundOrNot(RootSignal.TEST_KEYS),
        getString(R.string.title_read_write_path) to foundOrNot(RootSignal.WRITABLE_SYSTEM_PATH),
        getString(R.string.title_dangerous_props) to foundOrNot(RootSignal.DANGEROUS_PROPERTY),
        getString(R.string.title_busybox) to installedOrNot(report.busyBoxPath != null),
        getString(R.string.title_xposed) to installedOrNot(report.isXposedInstalled)
    )
}
