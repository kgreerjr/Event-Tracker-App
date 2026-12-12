//============================================================================
// Name        : UiMessage.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : A string resource id plus its format arguments. Lets the
//               ViewModels pick a message without holding a Context
//============================================================================

package com.example.greereventtracker.ui;

import android.content.Context;

import androidx.annotation.StringRes;

/**
 * A message the ViewModel wants shown, turned into text by the Activity
 */
public final class UiMessage {

    // instance variables
    @StringRes
    private final int resId;
    private final Object[] args;

    public UiMessage(@StringRes int resId, Object... args) {
        this.resId = resId;
        this.args = args;
    }

    // only the Activity calls this, since it's the one holding a Context
    public String resolve(Context context) {
        return context.getString(resId, args);
    }
}
