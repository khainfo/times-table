package my.kids.timestables;

import android.app.Activity;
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
            if (!ttsReady || text == null) return;
            Locale want = "ms".equals(lang) ? new Locale("ms", "MY") : Locale.US;
            int ok = tts.setLanguage(want);
            if (ok < 0 && "ms".equals(lang)) ok = tts.setLanguage(new Locale("id", "ID"));
            if (ok < 0) tts.setLanguage(Locale.US);
            tts.setSpeechRate(rate);
            tts.setPitch(pitch);
            if (Build.VERSION.SDK_INT >= 21) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tt");
        }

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
