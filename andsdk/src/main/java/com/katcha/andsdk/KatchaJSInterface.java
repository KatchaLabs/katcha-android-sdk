package com.katcha.andsdk;

import android.content.Context;
import android.util.Log;

public class KatchaJSInterface {
    KatchaDialog.KatchaListener katchaListener;
    Context context;

    KatchaJSInterface(Context c, KatchaDialog.KatchaListener katchaListener) {
        this.context = c;
        this.katchaListener = katchaListener;
    }

    @android.webkit.JavascriptInterface
    public void passToken(String token){
        if(katchaListener != null) katchaListener.onSuccess(token);
    }

    @android.webkit.JavascriptInterface
    public void dismiss(){
        if(katchaListener != null) katchaListener.onCancel();
    }
}
