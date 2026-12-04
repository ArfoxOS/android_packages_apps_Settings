/*
 * Copyright (C) 2026 The ArfoxOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.spa.app.appinfo

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.android.settings.R
import com.android.settingslib.spa.widget.preference.Preference
import com.android.settingslib.spa.widget.preference.PreferenceModel

/** Bridge row: all feature UI lives in the ArfoxParts APK. */
@Composable
fun ArfoxPartsAppInfoPreference(packageName: String) {
    val context = LocalContext.current
    val title = stringResource(R.string.imitationhook_title)
    val summary = stringResource(R.string.imitationhook_summary)
    Preference(object : PreferenceModel {
        override val title = title
        override val summary = { summary }
        override val onClick = {
            val intent = Intent("com.arfox.parts.IMITATION_HOOK")
                .setPackage("com.arfox.parts")
                .putExtra("com.arfox.parts.extra.PACKAGE_NAME", packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    })
}
