package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri

object ExternalIntentUtils {

    const val GPAY_PACKAGE = "com.google.android.apps.nbu.paisa.user"
    const val PAYTM_PACKAGE = "net.one97.paytm"

    fun launchUpiPayment(
        context: Context,
        upiUri: String,
        preferredPackage: String? = null
    ): Boolean {
        val uri = Uri.parse(upiUri)
        if (preferredPackage != null) {
            val specificIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(preferredPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (specificIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(specificIntent)
                return true
            }
        }
        val chooserIntent = Intent.createChooser(
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            "Pay with UPI"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            val genericCheck = Intent(Intent.ACTION_VIEW, uri)
            if (genericCheck.resolveActivity(context.packageManager) != null) {
                context.startActivity(chooserIntent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun launchGoogleMapsReview(context: Context, reviewUrl: String): Boolean {
        val normalized = if (reviewUrl.startsWith("http://") || reviewUrl.startsWith("https://")) {
            reviewUrl
        } else {
            "https://$reviewUrl"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
