package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

private val Context.awiemsPrefs: DataStore<Preferences> by preferencesDataStore(name = "awiems_preferences")

data class TrustBrandingConfig(
    val trustName: String = "QIUT",
    val subtitle: String = "Agricultural Welfare & Islamic Education Management System",
    val villageName: String = "",
    val helplinePhone: String = "",
    val receiptTagline: String = "Solar Tube-Well Irrigation  •  Ushr Welfare Contribution  •  Madrasa Fund",
    val receiptFooter: String = "Generated offline-capable by QIUT  •  Village Solar Tube-Well & Madrasa Welfare Trust"
)

enum class CommercialRateBasis(val key: String) {
    PER_HOUR("PER_HOUR"),
    PER_BIGHA("PER_BIGHA");

    companion object {
        fun safeValueOf(value: String?): CommercialRateBasis =
            entries.firstOrNull { it.key == value } ?: PER_HOUR
    }
}

data class IrrigationRulesConfig(
    val rateBasis: String = CommercialRateBasis.PER_HOUR.key,
    val defaultCommercialRatePkr: String = "1200",
    val defaultCommercialRatePerBighaPkr: String = "1500",
    val minHoursPerRequest: Double = 0.5,
    val maxHoursPerRequest: Double = 6.0,
    val operatingHoursText: String = "07:00 AM - 06:00 PM",
    val waterRequestsPaused: Boolean = false,
    val commercialIrrigationEnabled: Boolean = true,
    val rotationNote: String = "Fair rotation: earliest verified request is scheduled first."
) {
    val isPerBigha: Boolean get() = rateBasis == CommercialRateBasis.PER_BIGHA.key

    val minMinutesPerRequest: Int get() = (minHoursPerRequest * 60.0).roundToInt().coerceIn(1, 1440)
    val maxMinutesPerRequest: Int get() = (maxHoursPerRequest * 60.0).roundToInt().coerceIn(minMinutesPerRequest, 1440)

    fun formatHoursRange(isUrdu: Boolean = false): String {
        val minStr = formatCleanDouble(minHoursPerRequest)
        val maxStr = formatCleanDouble(maxHoursPerRequest)
        return if (isUrdu) "$minStr–$maxStr گھنٹے" else "$minStr–$maxStr hrs"
    }

    fun formatActiveRate(isUrdu: Boolean = false): String {
        return if (isPerBigha) {
            val r = defaultCommercialRatePerBighaPkr.ifBlank { "0" }
            if (isUrdu) "روپے $r / بیگھہ" else "PKR $r/bigha"
        } else {
            val r = defaultCommercialRatePkr.ifBlank { "0" }
            if (isUrdu) "روپے $r / گھنٹہ" else "PKR $r/hr"
        }
    }

    companion object {
        fun formatCleanDouble(value: Double): String {
            return if (value % 1.0 == 0.0) value.toInt().toString()
            else String.format("%.2f", value).trimEnd('0').trimEnd('.')
        }
    }
}

data class ModuleControlConfig(
    val irrigationEnabled: Boolean = true,
    val agricultureEnabled: Boolean = true,
    val ushrEnabled: Boolean = true,
    val inventoryEnabled: Boolean = true,
    val financeEnabled: Boolean = true,
    val receiptsEnabled: Boolean = true,
    val announcementsEnabled: Boolean = true,
    val madrasaPreviewEnabled: Boolean = true
) {
    val enabledCount: Int
        get() = listOf(
            irrigationEnabled,
            agricultureEnabled,
            ushrEnabled,
            inventoryEnabled,
            financeEnabled,
            receiptsEnabled,
            announcementsEnabled,
            madrasaPreviewEnabled
        ).count { it }

    val totalCount: Int get() = 8
}

class PreferencesManager(private val context: Context) {
    private val languageKey = stringPreferencesKey("preferred_language")
    private val darkModeKey = booleanPreferencesKey("dark_mode_override")
    private val hasDarkOverrideKey = booleanPreferencesKey("has_dark_override")

    private val trustNameKey = stringPreferencesKey("trust_name")
    private val trustSubtitleKey = stringPreferencesKey("trust_subtitle")
    private val trustVillageKey = stringPreferencesKey("trust_village")
    private val trustPhoneKey = stringPreferencesKey("trust_helpline_phone")
    private val receiptTaglineKey = stringPreferencesKey("receipt_tagline")
    private val receiptFooterKey = stringPreferencesKey("receipt_footer")

    private val rateBasisKey = stringPreferencesKey("irrigation_rate_basis")
    private val defaultRateKey = stringPreferencesKey("irrigation_default_rate_pkr")
    private val defaultRateBighaKey = stringPreferencesKey("irrigation_default_rate_bigha_pkr")
    private val minHoursKey = stringPreferencesKey("irrigation_min_hours")
    private val maxHoursKey = stringPreferencesKey("irrigation_max_hours")
    private val minMinutesKey = stringPreferencesKey("irrigation_min_minutes")
    private val maxMinutesKey = stringPreferencesKey("irrigation_max_minutes")
    private val operatingHoursKey = stringPreferencesKey("irrigation_operating_hours")
    private val requestsPausedKey = booleanPreferencesKey("irrigation_requests_paused")
    private val commercialEnabledKey = booleanPreferencesKey("irrigation_commercial_enabled")
    private val rotationNoteKey = stringPreferencesKey("irrigation_rotation_note")

