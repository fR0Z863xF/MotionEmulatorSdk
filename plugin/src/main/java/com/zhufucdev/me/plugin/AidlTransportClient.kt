package com.zhufucdev.me.plugin

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.RemoteException
import android.util.Log
import com.zhufucdev.me.aidl.EmulationInfoDto
import com.zhufucdev.me.aidl.IEmuAgentCallback
import com.zhufucdev.me.aidl.IEmuTransport
import com.zhufucdev.me.aidl.IntermediateDto
import com.zhufucdev.me.stub.AgentState
import com.zhufucdev.me.stub.Emulation
import com.zhufucdev.me.stub.EmulationInfo
import com.zhufucdev.me.stub.Intermediate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalSerializationApi::class)
class AidlTransportClient(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connected = AtomicBoolean(false)
    private var service: IEmuTransport? = null
    private var connection: ServiceConnection? = null
    private var deathRecipient: IBinder.DeathRecipient? = null

    fun connect(id: String, onState: (AgentState) -> Unit): TransportConnection {
        val callback = object : IEmuAgentCallback.Stub() {
            override fun onStateChanged(state: Int) {
                AgentState.values().getOrNull(state)?.let(onState)
            }

            override fun onError(code: Int, message: String?) {
                Log.w(TAG, "AIDL error($code): $message")
            }
        }

        bindIfNeeded(callback, id)

        return object : TransportConnection {
            override val successful: Boolean
                get() = connected.get()

            override fun close() {
                runCatching {
                    service?.unregisterAgent(id)
                }
                unbind()
            }
        }
    }

    fun isVersionCompatible(): Boolean {
        val remote = service?.getVersion() ?: return false
        return remote == TRANSPORT_VERSION
    }

    suspend fun waitUntilConnected(timeoutMs: Long = DEFAULT_CONNECT_TIMEOUT_MS): Boolean {
        val start = System.currentTimeMillis()
        while (!connected.get()) {
            if (System.currentTimeMillis() - start > timeoutMs) return false
            delay(CONNECT_POLL_INTERVAL_MS)
        }
        // Ensure service proxy is ready even if connected flag flips early.
        while (service == null) {
            if (System.currentTimeMillis() - start > timeoutMs) return false
            delay(CONNECT_POLL_INTERVAL_MS)
        }
        return true
    }

    suspend fun readEmulation(id: String, timeoutMs: Long = DEFAULT_PIPE_TIMEOUT_MS): Emulation? {
        val service = service ?: return null
        val pfd = try {
            service.openEmulationPipe(id)
        } catch (e: RemoteException) {
            Log.w(TAG, "openEmulationPipe failed", e)
            return null
        } ?: return null

        Log.i(TAG, "AIDL pipe opened for $id")

        return withTimeout(timeoutMs) {
            ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
                val bytes = input.readBytes()
                Log.i(TAG, "AIDL read ${bytes.size} bytes for $id")
                ProtoBuf.decodeFromByteArray(Emulation.serializer(), bytes)
            }
        }
    }

    fun sendEmulationInfo(id: String, info: EmulationInfo) {
        service?.sendEmulationInfo(id, EmulationInfoDto.fromStub(info))
    }

    fun sendIntermediate(id: String, intermediate: Intermediate) {
        service?.sendIntermediate(id, IntermediateDto.fromStub(intermediate))
    }

    fun sendAgentState(id: String, state: AgentState) {
        service?.sendAgentState(id, state.ordinal)
    }

    private fun bindIfNeeded(callback: IEmuAgentCallback, id: String) {
        if (connected.get()) return
        val intent = Intent().apply {
            component = ComponentName(
                PROVIDER_PACKAGE,
                PROVIDER_SERVICE
            )
        }
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                service = IEmuTransport.Stub.asInterface(binder)
                connected.set(true)
                deathRecipient = IBinder.DeathRecipient {
                    connected.set(false)
                    service = null
                    Log.w(TAG, "Binder died, will reconnect on next attempt")
                }.also { recipient ->
                    binder?.linkToDeath(recipient, 0)
                }
                runCatching { service?.registerAgent(id, callback) }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                connected.set(false)
                service = null
            }
        }
        connection = conn
        context.bindService(intent, conn, Context.BIND_AUTO_CREATE)
    }

    fun unbind() {
        connection?.let {
            runCatching { context.unbindService(it) }
        }
        deathRecipient?.let { recipient ->
            runCatching { service?.asBinder()?.unlinkToDeath(recipient, 0) }
        }
        deathRecipient = null
        connection = null
        service = null
        connected.set(false)
    }

    fun close() {
        unbind()
        scope.cancel()
    }

    companion object {
        private const val TAG = "AidlTransportClient"
        private const val PROVIDER_PACKAGE = "com.zhufucdev.motion_emulator"
        private const val PROVIDER_SERVICE = "com.zhufucdev.motion_emulator.provider.EmuTransportService"
        const val TRANSPORT_VERSION = 1
        const val DEFAULT_PIPE_TIMEOUT_MS = 10_000L
        const val DEFAULT_CONNECT_TIMEOUT_MS = 3_000L
        private const val CONNECT_POLL_INTERVAL_MS = 50L
    }
}

interface TransportConnection {
    val successful: Boolean
    fun close()
}