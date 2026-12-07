package com.android.settings.deviceinfo.firmwareversion

import android.content.Context
import android.os.SystemProperties
import com.android.settings.R
import com.android.settings.core.BasePreferenceController

class P404DisplayVersionPreferenceController(
    context: Context,
    preferenceKey: String
) : BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE_UNSEARCHABLE

    override fun getSummary(): CharSequence =
        SystemProperties.get(
            P404_DISPLAY_VERSION_PROP,
            mContext.getString(R.string.device_info_default)
        )

    companion object {
        private const val P404_DISPLAY_VERSION_PROP = "ro.p404.display.version"
    }
}
