package com.katcha.andsdk;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;


import java.io.IOException;
import java.io.Serializable;
import java.net.HttpURLConnection;
import java.net.URL;

public class KatchaDialog extends DialogFragment {
    Activity activity;
    View rootView;
    ImageView ivClose;
    WebView webMain;
    ProgressBar progressBar;
    KatchaListener katchaListener;
    ResponseCodeListener responseCodeListener = null;
    TimeoutCallback timeoutCallback = null;
    public long timeoutDuration = 0;
    public String siteKey;
    public String domain;

    public String challengeUrl = "";
    public String theme = "";
    public String bgColor = "";

    private final Handler timeoutHandler = new Handler(Looper.getMainLooper());

    public static final String KATCHA_LISTENER_TAG = "katcha_listener";
    public static final String TIMEOUT_CALLBACK_TAG = "timeout_callback";
    public static final String TIMEOUT_DURATION_TAG = "timeout_duration";
    public static final String RESPONSE_CODE_LISTENER_TAG = "response_code_listener";
    public static final String KATCHA_CHALLENGE_KEY_TAG = "challenge_key";
    public static final String KATCHA_SITE_KEY_TAG = "site_key";
    public static final String KATCHA_DOMAIN_TAG = "domain";
    public static final String KATCHA_THEME_TAG = "theme";
    public static final String KATCHA_BG_COLOR_TAG = "bg_color";

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null)
        {
            int width = ViewGroup.LayoutParams.MATCH_PARENT;
            int height = ViewGroup.LayoutParams.MATCH_PARENT;
            dialog.getWindow().setLayout(width, height);
            dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        Bundle bundle = getArguments();
        katchaListener = (KatchaListener) bundle.getSerializable(KATCHA_LISTENER_TAG);
        if(bundle.containsKey(TIMEOUT_CALLBACK_TAG)){
            timeoutCallback = (TimeoutCallback) bundle.getSerializable(TIMEOUT_CALLBACK_TAG);
        }
        if(bundle.containsKey(RESPONSE_CODE_LISTENER_TAG)){
            responseCodeListener = (ResponseCodeListener) bundle.getSerializable(RESPONSE_CODE_LISTENER_TAG);
        }
        timeoutDuration = bundle.getLong(TIMEOUT_DURATION_TAG);

        challengeUrl = bundle.getString(KATCHA_CHALLENGE_KEY_TAG);
        siteKey = bundle.getString(KATCHA_SITE_KEY_TAG);
        domain = bundle.getString(KATCHA_DOMAIN_TAG);
        theme = bundle.getString(KATCHA_THEME_TAG,"");
        bgColor = bundle.getString(KATCHA_BG_COLOR_TAG,"");

        activity = getActivity();
        rootView = inflater.inflate(R.layout.katcha_fragment, container, false);
        webMain = rootView.findViewById(R.id.webMain);
        progressBar = rootView.findViewById(R.id.progressBar);
        ivClose = rootView.findViewById(R.id.ivClose);
        setupWebView();

        ivClose.setOnClickListener(v -> {
            dismiss();
        });
        return rootView;
    }

    @SuppressLint({"AddJavascriptInterface", "SetJavaScriptEnabled"})
    private void setupWebView(){
        KatchaJSInterface javascriptInterface = new KatchaJSInterface(activity, katchaListener);

        final WebSettings settings = webMain.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        webMain.setBackgroundColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            // chromium, enable hardware acceleration
            webMain.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        } else {
            // older android version, disable hardware acceleration
            webMain.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }
        webMain.addJavascriptInterface(javascriptInterface, "AndroidInterface");
        webMain.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
                String mainUrl = getCaptchaUrl();
                if (responseCodeListener != null && mainUrl.equals(url)) {
                    HttpURLConnection connection = null;
                    try {
                        connection = (HttpURLConnection) new URL(url).openConnection();
                        connection.setConnectTimeout(5000);
                        connection.setReadTimeout(5000);
                        connection.setRequestMethod("GET");
                        int status = connection.getResponseCode();
                        timeoutHandler.post(() -> {
                            if (view == webMain) responseCodeListener.onResponse(status);
                        });
                    } catch (IOException e) {
                        Log.w("KatchaDialog", "HTTP status request failed", e);
                    } finally {
                        if (connection != null) connection.disconnect();
                    }
                }

                return super.shouldInterceptRequest(view, url);
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                if (view != webMain) return;
                cancelTimer();

                if(timeoutDuration > 0) {
                    timeoutHandler.postDelayed(() -> {
                        if (webMain == view && timeoutCallback != null) {
                            webMain.stopLoading();
                            timeoutCallback.onTimeout();
                        }
                    }, timeoutDuration);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (view != webMain) return;
                progressBar.setVisibility(View.GONE);
                cancelTimer();
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (view == webMain && request.isForMainFrame()) {
                    progressBar.setVisibility(View.GONE);
                    cancelTimer();
                    Log.w("KatchaDialog", "Page load failed: " + error.getErrorCode()
                            + " " + error.getDescription());
                }
            }

            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                if (view != webMain) return false;
                cancelTimer();
                releaseWebView();
                Log.w("KatchaDialog", "WebView renderer stopped");
                if (isAdded()) {
                    Toast.makeText(requireContext(), R.string.katcha_renderer_stopped,
                            Toast.LENGTH_LONG).show();
                    dismissAllowingStateLoss();
                }
                return true;
            }

            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse errorResponse) {
                super.onReceivedHttpError(view, request, errorResponse);
                if (view == webMain && request.isForMainFrame()) {
                    progressBar.setVisibility(View.GONE);
                    cancelTimer();
                    Log.w("KatchaDialog", "Page returned HTTP " + errorResponse.getStatusCode());
                }
            }
        });
        webMain.loadUrl(getCaptchaUrl());
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        cancelTimer();
    }

    @Override
    public void onDestroyView() {
        cancelTimer();
        releaseWebView();
        rootView = null;
        progressBar = null;
        ivClose = null;
        activity = null;
        super.onDestroyView();
    }

    private void releaseWebView() {
        WebView view = webMain;
        if (view == null) return;
        webMain = null;
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        view.destroy();
    }

    public void cancelTimer(){
        timeoutHandler.removeCallbacksAndMessages(null);
    }

    private String getCaptchaUrl(){
        Uri endpoint = Uri.parse(challengeUrl);
        Uri.Builder urlBuilder = endpoint.buildUpon().clearQuery();
        for (String name : endpoint.getQueryParameterNames()) {
            if ("site_key".equals(name) || "domain".equals(name)
                    || (!theme.isEmpty() && "theme".equals(name))
                    || (!bgColor.isEmpty() && "bg_color".equals(name))) continue;
            for (String value : endpoint.getQueryParameters(name)) {
                urlBuilder.appendQueryParameter(name, value);
            }
        }
        urlBuilder.appendQueryParameter("site_key", siteKey);
        urlBuilder.appendQueryParameter("domain", domain);
        if (!theme.isEmpty()) urlBuilder.appendQueryParameter("theme", theme);
        if (!bgColor.isEmpty()) urlBuilder.appendQueryParameter("bg_color", bgColor);
        return urlBuilder.build().toString();
    }

    public static abstract class ResponseCodeListener extends ArcSerializable {
        public abstract void onResponse(int statusCode);
    }

    public static abstract class TimeoutCallback extends ArcSerializable {
        public abstract void onTimeout();
    }

    public static abstract class KatchaListener extends ArcSerializable {
        public abstract void onSuccess(String token);
        public abstract void onCancel();
    }

    public static abstract class ArcSerializable implements Parcelable, Serializable {
        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {}
    }

    public static class Builder {
        private String siteKey;
        private String domain;
        private KatchaListener katchaListener;
        private ResponseCodeListener responseCodeListener = null;
        private TimeoutCallback timeoutCallback = null;
        private long timeoutDuration = 0;
        private String challengeUrl;
        private String theme = "";
        private String bgColor = "";

        public Builder(String siteKey, String domain, KatchaListener katchaListener){
            this.siteKey = siteKey;
            this.domain = domain;
            this.katchaListener = katchaListener;
        }

        public Builder setChallengeUrl(String challengeUrl) {
            this.challengeUrl = challengeUrl;
            return this;
        }

        public Builder setTheme(String theme) {
            this.theme = theme;
            return this;
        }

        public Builder setBackgroundColor(String bgColor) {
            this.bgColor = bgColor;
            return this;
        }

        public Builder setTimeout(long timeoutDuration, TimeoutCallback timeoutCallback) {
            this.timeoutDuration = timeoutDuration;
            this.timeoutCallback = timeoutCallback;
            return this;
        }

        public Builder setResponseCodeListener(ResponseCodeListener responseCodeListener) {
            this.responseCodeListener = responseCodeListener;
            return this;
        }

        public KatchaDialog build(){
            android.net.Uri endpoint = android.net.Uri.parse(challengeUrl == null ? "" : challengeUrl);
            if (!"https".equals(endpoint.getScheme()) || endpoint.getHost() == null || endpoint.getUserInfo() != null) {
                throw new IllegalArgumentException("Set the full HTTPS Katcha challenge URL before building");
            }
            final Bundle args = new Bundle();
            args.putSerializable(KATCHA_LISTENER_TAG, katchaListener);
            if(timeoutCallback != null) args.putSerializable(TIMEOUT_CALLBACK_TAG, timeoutCallback);
            if(responseCodeListener != null)
                args.putSerializable(RESPONSE_CODE_LISTENER_TAG, responseCodeListener);
            args.putLong(TIMEOUT_DURATION_TAG, timeoutDuration);
            args.putString(KATCHA_SITE_KEY_TAG, siteKey);
            args.putString(KATCHA_DOMAIN_TAG, domain);
            args.putString(KATCHA_CHALLENGE_KEY_TAG, challengeUrl);
            args.putString(KATCHA_THEME_TAG, theme);
            args.putString(KATCHA_BG_COLOR_TAG, bgColor);
            final KatchaDialog katchaDialog = new KatchaDialog();
            katchaDialog.setArguments(args);
            return katchaDialog;
        }
    }
}
