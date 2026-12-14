package com.moladrive.auto.model

data class MediaChannel(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: Category,
    val streamUrl: String,
    val isVideo: Boolean = false
) {
    enum class Category(val title: String) {
        RADIO("Canli Radyolar"),
        TV("Canli TV & Haber"),
        AMBIENCE("Mola Ambiyans & Somine")
    }
}

object ChannelRepository {
    val channels = listOf(
        MediaChannel(
            id = "radio_trt_fm",
            title = "TRT FM",
            subtitle = "Canli Radyo Yayini",
            category = MediaChannel.Category.RADIO,
            streamUrl = "https://radyotvonline.net",
            isVideo = false
        ),
        MediaChannel(
            id = "radio_power_turk",
            title = "PowerTurk FM",
            subtitle = "Turkce Pop",
            category = MediaChannel.Category.RADIO,
            streamUrl = "https://powerapp.com.tr",
            isVideo = false
        ),
        MediaChannel(
            id = "tv_trt_haber",
            title = "TRT Haber Canli",
            subtitle = "Haber Yayini (HLS)",
            category = MediaChannel.Category.TV,
            streamUrl = "https://trt.com.tr",
            isVideo = true
        ),
        MediaChannel(
            id = "ambience_fireplace",
            title = "Somine & Odun Atesi",
            subtitle = "Dinlenme ve Mola Modu",
            category = MediaChannel.Category.AMBIENCE,
            streamUrl = "https://google.com",
            isVideo = false
        )
    )

    fun findByVoiceQuery(query: String): MediaChannel? {
        val normalized = query.lowercase().trim()
        return channels.firstOrNull {
            it.title.lowercase().contains(normalized) ||
            normalized.contains(it.title.lowercase())
        }
    }
}
