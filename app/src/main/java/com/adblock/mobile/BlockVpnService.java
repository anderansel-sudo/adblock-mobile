package com.adblock.mobile;

import android.net.VpnService;
import android.content.Intent;
import android.os.ParcelFileDescriptor;
import android.util.Log;

public class BlockVpnService extends VpnService {

    private ParcelFileDescriptor vpnInterface;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (vpnInterface != null) {
            return START_NOT_STICKY;
        }

        try {
            Builder builder = new Builder();

            builder.setSession("AdBlock Mobile");

            builder.addAddress("10.0.0.2", 32);

            builder.addDnsServer("10.0.0.1");

            builder.addRoute("10.0.0.1", 32);

            vpnInterface = builder.establish();

            if (vpnInterface == null) {
                stopSelf();
            }

        } catch (Exception e) {
            Log.e("AdBlock", "Erro ao iniciar VPN", e);
            stopSelf();
        }

        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        try {
            if (vpnInterface != null) {
                vpnInterface.close();
                vpnInterface = null;
            }
        } catch (Exception e) {
            Log.e("AdBlock", "Erro ao fechar VPN", e);
        }
    }
}
