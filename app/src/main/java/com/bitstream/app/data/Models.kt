package com.bitstream.app.data

data class Episode(
    val number: Int,
    val name: String,
    val duration: String
)

data class Title(
    val id: String,
    val name: String,
    val year: String = "2026",
    val rating: String = "8.5",
    val runtime: String = "1j 48m",
    val kind: String = "Film",
    val synopsis: String,
    val genres: List<String> = emptyList(),
    val episodes: List<Episode> = emptyList(),
    val providers: List<String> = listOf("StreamPlay", "CineStream", "MegaProvider")
)

object SampleData {

    private val ep = { prefix: String, count: Int ->
        (1..count).map {
            Episode(
                number = it,
                name = "$prefix $it",
                duration = "${(38..52).random()} menit"
            )
        }
    }

    val continueWatching = listOf(
        Title("midnight-signal", "Midnight Signal", kind = "Series", synopsis = "Seorang operator radio malam menangkap sinyal yang seharusnya tidak ada.", episodes = ep("Sinyal", 8)),
        Title("neon-harbor", "Neon Harbor", synopsis = "Di pelabuhan futuristik, satu kurir membawa rahasia yang bisa menggulingkan kota."),
        Title("last-broadcast", "The Last Broadcast", kind = "Series", synopsis = "Siaran terakhir sebelum dunia kehilangan jaringan.", episodes = ep("Bab", 10)),
        Title("paper-satellites", "Paper Satellites", synopsis = "Dua sahabat membangun satelit dari kertas.")
    )

    val popular = listOf(
        Title("static-bloom", "Static Bloom", rating = "8.7", synopsis = "Sebuah virus membawa keindahan yang aneh ke kota yang senyap."),
        Title("glass-horizon", "Glass Horizon", rating = "9.1", synopsis = "Perjalanan ke tepi dunia yang tak pernah dilihat siapa pun."),
        Title("vector-dawn", "Vector Dawn", rating = "8.2", synopsis = "Fajar baru bagi peradaban mesin."),
        Title("chrome-garden", "Chrome Garden", rating = "7.9", synopsis = "Taman yang tumbuh di atas sirkuit mati."),
        Title("lumen-drift", "Lumen Drift", rating = "8.9", synopsis = "Balapan melintasi cahaya di jalanan tanpa ujung.")
    )

    val newlyAdded = listOf(
        Title("quiet-protocol", "Quiet Protocol", kind = "Series", synopsis = "Protokol rahasia yang menjaga perdamaian mulai retak.", episodes = ep("Eps", 10)),
        Title("blue-frequency", "Blue Frequency", runtime = "1j 52m", synopsis = "Frekuensi biru yang mengubah cara orang mendengar."),
        Title("echo-chamber", "Echo Chamber", kind = "Series", synopsis = "Ruang gema tempat semua rahasia kembali.", episodes = ep("Eps", 12)),
        Title("north-grid", "North Grid", runtime = "1j 40m", synopsis = "Jaringan utara yang menyimpan masa depan.")
    )

    val anime = listOf(
        Title("sky-folders", "Sky Folders", kind = "Anime", synopsis = "Pelajar yang melipat langit."),
        Title("zero-latency", "Zero Latency", kind = "Anime", synopsis = "Duel di ruang tanpa waktu."),
        Title("plastic-bloom", "Plastic Bloom", kind = "Anime", synopsis = "Bunga yang tumbuh dari data."),
        Title("moon-relay", "Moon Relay", kind = "Anime", synopsis = "Estafet sinyal ke bulan.")
    )

    val all: List<Title> = (continueWatching + popular + newlyAdded + anime)

    fun byId(id: String): Title =
        all.firstOrNull { it.id == id } ?: popular.first()
}
