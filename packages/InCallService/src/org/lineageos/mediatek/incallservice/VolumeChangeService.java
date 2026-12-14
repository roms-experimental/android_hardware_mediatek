/*
 * Copyright (C) 2023 The LineageOS Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.mediatek.incallservice;

import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.AudioSystem;

import android.telephony.TelephonyManager;

import android.content.Intent;
import android.content.IntentFilter;
import android.app.Service;
import android.os.IBinder;

import android.util.Log;

public class VolumeChangeService extends Service {
    public static final String LOG_TAG = "MediatekInCallService";

    private AudioManager mAudioManager;
    private TelephonyManager mTelephonyManager;
    private VolumeChangeReceiver mVolumeChangeReceiver;
    private CallStateListener mCallStateListener;
    private AudioManager.OnModeChangedListener mModeChangedListener;
    private AudioManager.OnCommunicationDeviceChangedListener mCommDeviceChangedListener;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private boolean isInCallMode(int mode) {
        return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        mAudioManager = getSystemService(AudioManager.class);
        mTelephonyManager = getSystemService(TelephonyManager.class);
        mVolumeChangeReceiver = new VolumeChangeReceiver(mAudioManager);
        mCallStateListener = new CallStateListener(mAudioManager);
        mModeChangedListener = mode -> {
            if (isInCallMode(mode)) {
                AudioDeviceInfo callDevice = mAudioManager.getCommunicationDevice();
                int volumeIndex = mAudioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL);
                GainUtils.setGainLevel(callDevice, volumeIndex, AudioSystem.STREAM_VOICE_CALL);
            }
        };
        mCommDeviceChangedListener = device -> {
            if (isInCallMode(mAudioManager.getMode())) {
                int volumeIndex = mAudioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL);
                GainUtils.setGainLevel(device, volumeIndex, AudioSystem.STREAM_VOICE_CALL);
            }
        };

        Log.i(LOG_TAG, "Service is starting...");

        registerReceiver(mVolumeChangeReceiver,
                new IntentFilter(AudioManager.VOLUME_CHANGED_ACTION));
        mTelephonyManager.registerTelephonyCallback(getMainExecutor(), mCallStateListener);
        mAudioManager.addOnModeChangedListener(getMainExecutor(), mModeChangedListener);
        mAudioManager.addOnCommunicationDeviceChangedListener(
                getMainExecutor(), mCommDeviceChangedListener);
    }

    @Override
    public void onDestroy() {
        unregisterReceiver(mVolumeChangeReceiver);
        mTelephonyManager.unregisterTelephonyCallback(mCallStateListener);
        mAudioManager.removeOnModeChangedListener(mModeChangedListener);
        mAudioManager.removeOnCommunicationDeviceChangedListener(mCommDeviceChangedListener);
        super.onDestroy();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startid) {
        return START_STICKY;
    }
}
