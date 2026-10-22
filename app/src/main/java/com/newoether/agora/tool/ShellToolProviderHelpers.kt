package com.newoether.agora.tool

import com.newoether.agora.data.ShellDeviceConfig
import com.newoether.agora.viewmodel.GenerationContext

/**
 * File-private helpers for [ShellToolProvider], kept as top-level same-package functions so the
 * main provider file stays within the enforced source-size limit. These are pure functions that
 * do not touch provider instance state; behavior is identical to the former private members.
 */

internal fun shellTargetsSharedStorage(path: String): Boolean {
    val normalized = path.trim().replace('\\', '/').replace(Regex("/+"), "/")
    return normalized == "/mnt/shared" || normalized.startsWith("/mnt/shared/")
}

/**
 * Explains an inaccessible local path in terms of Android's storage rules so the model can
 * recover instead of retrying blindly. Only meaningful for the local sandbox backend
 * (device == null); remote servers have their own permissions.
 */
internal fun shellStorageHint(device: ShellDeviceConfig?, path: String): String {
    if (device != null) return ""
    val normalized = path.trim().replace('\\', '/').replace(Regex("/+"), "/")
    return when {
        shellTargetsSharedStorage(normalized) ->
            " — /mnt/shared maps the device's shared storage; if access fails, the sandbox" +
                " may not have shared storage mounted (enable it in Agora's sandbox settings)" +
                " or Android denies the app All-Files access."
        normalized.startsWith("/sdcard") || normalized.startsWith("/storage/emulated") ->
            " — Android scoped storage blocks direct /sdcard access on Android 10+;" +
                " use /mnt/shared instead."
        else -> ""
    }
}

internal fun shellIsAmbiguousServer(serverName: String, ctx: GenerationContext): Boolean =
    serverName.isNotBlank() &&
        ctx.shellDevices.count { it.name.equals(serverName, ignoreCase = true) } > 1
