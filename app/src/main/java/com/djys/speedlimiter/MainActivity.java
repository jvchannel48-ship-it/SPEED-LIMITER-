package com.djys.speedlimiter;

import android.app.Activity;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;

public class MainActivity extends Activity {
    private final HashMap<String, Integer> appSpeedLimit = new HashMap<>();
    private static final int VPN_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        appSpeedLimit.put("com.facebook.katana", 256);
        appSpeedLimit.put("com.zhiliaoapp.musically", 128);
        appSpeedLimit.put("com.google.android.youtube", 512);
        appSpeedLimit.put("com.mobile.legends", 0);

        TextView txt = findViewById(R.id.txtInfo);
        txt.setText("Speed Limiter - DJ YS\n\nFacebook: 256 KB/s\nTikTok: 128 KB/s\nYouTube: 512 KB/s\nMobile Legends: Blocked");

        Button btnOn = findViewById(R.id.btnOn);
        btnOn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startLimiter();
            }
        });
    }

    private void startLimiter() {
        Intent intent = VpnService.prepare(this);
        if (intent != null) {
            startActivityForResult(intent, VPN_REQUEST_CODE);
        } else {
            startLimiterService();
        }
    }

    private void startLimiterService() {
        Intent serviceIntent = new Intent(this, SpeedLimiterVpnService.class);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        Toast.makeText(this, "Speed Limiter ON", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST_CODE && resultCode == RESULT_OK) {
            startLimiterService();
        }
    }
}
