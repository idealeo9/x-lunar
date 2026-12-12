package com.xlunar.app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Network-level ad/tracker/popup filter. Pure Java (no Android deps) so it can be unit tested.
 *
 * Design: block-list first, allow-list always wins. Unknown hosts pass, so streaming embeds and
 * their CDNs keep working. We never use the iframe "sandbox" attribute, which many embed players
 * detect and refuse to play under.
 */
public final class AdBlocker {
    private final Set<String> blocked = new HashSet<>();
    private final Set<String> allowed = new HashSet<>();
    private final Set<String> externalOk = new HashSet<>();

    private static final String[] AD_LABELS = {
        "ads", "adserver", "adservice", "adsrv", "banners", "popads", "tracking", "telemetry"
    };
    private static final String[] AD_PATHS = {
        "/pagead/", "/adserver/", "/popunder", "/popads", "/ads/show", "/banners/", "adsbygoogle"
    };

    public void loadBlocked(InputStream in) throws IOException { load(in, blocked); }
    public void loadAllowed(InputStream in) throws IOException { load(in, allowed); }
    public void loadExternalOk(InputStream in) throws IOException { load(in, externalOk); }

    private static void load(InputStream in, Set<String> into) throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim().toLowerCase(Locale.ROOT);
                if (line.isEmpty() || line.startsWith("#")) continue;
                into.add(line);
            }
        }
    }

    static String hostOf(String url) {
        try {
            String h = new URI(url).getHost();
            return h == null ? null : h.toLowerCase(Locale.ROOT);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean inSet(Set<String> set, String host) {
        for (String h = host; h != null; ) {
            if (set.contains(h)) return true;
            int i = h.indexOf('.');
            h = i < 0 ? null : h.substring(i + 1);
        }
        return false;
    }

    /** True if this subresource/frame request should be dropped. */
    public boolean shouldBlock(String url) {
        if (url == null) return false;
        String lower = url.toLowerCase(Locale.ROOT);
        if (!(lower.startsWith("http://") || lower.startsWith("https://")
                || lower.startsWith("ws://") || lower.startsWith("wss://"))) return false;
        String host = hostOf(url);
        if (host == null) return false;
        if (inSet(allowed, host)) return false;
        if (inSet(blocked, host)) return true;
        String first = host.contains(".") ? host.substring(0, host.indexOf('.')) : host;
        for (String l : AD_LABELS) if (first.equals(l)) return true;
        for (String p : AD_PATHS) if (lower.contains(p)) return true;
        return false;
    }

    /** True if the user may leave the app to this host in the external browser. */
    public boolean isExternalLinkAllowed(String url) {
        String host = hostOf(url);
        return host != null && inSet(externalOk, host);
    }

    public boolean isAppOrigin(String url) {
        return "localhost".equals(hostOf(url));
    }
}
