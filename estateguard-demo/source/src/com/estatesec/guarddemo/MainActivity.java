package com.estatesec.guarddemo;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.media.RingtoneManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int TOTAL_CHECKPOINTS = 8;
    private static final int REQ_LOCATION = 1;
    private static final int REQ_CAMERA = 2;

    private static final double DEMO_LAT = 1.3521;
    private static final double DEMO_LNG = 103.8198;

    private SharedPreferences prefs;
    private JSONArray events = new JSONArray();
    private JSONArray chat = new JSONArray();
    private JSONArray alarms = new JSONArray();

    private String role = "";
    private String userName = "";
    private String userEmail = "";
    private int nextCheckpoint = 1;
    private boolean lastScanHasPhoto = false;
    private boolean cameraPending = false;

    private View loginPage, mainPage;
    private View[] pages = new View[5];
    private Button[] navButtons = new Button[5];
    private TextView headerTitle, headerRole, patrolText, alarmsText, scanResult;
    private TextView profileText, sosStatus, shiftStatus;
    private ProgressBar patrolProgress;
    private ListView historyList, chatList;
    private ArrayAdapter<String> historyAdapter, chatAdapter;
    private ArrayList<String> historyItems = new ArrayList<>();
    private ArrayList<String> chatItems = new ArrayList<>();
    private EditText chatInput;
    private Switch twofaSwitch, notifSwitch;
    private Button sosButton, ackAlarms;
    private final Handler handler = new Handler();

    private final SimpleDateFormat dispFmt = new SimpleDateFormat("dd MMM HH:mm:ss", Locale.US);
    private final SimpleDateFormat dayFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("estateguard_demo", MODE_PRIVATE);
        events = loadArr("events");
        chat = loadArr("chat");
        alarms = loadArr("alarms");

        loginPage = findViewById(R.id.loginPage);
        mainPage = findViewById(R.id.mainPage);
        pages[0] = findViewById(R.id.pageDashboard);
        pages[1] = findViewById(R.id.pageScan);
        pages[2] = findViewById(R.id.pageHistory);
        pages[3] = findViewById(R.id.pageChat);
        pages[4] = findViewById(R.id.pageSettings);
        navButtons[0] = findViewById(R.id.navDashboard);
        navButtons[1] = findViewById(R.id.navScan);
        navButtons[2] = findViewById(R.id.navHistory);
        navButtons[3] = findViewById(R.id.navChat);
        navButtons[4] = findViewById(R.id.navSettings);

        headerTitle = findViewById(R.id.headerTitle);
        headerRole = findViewById(R.id.headerRole);
        patrolText = findViewById(R.id.patrolText);
        patrolProgress = findViewById(R.id.patrolProgress);
        alarmsText = findViewById(R.id.alarmsText);
        scanResult = findViewById(R.id.scanResult);
        profileText = findViewById(R.id.profileText);
        sosStatus = findViewById(R.id.sosStatus);
        shiftStatus = findViewById(R.id.shiftStatus);
        sosButton = findViewById(R.id.sosButton);
        ackAlarms = findViewById(R.id.ackAlarms);
        historyList = findViewById(R.id.historyList);
        chatList = findViewById(R.id.chatList);
        chatInput = findViewById(R.id.chatInput);
        twofaSwitch = findViewById(R.id.twofaSwitch);
        notifSwitch = findViewById(R.id.notifSwitch);

        final EditText loginEmail = findViewById(R.id.loginEmail);
        final EditText loginPassword = findViewById(R.id.loginPassword);

        findViewById(R.id.loginGuard).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { doLogin("guard", loginEmail.getText().toString()); }
        });
        findViewById(R.id.loginResident).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { doLogin("resident", loginEmail.getText().toString()); }
        });

        navButtons[0].setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchTab(0); } });
        navButtons[1].setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchTab(1); } });
        navButtons[2].setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchTab(2); } });
        navButtons[3].setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchTab(3); } });
        navButtons[4].setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchTab(4); } });

        findViewById(R.id.scanButton).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startScan(); }
        });
        findViewById(R.id.photoButton).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { takePhoto(); }
        });
        findViewById(R.id.mapsButton).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openMapForEvent(events.length() - 1); }
        });
        historyList.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                openMapForEvent(historyIndexFor(position));
            }
        });

        findViewById(R.id.sendButton).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendChat(chatInput.getText().toString().trim(), "text", null); }
        });
        findViewById(R.id.voiceButton).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendChat("", "voice", "voice-note-23s.m4a"); }
        });
        findViewById(R.id.fileButton).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendChat("", "file", "incident-report.pdf"); }
        });

        sosButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sosCountdown(); }
        });
        ackAlarms.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { acknowledgeAlarms(); }
        });

        findViewById(R.id.logoutButton).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { doLogout(); }
        });

        twofaSwitch.setChecked(prefs.getBoolean("2fa", true));
        twofaSwitch.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { prefs.edit().putBoolean("2fa", twofaSwitch.isChecked()).apply(); }
        });
        notifSwitch.setChecked(prefs.getBoolean("notif", true));
        notifSwitch.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { prefs.edit().putBoolean("notif", notifSwitch.isChecked()).apply(); }
        });

        historyAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, historyItems);
        historyList.setAdapter(historyAdapter);
        chatAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, chatItems);
        chatList.setAdapter(chatAdapter);

        if (chat.length() == 0) {
            seedChat();
        }

        showLogin();
    }

    private JSONArray loadArr(String key) {
        try {
            return new JSONArray(prefs.getString(key, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void saveArr(String key, JSONArray arr) {
        prefs.edit().putString(key, arr.toString()).apply();
    }

    private void seedChat() {
        long now = System.currentTimeMillis();
        addChatObj("Mrs. Lim (B-12)", "text", "Hi all, noticed the side gate light near the playground is flickering again.", now - 5400000);
        addChatObj("Mr. Rao (C-04)", "text", "Thanks for flagging. @Guards could you check tonight's round?", now - 4800000);
        addChatObj("Officer Tan", "text", "Noted, will include it in the 22:00 patrol route.", now - 4200000);
        addChatObj("Mr. Rao (C-04)", "voice", "voice-note-18s.m4a", now - 3600000);
        saveArr("chat", chat);
    }

    private void addChatObj(String sender, String type, String payload, long ts) {
        try {
            JSONObject o = new JSONObject();
            o.put("sender", sender);
            o.put("type", type);
            o.put("payload", payload == null ? "" : payload);
            o.put("ts", ts);
            chat.put(o);
        } catch (Exception ignored) { }
    }

    private void showLogin() {
        loginPage.setVisibility(View.VISIBLE);
        mainPage.setVisibility(View.GONE);
    }

    private void doLogin(String r, String email) {
        role = r;
        userEmail = (email == null || email.trim().isEmpty()) ? "demo@estate.sg" : email.trim();
        userName = "guard".equals(role) ? "Officer Tan" : "Mrs. Lim (B-12)";
        Toast.makeText(this, "Signed in via email + 2FA (demo)", Toast.LENGTH_SHORT).show();
        mainPage.setVisibility(View.VISIBLE);
        loginPage.setVisibility(View.GONE);
        switchTab(0);
        refreshAll();
    }

    private void doLogout() {
        role = "";
        showLogin();
    }

    private void switchTab(int idx) {
        String[] titles = {"Dashboard", "QR Scan", "History \u0026 Map", "Residents Chat", "Settings"};
        headerTitle.setText(titles[idx]);
        for (int i = 0; i < pages.length; i++) {
            pages[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            navButtons[i].setTextColor(getResources().getColor(i == idx ? R.color.primary : R.color.textSoft));
        }
        if (idx == 0) refreshDashboard();
        if (idx == 2) refreshHistory();
        if (idx == 3) refreshChat();
        if (idx == 4) refreshSettings();
    }

    private void refreshAll() {
        refreshDashboard();
        refreshHistory();
        refreshChat();
        refreshSettings();
        headerRole.setText("guard".equals(role) ? "GUARD" : "RESIDENT");
    }

    private void refreshDashboard() {
        boolean isGuard = "guard".equals(role);
        shiftStatus.setText(isGuard ? "On duty · Night patrol 22:00 – 06:00" : "Resident · Protected by EstateGuard");
        shiftStatus.setTextColor(getResources().getColor(R.color.okGreen));

        int done = uniqueCheckpointsToday();
        patrolProgress.setProgress(done);
        patrolText.setText(done + " of " + TOTAL_CHECKPOINTS + " checkpoints scanned today");

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < alarms.length(); i++) {
            try {
                JSONObject a = alarms.getJSONObject(i);
                sb.append("🚨 ").append(a.getString("by"))
                  .append(" · ").append(dispFmt.format(new Date(a.getLong("ts"))))
                  .append(" · ").append(a.getString("loc")).append("\n");
            } catch (Exception ignored) { }
        }
        if (sb.length() == 0) sb.append("No active alarms.");
        alarmsText.setText(sb.toString());

        ackAlarms.setVisibility(isGuard && alarms.length() > 0 ? View.VISIBLE : View.GONE);
        sosButton.setVisibility(isGuard ? View.GONE : View.VISIBLE);
        sosStatus.setText("");
    }

    private int uniqueCheckpointsToday() {
        String today = dayFmt.format(new Date());
        java.util.HashSet<Integer> set = new java.util.HashSet<>();
        for (int i = 0; i < events.length(); i++) {
            try {
                JSONObject e = events.getJSONObject(i);
                if (today.equals(e.getString("day"))) set.add(e.getInt("cp"));
            } catch (Exception ignored) { }
        }
        return set.size();
    }

    private void startScan() {
        if (!"guard".equals(role)) {
            Toast.makeText(this, "Only guards scan checkpoints (demo: sign in as Guard).", Toast.LENGTH_SHORT).show();
            return;
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        performScan();
    }

    private void performScan() {
        double lat = DEMO_LAT, lng = DEMO_LNG;
        boolean gpsReal = false;
        try {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            List<String> providers = lm.getProviders(true);
            Location best = null;
            for (String p : providers) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getAccuracy() < best.getAccuracy())) best = l;
            }
            if (best != null) { lat = best.getLatitude(); lng = best.getLongitude(); gpsReal = true; }
        } catch (Exception ignored) { }

        int cp = nextCheckpoint;
        nextCheckpoint = (nextCheckpoint % TOTAL_CHECKPOINTS) + 1;
        lastScanHasPhoto = false;
        long ts = System.currentTimeMillis();

        try {
            JSONObject e = new JSONObject();
            e.put("cp", cp);
            e.put("lat", lat);
            e.put("lng", lng);
            e.put("ts", ts);
            e.put("day", dayFmt.format(new Date(ts)));
            e.put("photo", false);
            e.put("gps", gpsReal ? "device" : "demo");
            events.put(e);
            saveArr("events", events);
        } catch (Exception ignored) { }

        String loc = String.format(Locale.US, "%.5f, %.5f", lat, lng);
        scanResult.setText("✅ QR checkpoint CP-0" + cp + " verified\n"
                + "📍 " + loc + (gpsReal ? " (device GPS)" : " (demo GPS — no fix on this device)") + "\n"
                + "🕒 " + dispFmt.format(new Date(ts)) + "\n"
                + "📸 Photo: not attached yet (use button below)");

        refreshDashboard();
        refreshHistory();
        Toast.makeText(this, "Checkpoint CP-0" + cp + " logged ✓", Toast.LENGTH_SHORT).show();
    }

    private void takePhoto() {
        if (events.length() == 0) {
            Toast.makeText(this, "Scan a checkpoint first.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
            return;
        }
        Intent it = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraPending = true;
        try {
            startActivityForResult(it, REQ_CAMERA);
        } catch (Exception e) {
            cameraPending = false;
            Toast.makeText(this, "No camera app available on this device (demo).", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CAMERA && cameraPending) {
            cameraPending = false;
            if (resultCode == RESULT_OK) {
                markPhotoOnLastEvent();
            } else {
                Toast.makeText(this, "Photo cancelled.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void markPhotoOnLastEvent() {
        try {
            JSONObject e = events.getJSONObject(events.length() - 1);
            e.put("photo", true);
            saveArr("events", events);
            lastScanHasPhoto = true;
            String text = scanResult.getText().toString();
            scanResult.setText(text.replace("📸 Photo: not attached yet (use button below)", "📸 Photo attached ✓"));
            refreshHistory();
            Toast.makeText(this, "Photo attached to last scan ✓", Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) { }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQ_LOCATION) {
            performScan();
        } else if (requestCode == REQ_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                takePhoto();
            } else {
                Toast.makeText(this, "Camera permission denied (demo).", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void refreshHistory() {
        historyItems.clear();
        for (int i = events.length() - 1; i >= 0; i--) {
            try {
                JSONObject e = events.getJSONObject(i);
                historyItems.add("CP-0" + e.getInt("cp")
                        + "  ·  " + dispFmt.format(new Date(e.getLong("ts")))
                        + (e.optBoolean("photo") ? "  📸" : "")
                        + (e.has("alarm") ? "  🚨" : "")
                        + "\n📍 " + String.format(Locale.US, "%.5f, %.5f", e.getDouble("lat"), e.getDouble("lng")));
            } catch (Exception ignored) { }
        }
        if (historyItems.isEmpty()) historyItems.add("No scans yet. Open the Scan tab to log your first checkpoint.");
        historyAdapter.notifyDataSetChanged();
    }

    private int historyIndexFor(int visiblePos) {
        int idx = events.length() - 1 - visiblePos;
        return (idx >= 0 && idx < events.length()) ? idx : events.length() - 1;
    }

    private void openMapForEvent(int idx) {
        if (idx < 0 || idx >= events.length()) {
            Toast.makeText(this, "No scan location to show yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            JSONObject e = events.getJSONObject(idx);
            String uri = String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)",
                    e.getDouble("lat"), e.getDouble("lng"),
                    e.getDouble("lat"), e.getDouble("lng"),
                    Uri.encode("CP-0" + e.getInt("cp") + " · EstateGuard"));
            Intent it = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            startActivity(it);
        } catch (Exception ex) {
            Toast.makeText(this, "No maps app available (demo).", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshChat() {
        chatItems.clear();
        for (int i = 0; i < chat.length(); i++) {
            try {
                JSONObject m = chat.getJSONObject(i);
                String body;
                String type = m.optString("type", "text");
                if ("voice".equals(type)) body = "🎤 Voice note · " + m.optString("payload");
                else if ("file".equals(type)) body = "📎 File · " + m.optString("payload");
                else body = m.optString("payload");
                chatItems.add(m.optString("sender") + "  ·  " + dispFmt.format(new Date(m.getLong("ts"))) + "\n" + body);
            } catch (Exception ignored) { }
        }
        chatAdapter.notifyDataSetChanged();
        chatList.setSelection(chatItems.size());
    }

    private void sendChat(String text, String type, String payload) {
        if ("text".equals(type)) {
            if (text.isEmpty()) return;
            chatInput.setText("");
            addChatObj(userName, "text", text, System.currentTimeMillis());
        } else {
            addChatObj(userName, type, payload, System.currentTimeMillis());
            Toast.makeText(this, "Demo: " + ("voice".equals(type) ? "voice note recorded" : "file attached") + " and sent.", Toast.LENGTH_SHORT).show();
        }
        saveArr("chat", chat);
        refreshChat();
    }

    private void sosCountdown() {
        sosButton.setEnabled(false);
        sosStatus.setText("🚨 Alarm in 3…");
        handler.postDelayed(new Runnable() { @Override public void run() {
            sosStatus.setText("🚨 Alarm in 2…");
        }}, 1000);
        handler.postDelayed(new Runnable() { @Override public void run() {
            sosStatus.setText("🚨 Alarm in 1…");
        }}, 2000);
        handler.postDelayed(new Runnable() { @Override public void run() {
            sosButton.setEnabled(true);
            raiseAlarm();
        }}, 3000);
    }

    private void raiseAlarm() {
        String loc = String.format(Locale.US, "%.5f, %.5f", DEMO_LAT, DEMO_LNG);
        try {
            JSONObject a = new JSONObject();
            a.put("by", userName);
            a.put("ts", System.currentTimeMillis());
            a.put("loc", loc);
            alarms.put(a);
            saveArr("alarms", alarms);
        } catch (Exception ignored) { }

        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null) {
                if (Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    v.vibrate(600);
                }
            }
        } catch (Exception ignored) { }
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, -1f);
        } catch (Exception ignored) { }

        sosStatus.setText("✅ Alarm sent to all on-duty guards. They are notified with your location.");
        refreshDashboard();
    }

    private void acknowledgeAlarms() {
        alarms = new JSONArray();
        saveArr("alarms", alarms);
        refreshDashboard();
        Toast.makeText(this, "All alarms acknowledged.", Toast.LENGTH_SHORT).show();
    }

    private void refreshSettings() {
        String twoFa = prefs.getBoolean("2fa", true) ? "ON (email OTP / biometric)" : "OFF";
        profileText.setText("Name: " + userName + "\nRole: " + ("guard".equals(role) ? "Security Guard" : "Resident")
                + "\nEmail: " + userEmail + "\n2FA: " + twoFa + "\nEstate: Greenview Residences (demo)");
    }
}
