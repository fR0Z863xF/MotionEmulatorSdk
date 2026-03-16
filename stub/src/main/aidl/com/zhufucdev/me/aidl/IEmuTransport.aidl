package com.zhufucdev.me.aidl;

import com.zhufucdev.me.aidl.IEmuAgentCallback;
import com.zhufucdev.me.aidl.EmulationInfoDto;
import com.zhufucdev.me.aidl.IntermediateDto;

interface IEmuTransport {
    int getVersion();
    void registerAgent(String id, IEmuAgentCallback cb);
    void unregisterAgent(String id);
    android.os.ParcelFileDescriptor openEmulationPipe(String id);
    void sendEmulationInfo(String id, in EmulationInfoDto info);
    void sendIntermediate(String id, in IntermediateDto data);
    void sendAgentState(String id, int state);
}