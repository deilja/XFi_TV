package online.deilja.xfitv

import android.net.VpnService
import android.content.Intent
import android.os.IBinder

/**
 * Reserved integration point for a real TUN packet processor.
 * Deliberately does not establish a TUN interface or discard traffic.
 * A packet engine must be integrated and tested before enabling VPN mode.
 */
class XFiVpnService : VpnService() {
    override fun onBind(intent: Intent?): IBinder? = super.onBind(intent)
}
