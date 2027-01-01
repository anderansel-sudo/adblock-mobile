package com.adblock.mobile;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class DnsBlocker {

    private static final Set<String> BLOCKED = new HashSet<>();

    public static synchronized void carregar(Context context) {
        BLOCKED.clear();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        context.getAssets().open("ads_blocklist.txt"),
                        StandardCharsets.UTF_8))) {

            String linha;

            while ((linha = reader.readLine()) != null) {
                linha = linha.trim().toLowerCase(Locale.ROOT);

                if (!linha.isEmpty() && !linha.startsWith("#")) {
                    BLOCKED.add(linha);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static synchronized boolean bloquear(String dominio) {
        if (dominio == null) {
            return false;
        }

        dominio = dominio.trim().toLowerCase(Locale.ROOT);

        for (String site : BLOCKED) {
            if (dominio.equals(site) ||
                    dominio.endsWith("." + site)) {
                return true;
            }
        }

        return false;
    }
}
