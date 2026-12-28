package com.bryceyoder.lido;

import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceError;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {
    private String domain;
    private String sessionToken;
    private WebView webView;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            this.domain = extras.getString("domain");
            if (extras.getString("sessionToken") != null) {
                this.sessionToken = extras.getString("sessionToken");
            }
        }

        OnBackPressedCallback onBackPressed = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {}
        };
        getOnBackPressedDispatcher().addCallback(this, onBackPressed);

        setContentView(R.layout.activity_main);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (this.webView != null) {
            return;
        }

        this.webView = findViewById(R.id.main_webview);
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setMediaPlaybackRequiresUserGesture(false);

        // Since this is supposed to be a generic app for any Lido deployment,
        // we don't assume that they've deployed SSL. Intercept any http:// requests and
        // rewrite them to https://. Also, ignore certificate errors.
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                Toast.makeText(MainActivity.this,
                        error.getDescription() + " (" + error.getErrorCode() + ")",
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError er) {
                handler.proceed();
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("http://")) {
                    url = url.replace("http://", "https://");
                    view.loadUrl(url);
                    return true;
                }
                return false;
            }
        });

        if (this.sessionToken != null) {
            CookieManager.getInstance().setCookie("https://" + domain, "__Secure-next-auth.session-token=" + sessionToken + ";secure");
        }

        // Using 720p as a base with scale at 80,
        // determine what scale should be for current resolution
        DisplayMetrics metrics = getResources().getDisplayMetrics();

        int height = metrics.heightPixels;
        double multiplier = (height / 720.0);
        double scale = 80 * multiplier;

        webView.getSettings().setLoadWithOverviewMode(true);
        webView.setInitialScale((int)scale);

        webView.loadUrl("https://" + this.domain);
    }
}
