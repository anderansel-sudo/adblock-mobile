package com.adblock.mobile;

import android.app.Activity;
import android.net.VpnService;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final int VPN_REQUEST = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 60, 40, 40);

        TextView titulo = new TextView(this);
        titulo.setText("ADBLOCK MOBILE");
        titulo.setTextSize(26);

        TextView descricao = new TextView(this);
        descricao.setText("Proteção contra anúncios");
        descricao.setTextSize(18);

        Button ativar = new Button(this);
        ativar.setText("ATIVAR PROTEÇÃO");

        Button desativar = new Button(this);
        desativar.setText("DESATIVAR PROTEÇÃO");

        ativar.setOnClickListener(v -> {

            Intent intent = VpnService.prepare(this);

            if (intent != null) {
                startActivityForResult(intent, VPN_REQUEST);
            } else {
                iniciarVpn();
            }
        });

        desativar.setOnClickListener(v -> {
            stopService(new Intent(this, BlockVpnService.class));
        });

        layout.addView(titulo);
        layout.addView(descricao);
        layout.addView(ativar);
        layout.addView(desativar);

        setContentView(layout);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == VPN_REQUEST && resultCode == RESULT_OK) {
            iniciarVpn();
        }
    }

    private void iniciarVpn() {

        Intent intent = new Intent(this, BlockVpnService.class);

        startService(intent);
    }
}
