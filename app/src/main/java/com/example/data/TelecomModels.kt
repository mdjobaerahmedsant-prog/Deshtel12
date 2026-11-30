package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.OperatorAirtelCrimson
import com.example.ui.theme.OperatorBlOrange
import com.example.ui.theme.OperatorGpBlue
import com.example.ui.theme.OperatorRobiRed
import com.example.ui.theme.OperatorTeletalkGreen
import com.example.ui.theme.WalletOrange
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TelecomOperator(
    val shortCode: String,
    val titleEn: String,
    val titleBn: String,
    val prefixes: List<String>,
    val brandColor: Color
) {
    GP("GP", "Grameenphone", "গ্রামীণফোন", listOf("017", "013"), OperatorGpBlue),
    ROBI("ROBI", "Robi", "রবি", listOf("018"), OperatorRobiRed),
    BANGLALINK("BL", "Banglalink", "বাংলালিংক", listOf("019", "014"), OperatorBlOrange),
    AIRTEL("AT", "Airtel", "এয়ারটেল", listOf("016"), OperatorAirtelCrimson),
    TELETALK("TT", "Teletalk", "টেলিটক", listOf("015"), OperatorTeletalkGreen),
    WALLET("DT", "DeshTel Wallet", "দেশটেল ওয়ালেট", emptyList(), WalletOrange);

    fun displayName(isBn: Boolean): String = if (isBn) titleBn else titleEn

    companion object {
        val mobileOperators: List<TelecomOperator> = listOf(GP, ROBI, BANGLALINK, AIRTEL, TELETALK)

        fun fromRaw(raw: String?): TelecomOperator =
            entries.firstOrNull { it.name == raw } ?: GP

        fun detectFromPhone(phone: String): TelecomOperator? {
            val clean = phone.filter { it.isDigit() }
            if (clean.length < 3) return null
            val prefix = clean.take(3)
            return mobileOperators.firstOrNull { prefix in it.prefixes }
        }
    }
}

enum class SimType(val titleEn: String, val titleBn: String) {
    PREPAID("Prepaid", "প্রিপেইড"),
    POSTPAID("Postpaid", "পোস্টপেইড"),
    SKITTO("Skitto", "স্কিটো"),
    WALLET("Wallet", "ওয়ালেট");

    fun displayName(isBn: Boolean): String = if (isBn) titleBn else titleEn

    companion object {
        val rechargeTypes: List<SimType> = listOf(PREPAID, POSTPAID, SKITTO)
        fun fromRaw(raw: String?): SimType = entries.firstOrNull { it.name == raw } ?: PREPAID
    }
}

enum class TxType(val titleEn: String, val titleBn: String) {
    RECHARGE("Mobile Recharge", "মোবাইল রিচার্জ"),
    DRIVE_PACK("Drive Pack", "ড্রাইভ প্যাক"),
    ADD_MONEY("Add Money", "অ্যাড মানি");

    fun displayName(isBn: Boolean): String = if (isBn) titleBn else titleEn

    companion object {
        fun fromRaw(raw: String?): TxType = entries.firstOrNull { it.name == raw } ?: RECHARGE
    }
}

enum class OfferCategory(val titleEn: String, val titleBn: String) {
    ALL("All", "সব অফার"),
    DRIVE("Drive", "ড্রাইভ"),
    INTERNET("Internet", "ইন্টারনেট"),
    MINUTE("Minutes", "মিনিট"),
    COMBO("Combo", "কম্বো");

    fun displayName(isBn: Boolean): String = if (isBn) titleBn else titleEn
}

data class TelecomOffer(
    val id: String,
    val operator: TelecomOperator,
    val category: OfferCategory,
    val dataVolume: String,
    val minutesVolume: String,
    val validityEn: String,
    val validityBn: String,
    val titleEn: String,
    val titleBn: String,
    val regularPrice: Int,
    val offerPrice: Int,
    val cashback: Int,
    val featured: Boolean = false
)

