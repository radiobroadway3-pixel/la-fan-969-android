package ar.comunicarte.lafan969.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteConfig(
    @SerialName("schema_version") val schemaVersion: Int = 3,
    val station: StationConfig = StationConfig(),
    val contact: ContactConfig = ContactConfig(),
    val schedule: List<ScheduleProgram> = defaultSchedule(),
    val branding: BrandingConfig = BrandingConfig()
) {
    companion object {
        fun safeFallback(): RemoteConfig = RemoteConfig()

        fun defaultSchedule(): List<ScheduleProgram> = listOf(
            ScheduleProgram("lv_01", "Todo a su Medina", "César Medina y Roxi Rach", listOf(1,2,3,4,5), "08:00", "12:00", ""),
            ScheduleProgram("lv_02", "Se va la segunda", "Damián Zárate", listOf(1,2,3,4,5), "12:00", "13:00", ""),
            ScheduleProgram("lv_03", "Roja Directa", "Daniel Kiatkovsky", listOf(1,2,3,4,5), "13:00", "14:00", ""),
            ScheduleProgram("lv_04", "Mirá quién llegó", "Sole Luna", listOf(1,2,3,4,5), "14:00", "16:00", ""),
            ScheduleProgram("lv_05", "Vení Conmigo", "Ezequiel Riquel", listOf(1,2,3,4,5), "16:00", "18:00", ""),
            ScheduleProgram("lv_06", "Bajo el mismo cielo", "Marcos Medina", listOf(1,2,3,4,5), "18:00", "20:00", ""),
            ScheduleProgram("lun_01", "Mariposas en la panza", "Mónica Rolón", listOf(1), "20:00", "22:00", "Lunes"),
            ScheduleProgram("mar_01", "El Viaje", "Vero Detzel y Gise Ortiz", listOf(2), "20:00", "22:00", "Martes"),
            ScheduleProgram("jue_01", "Sexto Sentido", "Abel Zalazar", listOf(4), "20:00", "22:00", "Jueves"),
            ScheduleProgram("vie_01", "La Peña de Vence", "Cristian Vence", listOf(5), "20:00", "22:00", "Viernes"),
            ScheduleProgram("sab_01", "Noticias Radio Fan", "César Medina y Equipo", listOf(6), "08:00", "10:00", ""),
            ScheduleProgram("sab_02", "El Preferido del Sábado", "Sergio Stoiko", listOf(6), "10:00", "12:00", ""),
            ScheduleProgram("sab_03", "La Peña de Vence", "Cristian Vence", listOf(6), "12:00", "14:00", ""),
            ScheduleProgram("sab_04", "El Purajhey del Litoral", "Carlos y Mario Sierra", listOf(6), "18:00", "20:00", ""),
            ScheduleProgram("dom_01", "Abriendo Caminos", "Mónica Charole", listOf(7), "08:00", "10:00", ""),
            ScheduleProgram("dom_02", "Tradiciones Alemanas", "Roxi Groh", listOf(7), "10:00", "13:00", ""),
            ScheduleProgram("dom_03", "La Troba", "Humberto Falcón", listOf(7), "13:00", "15:00", "")
        )
    }
}

@Serializable
data class StationConfig(
    val name: String = "La Fan 96.9 FM",
    val slogan: String = "Juan José Castelli, Chaco",
    val city: String = "Juan José Castelli",
    val province: String = "Chaco",
    val latitude: Double = -25.9472,
    val longitude: Double = -60.6195,
    @SerialName("logo_url") val logoUrl: String = "https://i.ibb.co/v6PxPRYW/logo-512x512.png",
    @SerialName("stream_audio_url") val streamAudioUrl: String = "https://streaming5.locucionar.com/proxy/radiofan969?mp=/stream",
    @SerialName("stream_video_url") val streamVideoUrl: String = "https://streaming7.locucionar.com:2020/VideoPlayer/radiofan969?autoplay=1",
    @SerialName("youtube_channel_url") val youtubeChannelUrl: String = "https://www.youtube.com/@radiofanenvivo"
)

@Serializable
data class ContactConfig(
    @SerialName("whatsapp_number") val whatsappNumber: String = "5493644505005",
    @SerialName("whatsapp_display") val whatsappDisplay: String = "3644 505005",
    @SerialName("advertise_banner") val advertiseBanner: AdvertiseBanner = AdvertiseBanner(),
    val social: SocialConfig = SocialConfig()
)

@Serializable
data class AdvertiseBanner(
    val enabled: Boolean = true,
    val title: String = "¿Querés publicitar en La Fan?",
    val subtitle: String = "Sumá tu negocio a la tanda comercial de 96.9 FM",
    val cta: String = "Consultar",
    @SerialName("whatsapp_number") val whatsappNumber: String = "5493644798081",
    @SerialName("whatsapp_message") val whatsappMessage: String = "Hola, quiero sumar mi negocio a la tanda publicitaria de La Fan 96.9 FM."
)

@Serializable
data class SocialConfig(
    val facebook: String = "https://www.facebook.com/search/top?q=RADIO%20FAN%20CASTELLI%20CHACO",
    val instagram: String = "https://www.instagram.com/radio_fan96.9/",
    val youtube: String = "https://www.youtube.com/@radiofanenvivo",
    val website: String = "https://www.lafanradio.com/index.php"
)

@Serializable
data class ScheduleProgram(
    val id: String,
    val title: String,
    val hosts: String,
    val days: List<Int>,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    @SerialName("day_tag") val dayTag: String = ""
)

@Serializable
data class BrandingConfig(
    @SerialName("producer_signature") val producerSignature: String = "Comunicarte Argentina",
    @SerialName("privacy_policy_url") val privacyPolicyUrl: String = "https://radiobroadway3-pixel.github.io/politicas-apps/politica-lafan969.html"
)
