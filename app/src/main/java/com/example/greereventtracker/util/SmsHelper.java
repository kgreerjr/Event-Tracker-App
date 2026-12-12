//============================================================================
// Name        : SmsHelper.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Everything the app does with text messages. Version 1.0
//               swallowed every send failure without a trace. Now a failure
//               is logged (without the phone number or message, so no personal
//               data ends up in logcat) and reported back to the caller
//============================================================================

package com.example.greereventtracker.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.content.ContextCompat;

/**
 * Sends reminder texts and checks the SEND_SMS permission
 * Nothing in this class ever throws its way up to a screen
 */
public final class SmsHelper {

    private static final String TAG = "SmsHelper";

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
            if (smsManager == null) {
                Log.w(TAG, "No SmsManager on this device, reminder not sent");
                return false;
            }
            smsManager.sendTextMessage(phoneNumber, null, message, null, null);
            return true;

        } catch (RuntimeException e) {

            // a tablet with no radio or a bad number lands here, log the type only and move on
            Log.w(TAG, "Reminder send failed: " + e.getClass().getSimpleName());
            return false;
        }
    }
}