object TelecomOfferCatalog {
    val offers: List<TelecomOffer> = listOf(
        TelecomOffer(
            id = "gp_drive_50",
            operator = TelecomOperator.GP,
            category = OfferCategory.DRIVE,
            dataVolume = "50 GB",
            minutesVolume = "800 Min",
            validityEn = "30 Days",
            validityBn = "৩০ দিন",
            titleEn = "GP Mega 50GB + 800 Min Drive",
            titleBn = "জিপি মেগা ৫০ জিবি + ৮০০ মিনিট ড্রাইভ",
            regularPrice = 999,
            offerPrice = 749,
            cashback = 45,
            featured = true
        ),
        TelecomOffer(
            id = "robi_drive_40",
            operator = TelecomOperator.ROBI,
            category = OfferCategory.DRIVE,
            dataVolume = "40 GB",
            minutesVolume = "600 Min",
            validityEn = "30 Days",
            validityBn = "৩০ দিন",
            titleEn = "Robi Super 40GB + 600 Min",
            titleBn = "রবি সুপার ৪০ জিবি + ৬০০ মিনিট",
            regularPrice = 798,
            offerPrice = 599,
            cashback = 35,
            featured = true
        ),
        TelecomOffer(
            id = "bl_drive_35",
            operator = TelecomOperator.BANGLALINK,
            category = OfferCategory.DRIVE,
            dataVolume = "35 GB",
            minutesVolume = "500 Min",
            validityEn = "30 Days",
            validityBn = "৩০ দিন",
            titleEn = "BL Orange 35GB + 500 Min",
            titleBn = "বাংলালিংক ৩৫ জিবি + ৫০০ মিনিট",
            regularPrice = 699,
            offerPrice = 520,
            cashback = 30,
            featured = true
        ),
        TelecomOffer(
            id = "airtel_combo_30",
            operator = TelecomOperator.AIRTEL,
            category = OfferCategory.COMBO,
            dataVolume = "30 GB",
            minutesVolume = "450 Min",
            validityEn = "30 Days",
            validityBn = "৩০ দিন",
            titleEn = "Airtel Friends 30GB + 450 Min",
            titleBn = "এয়ারটেল ৩০ জিবি + ৪৫০ মিনিট",
            regularPrice = 648,
            offerPrice = 499,
            cashback = 25,
            featured = true
        ),
        TelecomOffer(
            id = "tt_net_25",
            operator = TelecomOperator.TELETALK,
            category = OfferCategory.INTERNET,
            dataVolume = "25 GB",
            minutesVolume = "Unlimited Validity",
            validityEn = "30 Days",
            validityBn = "৩০ দিন",
            titleEn = "Teletalk Youth 25GB 4G",
            titleBn = "টেলিটক ২৫ জিবি ৪জি ইন্টারনেট",
            regularPrice = 399,
            offerPrice = 299,
            cashback = 15,
            featured = false
        ),
        TelecomOffer(
            id = "gp_net_20",
            operator = TelecomOperator.GP,
            category = OfferCategory.INTERNET,
            dataVolume = "20 GB",
            minutesVolume = "0 Min",
            validityEn = "15 Days",
            validityBn = "১৫ দিন",
            titleEn = "GP Fast 20GB Data Pack",
            titleBn = "জিপি ২০ জিবি ডাটা প্যাক",
            regularPrice = 349,
            offerPrice = 269,
            cashback = 12,
            featured = false
        ),
        TelecomOffer(
            id = "robi_min_500",
            operator = TelecomOperator.ROBI,
            category = OfferCategory.MINUTE,
            dataVolume = "2 GB",
            minutesVolume = "500 Min",
            validityEn = "30 Days",
            validityBn = "৩০ দিন",
            titleEn = "Robi Talktime 500 Min + 2GB",
            titleBn = "রবি ৫০০ মিনিট টকটাইম + ২ জিবি",
            regularPrice = 329,
            offerPrice = 279,
            cashback = 15,
            featured = false
        ),
        TelecomOffer(
            id = "bl_net_15",
            operator = TelecomOperator.BANGLALINK,
            category = OfferCategory.INTERNET,
            dataVolume = "15 GB",
            minutesVolume = "0 Min",
            validityEn = "7 Days",
            validityBn = "৭ দিন",
            titleEn = "BL Weekly Turbo 15GB",
            titleBn = "বাংলালিংক সাপ্তাহিক ১৫ জিবি",
            regularPrice = 199,
            offerPrice = 149,
            cashback = 8,
            featured = false
        ),
        TelecomOffer(
            id = "airtel_min_350",
            operator = TelecomOperator.AIRTEL,
            category = OfferCategory.MINUTE,
            dataVolume = "1 GB",
            minutesVolume = "350 Min",
            validityEn = "15 Days",
            validityBn = "১৫ দিন",
            titleEn = "Airtel Voice 350 Min Pack",
            titleBn = "এয়ারটেল ৩৫০ মিনিট ভয়েস প্যাক",
            regularPrice = 239,
            offerPrice = 198,
            cashback = 10,
            featured = false
        ),
        TelecomOffer(
            id = "tt_combo_10",
            operator = TelecomOperator.TELETALK,
            category = OfferCategory.COMBO,
            dataVolume = "10 GB",
            minutesVolume = "250 Min",
            validityEn = "30 Days",
            validityBn = "৩০ দিন",
            titleEn = "Teletalk Desh Combo 10GB+250M",
            titleBn = "টেলিটক দেশ কম্বো ১০ জিবি+২৫০ মি.",
            regularPrice = 299,
            offerPrice = 225,
            cashback = 12,
            featured = false
        )
    )
}

@Keep
@IgnoreExtraProperties
data class WalletProfile(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val balance: Double = 0.0,
    val totalCashback: Double = 0.0,
    val language: String = "bn",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TelecomTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TxType.RECHARGE.name,
    val operator: String = TelecomOperator.GP.name,
    val phoneNumber: String = "",
    val simType: String = SimType.PREPAID.name,
    val title: String = "",
    val amount: Double = 0.0,
    val cashback: Double = 0.0,
    val trxId: String = "",
    val status: String = "SUCCESS",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedNumber(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val phoneNumber: String = "",
    val operator: String = TelecomOperator.GP.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)
