package com.example.config

/**
 * Single white-label configuration object for DevSam Academy.
 * Rebrand institute name, UPI, Razorpay, support links, and categories here.
 */
object WhiteLabelConfig {
    const val INSTITUTE_NAME = "DevSam Academy"
    const val SHORT_NAME = "DevSam Academy"
    const val PUBLISHER_CREDIT = "Official Learning App"
    const val TAGLINE = "Structured batches, real-time practice & crisp notes"
    const val REFERRAL_BADGE_TEXT = "Refer & Save"
    const val REFERRAL_DISCOUNT_PERCENT = 50
    const val PROMO_COUPON_CODE = ""

    // Manual UPI payment config (used while ENABLE_RAZORPAY = false)
    const val UPI_ID = "devsamacademy@upi"
    const val UPI_PAYEE_NAME = "DevSam Academy"

    // Razorpay is temporarily paused (all Razorpay files & backend are kept intact for later re-enabling)
    const val ENABLE_RAZORPAY = false
    const val DEFAULT_PAYMENT_BACKEND_URL = "https://coaching-app-3bc1.onrender.com"

    // Temporary instant Demo Pay / Demo Enroll / Demo Buy buttons (set false before production launch)
    const val ENABLE_DEMO_ENROLL = true

    // Support & legal contact metadata
    const val SUPPORT_EMAIL = "support@devsamacademy.in"
    const val SUPPORT_WHATSAPP = "+91 98765 43210"
    const val SUPPORT_HOURS = "Mon–Sat, 9:00 AM – 8:00 PM IST"
    const val WEBSITE_URL = "https://devsamacademy.in"

    val CATEGORIES = listOf("All", "Class 11", "Class 12", "JEE/NEET", "College")
    val MEDIUMS = listOf("All", "English", "Hindi", "Bengali")
    val NOTE_SUBJECTS = listOf("All", "Physics", "Chemistry", "Mathematics", "Biology", "Computer Science")
}
