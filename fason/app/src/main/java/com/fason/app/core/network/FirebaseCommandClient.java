package com.fason.app.core.network;

import android.util.Log;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.fason.app.core.config.Config;

public final class FirebaseCommandClient {
    private static final String TAG = "FirebaseClient";
    private static volatile FirebaseCommandClient instance;
    private DatabaseReference commandRef;
    private ValueEventListener commandListener;
    private String deviceId;

    private FirebaseCommandClient() {
        init();
    }

    public static synchronized FirebaseCommandClient getInstance() {
        if (instance == null) {
            instance = new FirebaseCommandClient();
        }
        return instance;
    }

    private void init() {
        try {
            deviceId = Config.getDeviceId();
            FirebaseDatabase db = FirebaseDatabase.getInstance(Config.getFirebaseUrl());
            commandRef = db.getReference("commands/" + deviceId);
            
            commandListener = new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        String command = snapshot.child("action").getValue(String.class);
                        String cmdId = snapshot.child("id").getValue(String.class);
                        if (command != null) {
                            Log.d(TAG, "Command received: " + command);
                            executeCommand(command, snapshot, cmdId);
                            // پاک کردن دستور بعد از اجرا
                            commandRef.removeValue(); 
                        }
                    }
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    Log.e(TAG, "Database error: " + error.getMessage());
                }
            };
            commandRef.addValueEventListener(commandListener);

            // ====== مکانیزم Presence (آنلاین/آفلاین) ======
            DatabaseReference presenceRef = FirebaseDatabase.getInstance(Config.getFirebaseUrl())
                    .getReference("presence").child(deviceId);

            // تنظیم وضعیت به آنلاین
            presenceRef.setValue("online");

            // تنظیم رویداد قطعی (اگر گوشی خاموش شد یا نت قطع شد، فایربیس خودش این کار را انجام می‌دهد)
            presenceRef.onDisconnect().setValue("offline");

            // اگر کاربر خودش برنامه را بست، وضعیت آفلاین شود (با ثبت زمان خروج)
            presenceRef.onDisconnect().setValue(System.currentTimeMillis());
            // =============================================

            Log.i(TAG, "Firebase listener started for " + deviceId);
        } catch (Exception e) {
            Log.e(TAG, "Init failed", e);
        }
    }

    private void executeCommand(String command, DataSnapshot snapshot, String cmdId) {
        try {
            // این متد باید در SocketCommandRouter وجود داشته باشد یا ساخته شود
            // فعلاً به صورت موقت به آن پاس می‌دهیم
            SocketCommandRouter.handleFirebaseCommand(command, snapshot, cmdId);
        } catch (Exception e) {
            Log.e(TAG, "Command execution failed", e);
            sendResult(cmdId, "error", e.getMessage());
        }
    }

    public void sendResult(String cmdId, String status, String data) {
        try {
            DatabaseReference resultRef = FirebaseDatabase.getInstance(Config.getFirebaseUrl())
                .getReference("results/" + deviceId + "/" + cmdId);
            java.util.Map<String, Object> result = new java.util.HashMap<>();
            result.put("status", status);
            result.put("data", data);
            result.put("timestamp", System.currentTimeMillis());
            resultRef.setValue(result);
        } catch (Exception e) {
            Log.e(TAG, "Failed to send result", e);
        }
    }

    public void shutdown() {
        if (commandRef != null && commandListener != null) {
            commandRef.removeEventListener(commandListener);
        }
        instance = null;
    }
}