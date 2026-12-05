package app.zyne.mouse

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import app.zyne.mouse.data.DeviceMonitor
import app.zyne.mouse.data.RealZyneRepository
import app.zyne.mouse.data.ZyneRepository
import rikka.shizuku.Shizuku

class ZyneViewModel(app: Application) : AndroidViewModel(app) {
    private val monitor = DeviceMonitor(app).also { it.start() }

    val repo: ZyneRepository = RealZyneRepository(app, monitor.state)

    private val onBinder = Shizuku.OnBinderReceivedListener { repo.refreshEngine() }
    private val onDead = Shizuku.OnBinderDeadListener { repo.refreshEngine() }
    private val onPermission = Shizuku.OnRequestPermissionResultListener { _, _ -> repo.refreshEngine() }

    init {
        Shizuku.addBinderReceivedListenerSticky(onBinder)
        Shizuku.addBinderDeadListener(onDead)
        Shizuku.addRequestPermissionResultListener(onPermission)
    }

    override fun onCleared() {
        monitor.stop()
        Shizuku.removeBinderReceivedListener(onBinder)
        Shizuku.removeBinderDeadListener(onDead)
        Shizuku.removeRequestPermissionResultListener(onPermission)
    }
}
