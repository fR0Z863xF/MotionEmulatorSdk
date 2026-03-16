package com.zhufucdev.me.aidl;

interface IEmuAgentCallback {
    void onStateChanged(int state);
    void onError(int code, String message);
}