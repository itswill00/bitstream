package com.lagradost.cloudstream3

import android.content.Context
import android.content.SharedPreferences

/**
 * Host-compatibility shim for extensions that persist key/value data via
 * `CloudStreamApp`. Backed by SharedPreferences.
 */
class CloudStreamApp {
    companion object {
        @Volatile
        var context: Context? = null
            private set

        fun init(ctx: Context) {
            context = ctx.applicationContext
        }

        private fun prefs(folder: String): SharedPreferences? =
            context?.getSharedPreferences("bitstream_$folder", Context.MODE_PRIVATE)

        fun <T> setKey(folder: String, path: String, value: T) {
            prefs(folder)?.edit()?.putString(path, value?.toString())?.apply()
        }

        fun <T> setKey(path: String, value: T) = setKey("default", path, value)

        fun removeKey(path: String) {
            prefs("default")?.edit()?.remove(path)?.apply()
        }

        @Suppress("UNCHECKED_CAST")
        fun <T : Any> getKey(path: String, valueType: Class<T>): T? {
            return prefs("default")?.getString(path, null) as T?
        }
    }
}