    private val modIrrigationKey = booleanPreferencesKey("module_irrigation_enabled")
    private val modAgricultureKey = booleanPreferencesKey("module_agriculture_enabled")
    private val modUshrKey = booleanPreferencesKey("module_ushr_enabled")
    private val modInventoryKey = booleanPreferencesKey("module_inventory_enabled")
    private val modFinanceKey = booleanPreferencesKey("module_finance_enabled")
    private val modReceiptsKey = booleanPreferencesKey("module_receipts_enabled")
    private val modAnnouncementsKey = booleanPreferencesKey("module_announcements_enabled")
    private val modMadrasaKey = booleanPreferencesKey("module_madrasa_preview_enabled")

    val languageFlow: Flow<String> = context.awiemsPrefs.data.map { prefs ->
        prefs[languageKey] ?: "en"
    }

    val darkModeFlow: Flow<Boolean?> = context.awiemsPrefs.data.map { prefs ->
        if (prefs[hasDarkOverrideKey] == true) prefs[darkModeKey] else null
    }

    val trustBrandingFlow: Flow<TrustBrandingConfig> = context.awiemsPrefs.data.map { prefs ->
        val defaults = TrustBrandingConfig()
        TrustBrandingConfig(
            trustName = prefs[trustNameKey]?.takeIf { it.isNotBlank() } ?: defaults.trustName,
            subtitle = prefs[trustSubtitleKey]?.takeIf { it.isNotBlank() } ?: defaults.subtitle,
            villageName = prefs[trustVillageKey].orEmpty(),
            helplinePhone = prefs[trustPhoneKey].orEmpty(),
            receiptTagline = prefs[receiptTaglineKey]?.takeIf { it.isNotBlank() } ?: defaults.receiptTagline,
            receiptFooter = prefs[receiptFooterKey]?.takeIf { it.isNotBlank() } ?: defaults.receiptFooter
        )
    }

    val irrigationRulesFlow: Flow<IrrigationRulesConfig> = context.awiemsPrefs.data.map { prefs ->
        val defaults = IrrigationRulesConfig()
        val legacyMinHours = prefs[minMinutesKey]?.toDoubleOrNull()?.div(60.0)
        val legacyMaxHours = prefs[maxMinutesKey]?.toDoubleOrNull()?.div(60.0)
        val minH = (prefs[minHoursKey]?.toDoubleOrNull() ?: legacyMinHours ?: defaults.minHoursPerRequest)
            .coerceIn(0.25, 24.0)
        val maxH = (prefs[maxHoursKey]?.toDoubleOrNull() ?: legacyMaxHours ?: defaults.maxHoursPerRequest)
            .coerceIn(minH, 24.0)

        IrrigationRulesConfig(
            rateBasis = CommercialRateBasis.safeValueOf(prefs[rateBasisKey]).key,
            defaultCommercialRatePkr = prefs[defaultRateKey]?.takeIf { it.isNotBlank() } ?: defaults.defaultCommercialRatePkr,
            defaultCommercialRatePerBighaPkr = prefs[defaultRateBighaKey]?.takeIf { it.isNotBlank() } ?: defaults.defaultCommercialRatePerBighaPkr,
            minHoursPerRequest = minH,
            maxHoursPerRequest = maxH,
            operatingHoursText = prefs[operatingHoursKey]?.takeIf { it.isNotBlank() } ?: defaults.operatingHoursText,
            waterRequestsPaused = prefs[requestsPausedKey] ?: defaults.waterRequestsPaused,
            commercialIrrigationEnabled = prefs[commercialEnabledKey] ?: defaults.commercialIrrigationEnabled,
            rotationNote = prefs[rotationNoteKey]?.takeIf { it.isNotBlank() } ?: defaults.rotationNote
        )
    }

    val moduleControlFlow: Flow<ModuleControlConfig> = context.awiemsPrefs.data.map { prefs ->
        val d = ModuleControlConfig()
        ModuleControlConfig(
            irrigationEnabled = prefs[modIrrigationKey] ?: d.irrigationEnabled,
            agricultureEnabled = prefs[modAgricultureKey] ?: d.agricultureEnabled,
            ushrEnabled = prefs[modUshrKey] ?: d.ushrEnabled,
            inventoryEnabled = prefs[modInventoryKey] ?: d.inventoryEnabled,
            financeEnabled = prefs[modFinanceKey] ?: d.financeEnabled,
            receiptsEnabled = prefs[modReceiptsKey] ?: d.receiptsEnabled,
            announcementsEnabled = prefs[modAnnouncementsKey] ?: d.announcementsEnabled,
            madrasaPreviewEnabled = prefs[modMadrasaKey] ?: d.madrasaPreviewEnabled
        )
    }

