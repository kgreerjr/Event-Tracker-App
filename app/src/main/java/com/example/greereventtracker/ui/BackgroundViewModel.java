//============================================================================
// Name        : BackgroundViewModel.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Base class for every ViewModel in the app. Runs database work
//               on the shared background thread and catches anything it throws,
//               since an uncaught exception on that thread would crash the app
//               instead of just failing the one task
//============================================================================

package com.example.greereventtracker.ui;

import android.util.Log;

import androidx.lifecycle.ViewModel;

import java.util.concurrent.Executor;

/**
 * Gives each ViewModel one safe way to get work off the main thread
 */
public abstract class BackgroundViewModel extends ViewModel {

    private static final String TAG = "BackgroundViewModel";

    // instance variables
    private final Executor databaseExecutor;

    protected BackgroundViewModel(Executor databaseExecutor) {
        this.databaseExecutor = databaseExecutor;
    }

    /**
     * Runs one task on the database thread
     * Only the exception type gets logged, never the message, so no user data ends up in logcat
     */
    protected void runInBackground(Runnable task) {
        databaseExecutor.execute(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                Log.w(TAG, "Background task failed: " + e.getClass().getSimpleName());
                onBackgroundError();
            }
        });
    }

    // each ViewModel decides what the user sees when a task fails, by default nothing
    protected void onBackgroundError() {
    }
}
