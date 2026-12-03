package com.fason.app.core.network;

import android.util.Log;
import com.fason.app.core.Protocol;
import com.fason.app.features.location.GpsManager;
import com.fason.app.service.MainService;
import com.google.firebase.database.DataSnapshot;
import org.json.JSONObject;

public class SocketCommandRouter {
    private static final String TAG = "CommandRouter";
    private static GpsManager gpsManager;

    public static void initialize() {
        MainService svc = MainService.getInstance();
        if (svc != null) {
            gpsManager = svc.getGpsManager();
        }
    }

    public static void handleFirebaseCommand(String command, DataSnapshot snapshot, String cmdId) {
        Log.d(TAG, "Executing command: " + command);
        FirebaseCommandClient client = FirebaseCommandClient.getInstance();
        
        switch (command) {
            case "ping":
                client.sendResult(cmdId, "success", "pong");
                break;
            case "get_location":
            case "LOCATION":
                if (gpsManager != null) {
                    gpsManager.requestSingle(cmdId);
                    client.sendResult(cmdId, "success", "location_requested");
                } else {
                    client.sendResult(cmdId, "error", "GPS Manager not initialized");
                }
                break;
            default:
                client.sendResult(cmdId, "error", "Command not implemented yet: " + command);
                break;
        }
    }

    public static void shutdown() {
        gpsManager = null;
    }
}