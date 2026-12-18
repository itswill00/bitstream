package com.bitstream.app.engine

import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.TvType

/**
 * NSFW policy mirroring CloudStream: adult providers and results are hidden
 * unless the user turns the switch on, and the switch is pushed into
 * `MainAPI.settingsForProvider.enableAdult` so extensions respect it too.
 */
fun MainAPI.isNsfwProvider(): Boolean = supportedTypes.contains(TvType.NSFW)

fun isNsfwType(type: String?): Boolean = type.equals("NSFW", ignoreCase = true)

fun nsfwContentAllowed(): Boolean = MainAPI.settingsForProvider.enableAdult
