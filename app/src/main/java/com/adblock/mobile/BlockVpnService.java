package com.adblock.mobile;

import android.net.VpnService;
import android.content.Intent;
import android.os.ParcelFileDescriptor;

public class BlockVpnService extends VpnService {

    private ParcelFileDescriptor vpnInterface;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (vpnInterface != null) {
            return START_STICKY;
        }

        try {
            Builder builder = new Builder();

            builder.setSession("AdBlock Mobile");
            builder.addAddress("10.0.0.2", 32);
            builder.addDnsServer("1.1.1.1");

            vpnInterface = builder.establish();

        } catch (Exception e) {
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
            e.printStackTrace();
        }
    }
}
