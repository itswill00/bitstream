package com.bitstream.app.engine

import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.TvType

/**
 * NSFW policy mirroring CloudStream: adult providers and results are hidden
 * unless the user turns the switch on, and the switch is pushed into
 * `MainAPI.settingsForProvider.enableAdult` so extensions respect it too.
 */
fun MainAPI.isNsfwProvider(): Boolean = supportedTypes.contains(TvType.NSFW)

fun isNsfwType(type: String?): Boolean = type.equals("NSFW", ignoreCase = true)

fun isNsfwTypeList(types: List<String>?): Boolean = types?.any { isNsfwType(it) } == true

fun nsfwContentAllowed(): Boolean = MainAPI.settingsForProvider.enableAdult

/** True when an API name belongs to an adult-only provider. */
fun isNsfwApiName(apiName: String?): Boolean {
    if (apiName.isNullOrBlank()) return false
    return APIHolder.apis.firstOrNull { it.name == apiName }?.isNsfwProvider() == true
}

/**
 * Whether a result, history entry or saved title is adult content. [flagged]
 * carries the NSFW mark persisted when the entry was created, since a mixed
 * provider's watch history does not keep the content type separately.
 */
fun isNsfwContent(
    apiName: String?,
    type: String?,
    flagged: Boolean = false
): Boolean = flagged || isNsfwType(type) || isNsfwApiName(apiName)

/** Filters a mixed list down to safe entries while NSFW is off. */
fun nsfwContentVisible(apiName: String?, type: String?, flagged: Boolean = false): Boolean =
    nsfwContentAllowed() || !isNsfwContent(apiName, type, flagged)
