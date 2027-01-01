package com.adblock.mobile;

import android.net.VpnService;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;

public class DnsServer {

    private static final String DNS = "1.1.1.1";
    private static final int PORTA = 53;

    public static byte[] processar(
            byte[] consulta,
            VpnService vpn) throws IOException {

        if (consulta == null || consulta.length < 17) {
            return null;
        }

        int flags = ((consulta[2] & 255) << 8)
                | (consulta[3] & 255);

        if ((flags & 0x8000) != 0) {
            return null;
        }

        String dominio = extrairNome(consulta);

        if (dominio == null) {
            return null;
        }

        if (DnsBlocker.bloquear(dominio)) {
            return respostaBloqueada(consulta);
        }

        return encaminhar(consulta, vpn);
    }

    private static String extrairNome(byte[] dados) {

        int posicao = 12;
        StringBuilder nome = new StringBuilder();

        while (posicao < dados.length) {

            int tamanho = dados[posicao++] & 255;

            if (tamanho == 0) {
                break;
            }

            if (tamanho > 63 ||
                    posicao + tamanho > dados.length) {
                return null;
            }

            if (nome.length() > 0) {
                nome.append(".");
            }

            for (int i = 0; i < tamanho; i++) {
                int caractere = dados[posicao++] & 255;

                if (caractere > 127) {
                    return null;
                }

                nome.append((char) caractere);
            }
        }

        if (posicao + 4 > dados.length) {
            return null;
        }

        return nome.length() == 0
                ? null
                : nome.toString().toLowerCase(Locale.ROOT);
    }

    private static byte[] respostaBloqueada(byte[] consulta) {

        byte[] resposta = Arrays.copyOf(consulta, consulta.length);

        int flags = ((consulta[2] & 255) << 8)
                | (consulta[3] & 255);

        flags = (flags & 0x0100) | 0x8083;

        resposta[2] = (byte) (flags >> 8);
        resposta[3] = (byte) flags;

        Arrays.fill(resposta, 6, 12, (byte) 0);

        return resposta;
    }

    private static byte[] encaminhar(
            byte[] consulta,
            VpnService vpn) throws IOException {

        try (DatagramSocket socket = new DatagramSocket()) {

            if (!vpn.protect(socket)) {
                throw new IOException("Falha ao proteger DNS");
            }

            socket.setSoTimeout(5000);

            InetAddress servidor = InetAddress.getByName(DNS);

            DatagramPacket envio = new DatagramPacket(
                    consulta,
                    consulta.length,
                    servidor,
                    PORTA
            );

            socket.send(envio);

            byte[] buffer = new byte[4096];

            DatagramPacket recebimento =
                    new DatagramPacket(buffer, buffer.length);

            socket.receive(recebimento);

            if (!recebimento.getAddress().equals(servidor)
                    || recebimento.getPort() != PORTA
                    || recebimento.getLength() < 12) {
                throw new IOException("Resposta DNS inválida");
            }

            byte[] resposta = Arrays.copyOf(
                    recebimento.getData(),
                    recebimento.getLength()
            );

            if (resposta[0] != consulta[0]
                    || resposta[1] != consulta[1]) {
                throw new IOException("Identificador DNS diferente");
            }

            return resposta;

        } catch (SocketTimeoutException e) {
            return null;
        }
    }
}