    suspend fun setLanguage(langCode: String) {
        val safe = if (langCode == "ur") "ur" else "en"
        context.awiemsPrefs.edit { prefs ->
            prefs[languageKey] = safe
        }
    }

    suspend fun setDarkMode(dark: Boolean?) {
        context.awiemsPrefs.edit { prefs ->
            if (dark == null) {
                prefs[hasDarkOverrideKey] = false
            } else {
                prefs[hasDarkOverrideKey] = true
                prefs[darkModeKey] = dark
            }
        }
    }

    suspend fun saveTrustBranding(config: TrustBrandingConfig) {
        val defaults = TrustBrandingConfig()
        context.awiemsPrefs.edit { prefs ->
            prefs[trustNameKey] = config.trustName.trim().ifBlank { defaults.trustName }
            prefs[trustSubtitleKey] = config.subtitle.trim().ifBlank { defaults.subtitle }
            prefs[trustVillageKey] = config.villageName.trim()
            prefs[trustPhoneKey] = config.helplinePhone.trim()
            prefs[receiptTaglineKey] = config.receiptTagline.trim().ifBlank { defaults.receiptTagline }
            prefs[receiptFooterKey] = config.receiptFooter.trim().ifBlank { defaults.receiptFooter }
        }
    }

    suspend fun resetTrustBranding() {
        context.awiemsPrefs.edit { prefs ->
            prefs.remove(trustNameKey)
            prefs.remove(trustSubtitleKey)
            prefs.remove(trustVillageKey)
            prefs.remove(trustPhoneKey)
            prefs.remove(receiptTaglineKey)
            prefs.remove(receiptFooterKey)
        }
    }

    suspend fun saveIrrigationRules(config: IrrigationRulesConfig) {
        val defaults = IrrigationRulesConfig()
        val safeMinH = config.minHoursPerRequest.coerceIn(0.25, 24.0)
        val safeMaxH = config.maxHoursPerRequest.coerceIn(safeMinH, 24.0)
        context.awiemsPrefs.edit { prefs ->
            prefs[rateBasisKey] = CommercialRateBasis.safeValueOf(config.rateBasis).key
            prefs[defaultRateKey] = config.defaultCommercialRatePkr.trim().ifBlank { defaults.defaultCommercialRatePkr }
            prefs[defaultRateBighaKey] = config.defaultCommercialRatePerBighaPkr.trim().ifBlank { defaults.defaultCommercialRatePerBighaPkr }
            prefs[minHoursKey] = safeMinH.toString()
            prefs[maxHoursKey] = safeMaxH.toString()
            prefs[minMinutesKey] = (safeMinH * 60.0).roundToInt().toString()
            prefs[maxMinutesKey] = (safeMaxH * 60.0).roundToInt().toString()
            prefs[operatingHoursKey] = config.operatingHoursText.trim().ifBlank { defaults.operatingHoursText }
            prefs[requestsPausedKey] = config.waterRequestsPaused
            prefs[commercialEnabledKey] = config.commercialIrrigationEnabled
            prefs[rotationNoteKey] = config.rotationNote.trim().ifBlank { defaults.rotationNote }
        }
    }

    suspend fun resetIrrigationRules() {
        context.awiemsPrefs.edit { prefs ->
            prefs.remove(rateBasisKey)
            prefs.remove(defaultRateKey)
            prefs.remove(defaultRateBighaKey)
            prefs.remove(minHoursKey)
            prefs.remove(maxHoursKey)
            prefs.remove(minMinutesKey)
            prefs.remove(maxMinutesKey)
            prefs.remove(operatingHoursKey)
            prefs.remove(requestsPausedKey)
            prefs.remove(commercialEnabledKey)
            prefs.remove(rotationNoteKey)
        }
    }

    suspend fun saveModuleControl(config: ModuleControlConfig) {
        context.awiemsPrefs.edit { prefs ->
            prefs[modIrrigationKey] = config.irrigationEnabled
            prefs[modAgricultureKey] = config.agricultureEnabled
            prefs[modUshrKey] = config.ushrEnabled
            prefs[modInventoryKey] = config.inventoryEnabled
            prefs[modFinanceKey] = config.financeEnabled
            prefs[modReceiptsKey] = config.receiptsEnabled
            prefs[modAnnouncementsKey] = config.announcementsEnabled
            prefs[modMadrasaKey] = config.madrasaPreviewEnabled
        }
    }

    suspend fun resetModuleControl() {
        context.awiemsPrefs.edit { prefs ->
            prefs.remove(modIrrigationKey)
            prefs.remove(modAgricultureKey)
            prefs.remove(modUshrKey)
            prefs.remove(modInventoryKey)
            prefs.remove(modFinanceKey)
            prefs.remove(modReceiptsKey)
            prefs.remove(modAnnouncementsKey)
            prefs.remove(modMadrasaKey)
        }
    }
}
