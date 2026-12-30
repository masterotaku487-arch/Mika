package com.wangzan101.mika.settings

import android.content.Context
import com.wangzan101.mika.R
import com.wangzan101.mika.core.cap.roku.RokuDevice
import com.wangzan101.mika.core.cap.roku.RokuPort
import com.wangzan101.mika.i18n.tr

/** 主人确认过的那台 Roku,存在本机。 */
class RokuSettings(context: Context) : RokuPort {
    private val prefs = context.applicationContext.getSharedPreferences("roku", Context.MODE_PRIVATE)

    override fun saved(): RokuDevice? {
        val id = prefs.getString("id", null) ?: return null
        val host = prefs.getString("host", null) ?: return null
        return RokuDevice(
            id = id, host = host, port = prefs.getInt("port", 8060),
            name = prefs.getString("name", "").orEmpty(), model = prefs.getString("model", "").orEmpty(),
            isTv = prefs.getBoolean("tv", false),
        )
    }

    override fun save(device: RokuDevice?) {
        val edit = prefs.edit().clear()
        if (device != null) {
            edit.putString("id", device.id).putString("host", device.host).putInt("port", device.port)
                .putString("name", device.name).putString("model", device.model).putBoolean("tv", device.isTv)
        }
        edit.apply()
    }

    override fun confirmPrompt(device: RokuDevice): String = tr(R.string.roku_confirm, device.name, device.host)

    override val confirmYes: String get() = tr(R.string.roku_confirm_yes)

    override val confirmNo: String get() = tr(R.string.roku_confirm_no)
}
