//============================================================================
// Name        : SmsHelper.java
// Author      : Kenneth Greer Jr
//============================================================================

package com.example.greereventtracker;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;

import androidx.core.content.ContextCompat;

/**
 * Everything the app does with text messages runs through here
 * Nothing in this class ever throws its way up to a screen, if the user denied
 * permission or never saved a number the send just quietly reports false
 */
public final class SmsHelper {

    private SmsHelper() {
    }

    /**
     * Checks whether the app is holding the SEND_SMS permission right now
     * The user can revoke it from settings at any time, so this gets called before every send
     */
    public static boolean hasSmsPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Sends one reminder text and reports whether it actually went out
     * Returns false instead of crashing so the rest of the app keeps working
     */
    // suppressed because the permission is checked on the very next line, lint cannot see that
    @SuppressLint("MissingPermission")
    public static boolean sendReminder(Context context, String phoneNumber, String message) {

        // no permission means no text, the app still runs fine without it
        if (!hasSmsPermission(context)) {
            return false;
        }

        // no number saved means there is nowhere to send it
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            return false;
        }

        try {
            SmsManager smsManager = context.getSystemService(SmsManager.class);
            smsManager.sendTextMessage(phoneNumber, null, message, null, null);
            return true;

        } catch (Exception e) {

            // a tablet with no radio or a bad number lands here, swallow it and move on
            return false;
        }
    }
}
