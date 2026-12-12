package com.vasthread.webviewtv.adapter

/**
 * Data-driven adapter replacing simple boilerplate subclasses that only customize
 * URL patterns, CSS selectors, user-agent, or boolean playback flags.
 */
class ConfigurableWebpageAdapter(
    private val name: String,
    private val urlPatterns: List<String>,
    private val customUserAgent: String? = PC_USER_AGENT,
    private val fullscreenElementId: String = "video",
    private val enterFullscreenButtonId: String = "",
    private val qualityItemSelector: String = "",
    private val highestQualityItemSelector: String = "",
    private val playingCheckEnabled: Boolean = true,
    private val disableNativeHlsFlag: Boolean = false,
    private val earlyInjection: Boolean = true,
    private val preInjectJs: String = "",
) : CommonWebpageAdapter() {

    override fun isAdaptedUrl(url: String) = urlPatterns.any { url.contains(it) }

    override fun userAgent(): String? = customUserAgent

    override fun getFullscreenElementId() = fullscreenElementId

    override fun getEnterFullscreenButtonElementId() = enterFullscreenButtonId

    override fun getQualityItemSelector() = qualityItemSelector

    override fun getHighestQualityItemSelector() = highestQualityItemSelector

    override fun isPlayingCheckEnabled() = playingCheckEnabled

    override fun disableNativeHls() = disableNativeHlsFlag

    override fun supportsEarlyInjection() = earlyInjection

    override fun javascript(): String {
        val base = super.javascript()
        return if (preInjectJs.isBlank()) base else "$preInjectJs\n$base"
    }

    override fun toString(): String = "ConfigurableWebpageAdapter($name)"
}
