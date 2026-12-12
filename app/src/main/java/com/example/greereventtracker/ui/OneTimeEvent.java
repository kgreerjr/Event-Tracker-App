//============================================================================
// Name        : OneTimeEvent.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Wraps a LiveData value that should only be acted on once, like
//               a toast or moving to another screen. Without this, rotating
//               the phone would replay the last toast or navigation
//============================================================================

package com.example.greereventtracker.ui;

/**
 * A value that hands itself out one time and then returns null
 */
public final class OneTimeEvent<T> {

    // instance variables
    private final T content;
    private boolean handled = false;

    public OneTimeEvent(T content) {
        this.content = content;
    }

    // returns the value the first time and null every time after that
    public T take() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }
}
