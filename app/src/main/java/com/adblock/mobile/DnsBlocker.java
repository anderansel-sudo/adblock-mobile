package com.adblock.mobile;

import java.util.Set;
import java.util.HashSet;
import java.util.Arrays;

public class DnsBlocker {

    private static final Set<String> BLOCKED =
            new HashSet<>(Arrays.asList(

        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "adnxs.com",
        "adsrvr.org",
        "adform.net",
        "taboola.com",
        "outbrain.com",
        "unityads.unity3d.com",
        "applovin.com",
        "vungle.com",
        "ironsrc.com"

    ));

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
