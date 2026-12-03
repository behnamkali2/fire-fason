package com.fason.app.worker;

import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.fason.app.service.MainService;

public class KeepAliveWorker extends Worker {

    public KeepAliveWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            Intent serviceIntent = new Intent(getApplicationContext(), MainService.class);
            getApplicationContext().startForegroundService(serviceIntent);
        } catch (Exception ignored) {}
        return Result.success();
    }
}