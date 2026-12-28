package com.example.data

import android.content.Context
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class CountryLocale(
    val countryLabel: String,
    val currencyCode: String,
    val usdRate: Double,
    val javaLocale: Locale,
) {
    US("United States", "USD", 1.0, Locale.US),
    GB("United Kingdom", "GBP", 0.79, Locale.UK),
    EU("Europe (Euro)", "EUR", 0.92, Locale.GERMANY),
    IN("India", "INR", 84.0, Locale("en", "IN")),
    JP("Japan", "JPY", 154.0, Locale.JAPAN),
    CA("Canada", "CAD", 1.38, Locale.CANADA),
    AU("Australia", "AUD", 1.53, Locale("en", "AU"));

    fun formatMoneyUsd(amountUsd: Number): String {
        val converted = amountUsd.toDouble() * usdRate
        val fmt = NumberFormat.getCurrencyInstance(javaLocale).apply {
            currency = Currency.getInstance(currencyCode)
            maximumFractionDigits = if (this@CountryLocale == JP || this@CountryLocale == IN) 0 else 0
            minimumFractionDigits = 0
        }
        return fmt.format(converted.roundToLong())
    }

    fun formatDate(date: Date): String =
        DateFormat.getDateInstance(DateFormat.MEDIUM, javaLocale).format(date)

    fun formatDateTime(date: Date): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, javaLocale).format(date)

    val shortBadge: String get() = "$name · $currencyCode"

    companion object {
        fun fromCode(code: String?): CountryLocale =
            entries.firstOrNull { it.name == code } ?: US
    }
}

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCountryLocale(): CountryLocale =
        CountryLocale.fromCode(prefs.getString(KEY_COUNTRY, CountryLocale.US.name))

    fun setCountryLocale(locale: CountryLocale) {
        prefs.edit().putString(KEY_COUNTRY, locale.name).apply()
    }

    fun hasCompletedOnboarding(userId: String): Boolean =
        prefs.getBoolean("${KEY_ONBOARDING_PREFIX}$userId", false)

    fun setCompletedOnboarding(userId: String, completed: Boolean = true) {
        prefs.edit().putBoolean("${KEY_ONBOARDING_PREFIX}$userId", completed).apply()
    }

    private companion object {
        const val PREFS_NAME = "roomcraft_app_prefs"
        const val KEY_COUNTRY = "country_locale"
        const val KEY_ONBOARDING_PREFIX = "onboarding_done_"
    }
}
