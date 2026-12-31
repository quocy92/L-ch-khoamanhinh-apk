package com.licham.viet

import android.content.Context
import java.text.Normalizer

data class VietQrInfo(val bank: String, val account: String, val holder: String)

object VietQr {
    private val BANKS = mapOf(
        "970436" to "Vietcombank", "970415" to "VietinBank", "970418" to "BIDV", "970405" to "Agribank",
        "970422" to "MB Bank", "970407" to "Techcombank", "970432" to "VPBank", "970423" to "TPBank",
        "970416" to "ACB", "970403" to "Sacombank", "970437" to "HDBank", "970441" to "VIB",
        "970443" to "SHB", "970426" to "MSB", "970448" to "OCB", "970431" to "Eximbank",
        "970440" to "SeABank", "970449" to "LPBank", "970428" to "Nam A Bank", "970425" to "ABBank",
        "970454" to "BVBank", "970429" to "SCB", "970412" to "PVcomBank", "970427" to "VietABank",
        "970452" to "KienlongBank", "970438" to "BaoVietBank", "970409" to "Bac A Bank",
    )

    private fun fields(s: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        var i = 0
        while (i + 4 <= s.length) {
            val length = s.substring(i + 2, i + 4).toIntOrNull() ?: break
            if (i + 4 + length > s.length) break
            map[s.substring(i, i + 2)] = s.substring(i + 4, i + 4 + length)
            i += 4 + length
        }
        return map
    }

    fun parse(payload: String): VietQrInfo? {
        val root = fields(payload)
        val merchant = fields(root["38"] ?: return null)
        if (merchant["00"] != "A000000727") return null
        val target = fields(merchant["01"] ?: return null)
        val bin = target["00"] ?: return null
        val account = target["01"] ?: return null
        return VietQrInfo(BANKS[bin] ?: "Ngân hàng $bin", account, root["59"].orEmpty().uppercase())
    }

    private val SURNAMES = ("NGUYEN TRAN LE PHAM HOANG HUYNH PHAN VU VO DANG BUI DO HO NGO DUONG LY DINH TRINH " +
        "MAI TRUONG LUONG DOAN CAO CHU TA THAI HA TONG LUU DAO VUONG TRIEU LAM PHUNG KIEU QUACH").split(" ").toSet()

    fun pickHolder(lines: List<String>): String = lines.asSequence()
        .map { it.trim().substringAfter(':').trim() }
        .filter { it == it.uppercase() }
        .map { line ->
            Normalizer.normalize(line, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('Đ', 'D')
        }
        .firstOrNull { name ->
            val words = name.split(" ")
            words.size in 2..6 && words.first() in SURNAMES && name.all { it in 'A'..'Z' || it == ' ' }
        }.orEmpty()

    object HolderStore {
        private const val PREFS = "lich_viet_qr_holders"

        fun key(bank: String, account: String): String =
            "${bank.trim().lowercase()}|${account.replace(Regex("\\s+"), "")}"

        fun save(context: Context, bank: String, account: String, holder: String) {
            val cleanHolder = holder.trim().uppercase()
            if (account.isBlank() || cleanHolder.isBlank()) return
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(key(bank, account), cleanHolder)
                .apply()
        }

        fun lookup(context: Context, bank: String, account: String): String =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(key(bank, account), "").orEmpty()
    }
}
