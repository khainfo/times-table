package my.kids.timestables;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.webkit.DownloadListener;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import java.util.Locale;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Thin shell: loads the lessons from the web so they update without reinstalling. */
public class MainActivity extends Activity {

    private static final String URL = "https://khainfo.github.io/times-table/";
    private static final String OFFLINE_COPY = "file:///android_asset/index.html";
    private static final int BG = Color.rgb(255, 248, 225);

    private WebView web;
    private boolean usingOfflineCopy;
    private TextToSpeech tts;
    private boolean ttsReady;

    /** Lets the page use the phone's own voice: WebView has no speechSynthesis. */
    public class Voice {
        @JavascriptInterface
        public boolean ready() { return ttsReady; }

        @JavascriptInterface
        public void speak(String text, String lang, float rate, float pitch) {
            speakWith(text, lang, rate, pitch, "");
        }

        /** Same as speak, using the voice with this name when it exists (from voices()). */
        @JavascriptInterface
        public void speakWith(String text, String lang, float rate, float pitch, String voiceName) {
            if (!ttsReady || text == null) return;
            Locale want = "ms".equals(lang) ? new Locale("ms", "MY") : "zh".equals(lang) ? Locale.SIMPLIFIED_CHINESE : Locale.US;
            int ok = tts.setLanguage(want);
            if (ok < 0 && "ms".equals(lang)) ok = tts.setLanguage(new Locale("id", "ID"));
            if (ok < 0 && "zh".equals(lang)) ok = tts.setLanguage(Locale.CHINESE);
            if (ok < 0 && "zh".equals(lang)) ok = tts.setLanguage(Locale.TRADITIONAL_CHINESE);
            if (ok < 0) tts.setLanguage(Locale.US);
            if (voiceName != null && voiceName.length() > 0 && Build.VERSION.SDK_INT >= 21) {
                try {
                    for (android.speech.tts.Voice v : tts.getVoices()) {
                        if (voiceName.equals(v.getName())) { tts.setVoice(v); break; }
                    }
                } catch (Exception e) { /* keep the default voice */ }
            }
            tts.setSpeechRate(rate);
            tts.setPitch(pitch);
            if (Build.VERSION.SDK_INT >= 21) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tt");
        }

        /** Installed voices for "ms", "en" or "zh" (Mandarin) as JSON: [{"n":name,"c":country,"net":needsInternet}]. */
        @JavascriptInterface
        public String voices(String lang) {
            StringBuilder sb = new StringBuilder("[");
            if (!ttsReady || Build.VERSION.SDK_INT < 21) return "[]";
            try {
                java.util.Set<android.speech.tts.Voice> all = tts.getVoices();
                String[] langs = "ms".equals(lang) ? new String[] {"ms", "msa", "zsm"} : "zh".equals(lang) ? new String[] {"zh", "zho", "chi", "cmn"} : new String[] {"en", "eng"};
                for (int pass = 0; pass < 2 && sb.length() == 1; pass++) {
                    if (pass == 1 && "ms".equals(lang)) langs = new String[] {"id", "in", "ind"};
                    else if (pass == 1) break;
                    for (android.speech.tts.Voice v : all) {
                        Locale l = v.getLocale();
                        String lg = l.getLanguage(), c = l.getCountry();
                        boolean match = false;
                        for (String x : langs) if (x.equals(lg)) match = true;
                        if (!match) continue;
                        if ("en".equals(lang) && !(c.equals("US") || c.equals("GB") || c.equals("AU") || c.equals("IN"))) continue;
                        if ("zh".equals(lang) && (c.equals("HK") || c.equals("MO") || "yue".equals(l.getVariant()))) continue; // Cantonese
                        if (v.getFeatures() != null && v.getFeatures().contains("notInstalled")) continue;
                        if (sb.length() > 1) sb.append(',');
                        sb.append("{\"n\":\"").append(v.getName().replace("\"", "").replace("\\", ""))
                          .append("\",\"c\":\"").append(c).append("\",\"net\":").append(v.isNetworkConnectionRequired()).append('}');
                    }
                }
            } catch (Exception e) { return "[]"; }
            return sb.append(']').toString();
        }

        /** Installed app version, e.g. "2.7". */
        @JavascriptInterface
        public String appVersion() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
            catch (Exception e) { return ""; }
        }

        /** Opens a link (such as the newest APK) in the phone's browser. */
        @JavascriptInterface
        public void openUrl(String url) { openExternal(url); }

        @JavascriptInterface
        public void stop() { if (tts != null) tts.stop(); }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        web.setBackgroundColor(BG);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) { ttsReady = status == TextToSpeech.SUCCESS; }
        });
        web.addJavascriptInterface(new Voice(), "AndroidVoice");
        s.setCacheMode(WebSettings.LOAD_NO_CACHE); // always fetch the newest lessons; the page's service worker handles offline
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url != null && url.contains(".apk")) { openExternal(url); return true; }
                return false;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame()) loadOffline();
            }

            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest req, android.webkit.WebResourceResponse res) {
                if (req.isForMainFrame() && res.getStatusCode() >= 400) loadOffline();
            }

            @SuppressWarnings("deprecation")
            @Override
            public void onReceivedError(WebView view, int code, String desc, String failingUrl) {
                if (failingUrl != null && failingUrl.startsWith(URL)) loadOffline();
            }
        });
        web.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String ua, String cd, String mime, long len) { openExternal(url); }
        });
        setContentView(web);

        if (Build.VERSION.SDK_INT >= 23) {
            getWindow().setStatusBarColor(BG);
            getWindow().setNavigationBarColor(BG);
            web.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        web.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(),
                        in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
                return in.consumeSystemWindowInsets();
            }
        });

        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl(URL + "?t=" + System.currentTimeMillis());
    }

    private void openExternal(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) { /* no browser */ }
    }

    private void loadOffline() {
        if (usingOfflineCopy) return;
        usingOfflineCopy = true;
        web.loadUrl(OFFLINE_COPY);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (tts != null) tts.stop();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
