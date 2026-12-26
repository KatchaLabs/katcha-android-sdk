package com.katcha.katchaandroid;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.katcha.andsdk.KatchaDialog;


public class MainActivity extends AppCompatActivity {
    KatchaDialog katchaDialog;
    TextView txvLog;
    Button btnExe1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnExe1 = findViewById(R.id.btnExe1);
        txvLog = findViewById(R.id.txvLog);

        btnExe1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                txvLog.setText("Katcha");

                KatchaDialog.KatchaListener katchaListener = new KatchaDialog.KatchaListener() {
                    @Override
                    public void onSuccess(String token) {
                        Toast.makeText(MainActivity.this, "Puzzle Solved, Token Generated!",
                                Toast.LENGTH_LONG).show();
                        katchaDialog.dismiss();
                        appendLog("Challenge completed. Pass the token to your backend for verification.");
                    }

                    @Override
                    public void onCancel() {
                        appendLog("Challenge cancelled.");
                        katchaDialog.dismiss();
                    }
                };

                KatchaDialog.Builder katchaDialogBuilder = new KatchaDialog.Builder(
                        "p3eej112m6",
                        "localhost", katchaListener);
                katchaDialogBuilder.setTheme("dark");
                katchaDialogBuilder.setBackgroundColor("#7E7E7E");
                katchaDialogBuilder.setChallengeUrl("https://widget.katcha.eu/show_challenge");
                katchaDialogBuilder.setResponseCodeListener(new KatchaDialog.ResponseCodeListener() {
                    @Override
                    public void onResponse(int statusCode) {
                        appendLog("Response Code: " + statusCode);
                    }
                });
                katchaDialogBuilder.setTimeout(10000, new KatchaDialog.TimeoutCallback() {
                    @Override
                    public void onTimeout() {
                        katchaDialog.dismiss();
                        appendLog("Page load timed out. Please try again.");
                    }
                });
                katchaDialog = katchaDialogBuilder.build();
                katchaDialog.show(getSupportFragmentManager(), "katcha_dialog");
            }
        });
    }

    public void appendLog(String log){
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                String starter = txvLog.getText().toString().isEmpty() ? ""
                        : txvLog.getText().toString() + "\n";
                txvLog.setText(starter + log);
            }
        });
    }
}