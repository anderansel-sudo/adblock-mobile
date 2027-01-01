package com.adblock.mobile;

import android.net.VpnService;
import android.content.Intent;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class BlockVpnService extends VpnService {

    private static final String TAG = "AdBlock";

    private ParcelFileDescriptor vpnInterface;
    private Thread vpnThread;
    private volatile boolean running = false;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (running) {
            return START_NOT_STICKY;
        }

        DnsBlocker.carregar(this);

        try {
            Builder builder = new Builder();

            builder.setSession("AdBlock Mobile");
            builder.setMtu(1500);
            builder.addAddress("10.0.0.2", 32);
            builder.addDnsServer("10.0.0.1");
            builder.addRoute("10.0.0.1", 32);

            vpnInterface = builder.establish();

            if (vpnInterface == null) {
                Log.e(TAG, "Não foi possível estabelecer a VPN");
                stopSelf();
                return START_NOT_STICKY;
            }

            running = true;
            vpnThread = new Thread(this::processarPacotes);
            vpnThread.start();

        } catch (Exception e) {
            Log.e(TAG, "Erro ao iniciar VPN", e);
            stopSelf();
        }

        return START_NOT_STICKY;
    }

    private void processarPacotes() {

        byte[] buffer = new byte[32767];

        try {
            FileInputStream entrada =
                    new FileInputStream(vpnInterface.getFileDescriptor());

            FileOutputStream saida =
                    new FileOutputStream(vpnInterface.getFileDescriptor());

            while (running) {

                int tamanho = entrada.read(buffer);

                if (tamanho <= 0) {
                    continue;
                }

                byte[] resposta = processarPacote(buffer, tamanho);

                if (resposta != null) {
                    saida.write(resposta);
                    saida.flush();
                }
            }

        } catch (IOException e) {
            if (running) {
                Log.e(TAG, "Erro ao processar pacotes", e);
            }
        }
    }

    private byte[] processarPacote(byte[] pacote, int tamanho) {

        if (tamanho < 28) {
            return null;
        }

        int versao = (pacote[0] >> 4) & 15;
        int ipHeader = (pacote[0] & 15) * 4;

        if (versao != 4 || ipHeader < 20 ||
                tamanho < ipHeader + 8) {
            return null;
        }

        // Aceitar somente UDP
        if ((pacote[9] & 255) != 17) {
            return null;
        }

        // Ignorar pacotes fragmentados
        int fragmento = ((pacote[6] & 255) << 8)
                | (pacote[7] & 255);

        if ((fragmento & 0x3FFF) != 0) {
            return null;
        }

        int portaDestino =
                ((pacote[ipHeader + 2] & 255) << 8)
                | (pacote[ipHeader + 3] & 255);

        if (portaDestino != 53) {
            return null;
        }

        int tamanhoDns = tamanho - ipHeader - 8;

        if (tamanhoDns < 12) {
            return null;
        }

        byte[] consulta = new byte[tamanhoDns];

        System.arraycopy(
                pacote,
                ipHeader + 8,
                consulta,
                0,
                tamanhoDns
        );

        try {
            byte[] dns = DnsServer.processar(consulta, this);

            if (dns == null) {
                return null;
            }

            return criarResposta(pacote, ipHeader, dns);

        } catch (Exception e) {
            Log.e(TAG, "Erro DNS", e);
            return null;
        }
    }

    private byte[] criarResposta(
            byte[] original,
            int ipHeader,
            byte[] dns) {

        int tamanhoUdp = 8 + dns.length;
        int tamanhoIp = ipHeader + tamanhoUdp;

        byte[] resposta = new byte[tamanhoIp];

        System.arraycopy(original, 0, resposta, 0, ipHeader);

        // Inverter endereços IP
        for (int i = 0; i < 4; i++) {
            resposta[12 + i] = original[16 + i];
            resposta[16 + i] = original[12 + i];
        }

        // Inverter portas UDP
        resposta[ipHeader] = original[ipHeader + 2];
        resposta[ipHeader + 1] = original[ipHeader + 3];
        resposta[ipHeader + 2] = original[ipHeader];
        resposta[ipHeader + 3] = original[ipHeader + 1];

        resposta[ipHeader + 4] = (byte) (tamanhoUdp >> 8);
        resposta[ipHeader + 5] = (byte) tamanhoUdp;

        // Checksum UDP zero é permitido em IPv4
        resposta[ipHeader + 6] = 0;
        resposta[ipHeader + 7] = 0;

        System.arraycopy(
                dns, 0,
                resposta, ipHeader + 8,
                dns.length
        );

        // Atualizar tamanho do pacote IP
        resposta[2] = (byte) (tamanhoIp >> 8);
        resposta[3] = (byte) tamanhoIp;

        // Recalcular checksum IP
        resposta[10] = 0;
        resposta[11] = 0;

        int soma = 0;

        for (int i = 0; i < ipHeader; i += 2) {
            soma += ((resposta[i] & 255) << 8)
                    | (resposta[i + 1] & 255);
        }

        while ((soma >> 16) != 0) {
            soma = (soma & 65535) + (soma >> 16);
        }

        int checksum = (~soma) & 65535;

        resposta[10] = (byte) (checksum >> 8);
        resposta[11] = (byte) checksum;

        return resposta;
    }

    @Override
    public void onDestroy() {

        running = false;

        try {
            if (vpnInterface != null) {
                vpnInterface.close();
                vpnInterface = null;
            }
        } catch (IOException e) {
            Log.e(TAG, "Erro ao fechar VPN", e);
        }

        super.onDestroy();
    }
}
