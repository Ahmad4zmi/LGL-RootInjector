package uk.lgl.modmenu;


import android.app.Application;
import eu.chainfire.libsuperuser.Shell;

public class NepCaller extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Do the actual root call on a background thread. This used to run
        // Shell.SU.run() -- a blocking call -- directly in Application.onCreate(),
        // which is the very first thing that runs in the process, before any window
        // exists. If the su grant prompt or the su daemon took even a couple of
        // seconds, the whole app sat frozen with nothing on screen to tap, and the
        // system's ANR/close dialog is exactly what you'd see for that.
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Shell.SU.run("setenforce 0");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }
}
