package com.adblock.mobile;

import java.util.Set;
import java.util.HashSet;

public class DnsBlocker {

    private static final Set<String> BLOCKED = new HashSet<>();

    static {
        BLOCKED.add("doubleclick.net");
        BLOCKED.add("googlesyndication.com");
        BLOCKED.add("googleadservices.com");
        BLOCKED.add("adnxs.com");
        BLOCKED.add("adsrvr.org");
        BLOCKED.add("adform.net");
        BLOCKED.add("taboola.com");
        BLOCKED.add("outbrain.com");
        BLOCKED.add("applovin.com");
        BLOCKED.add("vungle.com");
        BLOCKED.add("ironsrc.com");
    }

    public static boolean bloquear(String dominio) {

        if (dominio == null) {
            return false;
        }

        dominio = dominio.toLowerCase().trim();

        for (String site : BLOCKED) {

            if (dominio.equals(site) ||
                dominio.endsWith("." + site)) {

                return true;
            }
        }

        return false;
    }
}
