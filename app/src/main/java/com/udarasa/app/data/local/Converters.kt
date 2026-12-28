package com.udarasa.app.data.local

import androidx.room.TypeConverter
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.ChatRole
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.domain.model.RiskLevel

/**
 * Konversi tipe Room: enum disimpan sebagai nama (tahan terhadap perubahan urutan enum),
 * daftar teks digabung dengan "|" (teks aturan & rekomendasi tidak memuat karakter tersebut).
 *
 * Penerjemah tipe agar bisa disimpan Room.
 */
class Converters {

    @TypeConverter
    fun fromMedicationType(value: MedicationType): String = value.name

    @TypeConverter
    fun toMedicationType(value: String): MedicationType = MedicationType.valueOf(value)

    @TypeConverter
    fun fromRiskLevel(value: RiskLevel): String = value.name

    @TypeConverter
    fun toRiskLevel(value: String): RiskLevel = RiskLevel.valueOf(value)

    @TypeConverter
    fun fromActionZone(value: ActionZone?): String? = value?.name

    @TypeConverter
    fun toActionZone(value: String?): ActionZone? = value?.let(ActionZone::valueOf)

    @TypeConverter
    fun fromChatRole(value: ChatRole): String = value.name

    @TypeConverter
    fun toChatRole(value: String): ChatRole = ChatRole.valueOf(value)

    @TypeConverter
    fun fromStringList(value: List<String>): String = value.joinToString(SEPARATOR)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split(SEPARATOR)

    private companion object {
        const val SEPARATOR = "|"
    }
}
