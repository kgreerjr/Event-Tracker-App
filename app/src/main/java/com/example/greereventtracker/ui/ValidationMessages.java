//============================================================================
// Name        : ValidationMessages.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Turns a ValidationResult into the message the user reads. Kept
//               apart from InputValidator so the validator stays plain Java
//============================================================================

package com.example.greereventtracker.ui;

import com.example.greereventtracker.R;
import com.example.greereventtracker.security.InputValidator;
import com.example.greereventtracker.security.ValidationResult;

/**
 * One lookup from validation result to on-screen message
 */
public final class ValidationMessages {

    private ValidationMessages() {
    }

    public static UiMessage forResult(ValidationResult result) {
        switch (result) {
            case USERNAME_EMPTY:
            case PASSWORD_EMPTY:
                return new UiMessage(R.string.error_empty_fields);
            case USERNAME_LENGTH:
                return new UiMessage(R.string.error_username_length,
                        InputValidator.USERNAME_MIN, InputValidator.USERNAME_MAX);
            case USERNAME_CHARACTERS:
                return new UiMessage(R.string.error_username_characters);
            case PASSWORD_LENGTH:
                return new UiMessage(R.string.error_password_length,
                        InputValidator.PASSWORD_MIN, InputValidator.PASSWORD_MAX);
            case PASSWORD_MATCHES_USERNAME:
                return new UiMessage(R.string.error_password_matches_username);
            case EVENT_NAME_EMPTY:
                return new UiMessage(R.string.error_no_name);
            case EVENT_NAME_LENGTH:
                return new UiMessage(R.string.error_name_length, InputValidator.EVENT_NAME_MAX);
            case EVENT_DETAILS_LENGTH:
                return new UiMessage(R.string.error_details_length, InputValidator.EVENT_DETAILS_MAX);
            case EVENT_DATE_INVALID:
            case EVENT_TIME_INVALID:
                return new UiMessage(R.string.error_no_date_time);
            case PHONE_INVALID:
                return new UiMessage(R.string.error_phone_invalid);
            default:
                return new UiMessage(R.string.error_save_failed);
        }
    }
}
