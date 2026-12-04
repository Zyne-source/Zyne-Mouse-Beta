package app.zyne.mouse.data

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Deteksi mouse dan keyboard fisik yang benar-benar terhubung (USB OTG atau Bluetooth). Bagian ini nyata, bukan contoh. */
class DeviceMonitor(context: Context) {
    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as InputManager

    private val _state = MutableStateFlow(read())
    val state: StateFlow<DeviceState> = _state.asStateFlow()

    private val listener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) { _state.value = read() }
        override fun onInputDeviceRemoved(deviceId: Int) { _state.value = read() }
        override fun onInputDeviceChanged(deviceId: Int) { _state.value = read() }
    }

    fun start() {
        inputManager.registerInputDeviceListener(listener, null)
        _state.value = read()
    }

    fun stop() {
        inputManager.unregisterInputDeviceListener(listener)
    }

    private fun read(): DeviceState {
        var mouse = false
        var keyboard = false
        for (id in inputManager.inputDeviceIds) {
            val device = inputManager.getInputDevice(id) ?: continue
            if (device.isVirtual) continue
            val sources = device.sources
            if (sources and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE) mouse = true
            if (sources and InputDevice.SOURCE_KEYBOARD == InputDevice.SOURCE_KEYBOARD &&
                device.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
            ) keyboard = true
        }
        return DeviceState(mouse, keyboard)
    }
}
