package com.example.factorypulseai;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Message;
import android.view.View;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private ProgressBar progressBar;
    private View dimOverlay;
    private TextView loadingText;

    // ✅ Handles file upload from WebView
    private ValueCallback<Uri[]> fileUploadCallback;
    private ActivityResultLauncher<Intent> filePickerLauncher;

    private static final String WEBSITE_URL =
            "https://6a1337bb25694a576a4bf24d--velvety-sorbet-6b11f6.netlify.app/";

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ✅ Step 1: Edge-to-edge
        EdgeToEdge.enable(this);

        // ✅ Step 2: Hide ActionBar
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // ✅ Step 3: True fullscreen
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );

        setContentView(R.layout.activity_main);

        // ✅ Step 4: Initialize views
        webView     = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progressBar);
        dimOverlay  = findViewById(R.id.dimOverlay);
        loadingText = findViewById(R.id.loadingText);

        // ✅ Step 5: Register file picker BEFORE using it
        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (fileUploadCallback == null) return;

                    Uri[] results = null;
                    if (result.getResultCode() == Activity.RESULT_OK
                            && result.getData() != null) {
                        // Multiple files selected
                        if (result.getData().getClipData() != null) {
                            int count = result.getData().getClipData().getItemCount();
                            results = new Uri[count];
                            for (int i = 0; i < count; i++) {
                                results[i] = result.getData()
                                        .getClipData().getItemAt(i).getUri();
                            }
                        } else if (result.getData().getData() != null) {
                            // Single file selected
                            results = new Uri[]{result.getData().getData()};
                        }
                    }
                    // ✅ Return result to WebView (null = user cancelled)
                    fileUploadCallback.onReceiveValue(results);
                    fileUploadCallback = null;
                }
        );

        // ✅ Step 6: Configure WebSettings
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setTextZoom(100);
        webSettings.setBuiltInZoomControls(false);
        webSettings.setDisplayZoomControls(false);
        webSettings.setSupportZoom(true);
        webSettings.setSupportMultipleWindows(true);
        webSettings.setJavaScriptCanOpenWindowsAutomatically(true);
        webSettings.setCacheMode(WebSettings.LOAD_DEFAULT);
        webSettings.setMediaPlaybackRequiresUserGesture(false);
        webSettings.setAllowFileAccess(true);         // ✅ Required for file upload
        webSettings.setAllowContentAccess(true);      // ✅ Required for file upload
        webSettings.setMixedContentMode(
                WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        webSettings.setUserAgentString(
                "Mozilla/5.0 (Linux; Android 10; Pixel 6) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/114.0.0.0 Mobile Safari/537.36"
        );

        // ✅ Step 7: WebViewClient
        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(WebView view,
                                                    WebResourceRequest request) {
                view.loadUrl(request.getUrl().toString());
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                dimOverlay.setVisibility(View.GONE);
                progressBar.setVisibility(View.GONE);
                loadingText.setVisibility(View.GONE);

                // ✅ Remove tap delay — instant button response
                view.evaluateJavascript(
                        "(function() {" +
                                "  var style = document.createElement('style');" +
                                "  style.innerHTML = '* {" +
                                "    -webkit-tap-highlight-color: rgba(0,0,0,0) !important;" +
                                "    touch-action: manipulation !important;" +
                                "  }';" +
                                "  document.head.appendChild(style);" +
                                "})()", null
                );
            }
        });

        // ✅ Step 8: WebChromeClient with full file upload + popup support
        webView.setWebChromeClient(new WebChromeClient() {

            // ✅ THIS IS THE KEY METHOD — handles CSV and all file types
            @Override
            public boolean onShowFileChooser(WebView webView,
                                             ValueCallback<Uri[]> filePathCallback,
                                             FileChooserParams fileChooserParams) {
                // Cancel any previous pending callback
                if (fileUploadCallback != null) {
                    fileUploadCallback.onReceiveValue(null);
                    fileUploadCallback = null;
                }

                fileUploadCallback = filePathCallback;

                // ✅ Build intent that accepts ALL file types especially CSV
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");

                // ✅ Explicit MIME types — forces CSV to be selectable
                String[] mimeTypes = {
                        "text/csv",
                        "text/comma-separated-values",
                        "application/csv",
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "text/plain",
                        "*/*"
                };
                intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
                intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);

                try {
                    filePickerLauncher.launch(intent);
                } catch (Exception e) {
                    // Fallback if main intent fails
                    Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                    fallback.addCategory(Intent.CATEGORY_OPENABLE);
                    fallback.setType("*/*");
                    fallback.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    filePickerLauncher.launch(fallback);
                }
                return true;
            }

            // ✅ Handles Login/Register popups and new tab links
            @SuppressLint("SetJavaScriptEnabled")
            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog,
                                          boolean isUserGesture,
                                          Message resultMsg) {
                WebView popupWebView = new WebView(MainActivity.this);
                WebSettings popupSettings = popupWebView.getSettings();
                popupSettings.setJavaScriptEnabled(true);
                popupSettings.setDomStorageEnabled(true);
                popupSettings.setUseWideViewPort(true);
                popupSettings.setLoadWithOverviewMode(true);
                popupSettings.setTextZoom(100);
                popupSettings.setAllowFileAccess(true);
                popupSettings.setAllowContentAccess(true);
                popupSettings.setMixedContentMode(
                        WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
                popupSettings.setUserAgentString(
                        "Mozilla/5.0 (Linux; Android 10; Pixel 6) " +
                                "AppleWebKit/537.36 (KHTML, like Gecko) " +
                                "Chrome/114.0.0.0 Mobile Safari/537.36"
                );
                popupWebView.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v,
                                                            WebResourceRequest request) {
                        webView.loadUrl(request.getUrl().toString());
                        return true;
                    }
                });
                WebView.WebViewTransport transport =
                        (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(popupWebView);
                resultMsg.sendToTarget();
                return true;
            }

            // ✅ Loading progress overlay
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100) {
                    dimOverlay.setVisibility(View.VISIBLE);
                    progressBar.setVisibility(View.VISIBLE);
                    loadingText.setVisibility(View.VISIBLE);
                    loadingText.setText(
                            String.format(java.util.Locale.getDefault(),
                                    "Loading... %d%%", newProgress)
                    );
                } else {
                    dimOverlay.setVisibility(View.GONE);
                    progressBar.setVisibility(View.GONE);
                    loadingText.setVisibility(View.GONE);
                }
            }
        });

        // ✅ Step 9: Load website
        webView.loadUrl(WEBSITE_URL);

        // ✅ Step 10: Modern back button handler
        getOnBackPressedDispatcher().addCallback(this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (webView.canGoBack()) {
                            webView.goBack();
                        } else {
                            finish();
                        }
                    }
                });
    }

    // ✅ Re-apply fullscreen when returning from notification shade
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            );
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        webView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        webView.onPause();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}