package com.adblock.mobile;

public class DnsPacket {

    public static String extrairDominio(byte[] dados, int tamanho) {

        if (dados == null || tamanho < 29) {
            return null;
        }

        if ((dados[0] >> 4 & 0x0F) != 4) {
            return null;
        }

        int tamanhoIp = (dados[0] & 0x0F) * 4;

        if (tamanhoIp < 20 || tamanho < tamanhoIp + 20) {
            return null;
        }

        if ((dados[9] & 0xFF) != 17) {
            return null;
        }

        int posicao = tamanhoIp;

        int porta = ((dados[posicao + 2] & 0xFF) << 8)
                | (dados[posicao + 3] & 0xFF);

        if (porta != 53) {
            return null;
        }

        posicao += 8;

        if (posicao + 12 > tamanho) {
            return null;
        }

        posicao += 12;

        StringBuilder dominio = new StringBuilder();

        while (posicao < tamanho) {

            int parte = dados[posicao++] & 0xFF;

            if (parte == 0) {
                break;
            }

            if (parte > 63 || posicao + parte > tamanho) {
                return null;
            }

            if (dominio.length() > 0) {
                dominio.append(".");
            }

            for (int i = 0; i < parte; i++) {
                dominio.append((char) (dados[posicao++] & 0xFF));
            }
        }

        return dominio.length() == 0 ? null : dominio.toString();
    }
}
