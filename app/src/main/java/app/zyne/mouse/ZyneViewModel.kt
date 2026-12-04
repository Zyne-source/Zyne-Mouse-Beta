package app.zyne.mouse

import android.app.Application
import android.os.Process
import androidx.lifecycle.AndroidViewModel
import app.zyne.mouse.data.DeviceMonitor
import app.zyne.mouse.data.FakeZyneRepository
import app.zyne.mouse.data.ZyneRepository

class ZyneViewModel(app: Application) : AndroidViewModel(app) {
    private val monitor = DeviceMonitor(app).also { it.start() }

    val repo: ZyneRepository = FakeZyneRepository(
        devices = monitor.state,
        processId = Process.myPid(),
        processUid = Process.myUid(),
    )

    override fun onCleared() {
        monitor.stop()
    }
}
