package com.ansub.tvhome;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Timer;
import java.util.TimerTask;

// Asks ChatGPT. Only the words the TV already turned into text are sent; the microphone audio goes
// to the TV's own speech recognition, which may pass it to its maker, not to this app.
final class Chat {
    static final String BASE = "https://api.openai.com/v1";
    static final String MODEL = "gpt-4o-mini";
    // The key only ever travels to a host named here. The check sits at the place that sends it,
    // so a stored address written by anything else still cannot take the key off the TV.
    private static final String[] HOSTS = {"api.openai.com", "opencode.ai"};
    private static final long TOTAL_MS = 60000; // whole request, not just one read
    private static final int MAX_BODY = 200000; // far more than any answer to a child needs
    private static final String SYSTEM =
            "You are a warm, curious teacher talking with a young child. Answer in two or three "
          + "short sentences, in simple words, and end with one small question back. If a question "
          + "is not suitable for a child, gently steer to something else.";

    private Chat() {}

    // A provider saying no is a different problem from a dead network, so the number travels with it
    // and the screen can say who is able to fix it.
    static final class Refused extends Exception {
        final int code;

        Refused(int code) {
            super("the AI service said " + code);
            this.code = code;
        }
    }

    // Some providers report an account with no credit as 429, the same number as "slow down", and
    // the two need different words on screen: wait a minute, or ask a grown-up to top up.
    private static int refusedCode(HttpURLConnection c, int code) {
        if (code != 429) return code;
        try (Reader r = new InputStreamReader(c.getErrorStream(), "UTF-8")) {
            StringBuilder text = new StringBuilder();
            char[] buf = new char[512];
            int n;
            // A single read can return part of the body, and the marker sits well inside it, so keep
            // reading until it is found or the small cap is reached.
            while (text.length() < 2048 && (n = r.read(buf)) != -1) text.append(buf, 0, n);
            return text.indexOf("insufficient_quota") >= 0 ? 402 : code;
        } catch (Exception e) {
            return code; // an unreadable body leaves the original number, which still says something
        }
    }

    static boolean trusted(String base) {
        try {
            java.net.URI u = java.net.URI.create(base.trim());
            // https only, and the host must match exactly: a lookalike subdomain is still someone else.
            if (!"https".equalsIgnoreCase(u.getScheme())) return false;
            // A port other than the default would carry the key to whatever is listening there.
            if (u.getPort() != -1 && u.getPort() != 443) return false;
            String host = u.getHost();
            if (host == null) return false;
            for (String h : HOSTS) if (host.equalsIgnoreCase(h)) return true;
        } catch (Exception e) {
            android.util.Log.w("tvhome", "unreadable AI address: " + e);
        }
        return false;
    }

    // turns: [{"role":"user","content":"..."}, ...], oldest first. Throws on any failure.
    // base and model come from the install (an OpenAI key, or another provider's key and model).
    static String reply(String key, String base, String model, JSONArray turns) throws Exception {
        base = base.trim();
        if (!trusted(base)) throw new IllegalStateException("that address is not allowed");
        JSONArray messages = new JSONArray();
        messages.put(new JSONObject().put("role", "system").put("content", SYSTEM));
        for (int i = 0; i < turns.length(); i++) messages.put(turns.getJSONObject(i));

        JSONObject body = new JSONObject()
                .put("model", model)
                .put("messages", messages)
                // Kept short so a child can follow it and it fits the Ask screen's lines.
                .put("max_tokens", 220)
                .put("temperature", 0.7);

        String url = base.replaceAll("/+$", "") + "/chat/completions";
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        // The read loop cannot bound the whole call: getResponseCode and a server that trickles its
        // headers each get their own read timeout, so a watchdog is what ends a request that never does.
        Timer watchdog = new Timer(true);
        watchdog.schedule(new TimerTask() {
            @Override public void run() { c.disconnect(); }
        }, TOTAL_MS);
        try {
            c.setRequestMethod("POST");
            // A redirect would carry the Authorization header to a host nobody checked.
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("Authorization", "Bearer " + key);
            try (OutputStream out = c.getOutputStream()) {
                out.write(body.toString().getBytes("UTF-8"));
            }
            int code = c.getResponseCode();
            if (code != 200) throw new Refused(refusedCode(c, code));
            StringBuilder sb = new StringBuilder();
            // Read in chunks rather than by line: the size cap must trip before one huge line has
            // been buffered whole. The watchdog ends a reply that trickles past the deadline.
            try (Reader r = new InputStreamReader(c.getInputStream(), "UTF-8")) {
                char[] buf = new char[8192];
                int n;
                while ((n = r.read(buf)) != -1) {
                    sb.append(buf, 0, n);
                    if (sb.length() > MAX_BODY) throw new java.io.IOException("the answer was too long");
                }
            }
            String answer = new JSONObject(sb.toString()).getJSONArray("choices")
                    .getJSONObject(0).getJSONObject("message").getString("content").trim();
            if (answer.isEmpty()) throw new IllegalStateException("the AI service sent an empty answer");
            return answer;
        } finally {
            watchdog.cancel();
            c.disconnect();
        }
    }
}
