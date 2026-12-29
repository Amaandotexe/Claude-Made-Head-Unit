package com.glassdrive;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.*;
import android.location.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity implements LocationListener {
  static final int[] ACCENTS = {0xFFFF453A, 0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFBF5AF2};
  TextView speed;
  SharedPreferences prefs;
  LocationManager gps;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = getSharedPreferences("s", 0);
    gps = (LocationManager) getSystemService(LOCATION_SERVICE);
    build();
    if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
  }

  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  int accent() { return ACCENTS[prefs.getInt("a", 0)]; }

  Drawable glass() {
    GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0x55FFFFFF, 0x18FFFFFF, 0x28FFFFFF});
    g.setCornerRadius(dp(24));
    g.setStroke(dp(1), 0x66FFFFFF);
    return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x55FFFFFF), g, null);
  }

  LinearLayout row(boolean vertical) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
    return l;
  }

  void add(LinearLayout p, View v, float weight) {
    LinearLayout.LayoutParams lp = p.getOrientation() == LinearLayout.VERTICAL
        ? new LinearLayout.LayoutParams(-1, 0, weight) : new LinearLayout.LayoutParams(0, -1, weight);
    lp.setMargins(dp(6), dp(6), dp(6), dp(6));
    p.addView(v, lp);
  }

  TextView tile(String text, int size, View.OnClickListener click) {
    TextView t = new TextView(this);
    t.setText(text);
    t.setTextSize(size);
    t.setTextColor(-1);
    t.setGravity(Gravity.CENTER);
    t.setBackground(glass());
    if (click != null) t.setOnClickListener(click);
    return t;
  }

  void build() {
    LinearLayout root = row(true);
    root.setPadding(dp(10), dp(10), dp(10), dp(10));
    root.setBackground(new GradientDrawable(GradientDrawable.Orientation.BL_TR,
        new int[]{0xFF05070C, 0xFF111827, (accent() & 0x00FFFFFF) | 0xFF000000}));
    LinearLayout top = row(false), bottom = row(false);

    TextClock clock = new TextClock(this);
    clock.setFormat12Hour("h:mm\nEEE, d MMM");
    clock.setFormat24Hour("HH:mm\nEEE, d MMM");
    clock.setTextSize(34);
    clock.setTextColor(-1);
    clock.setGravity(Gravity.CENTER);
    clock.setBackground(glass());
    add(top, clock, 1);
    speed = tile("--\nkm/h", 46, null);
    add(top, speed, 1);
    add(top, tile("Navigate", 24, v -> open(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")))), 1);

    add(bottom, tile("⏮", 30, v -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS)), 1);
    add(bottom, tile("⏯", 30, v -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)), 1);
    add(bottom, tile("⏭", 30, v -> media(KeyEvent.KEYCODE_MEDIA_NEXT)), 1);
    add(bottom, tile("Apps", 20, v -> apps()), 1);
    add(bottom, tile("Colour", 20, v -> {
      prefs.edit().putInt("a", (prefs.getInt("a", 0) + 1) % ACCENTS.length).apply();
      build();
    }), 1);

    add(root, top, 2);
    add(root, bottom, 1);
    setContentView(root);
  }

  void media(int key) {
    AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
    am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
    am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
  }

  void open(Intent i) {
    try { startActivity(i); }
    catch (Exception e) { Toast.makeText(this, "No app can open this", Toast.LENGTH_SHORT).show(); }
  }

  void apps() {
    PackageManager pm = getPackageManager();
    List<ResolveInfo> list = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
    Collections.sort(list, new ResolveInfo.DisplayNameComparator(pm));
    String[] names = new String[list.size()];
    for (int i = 0; i < names.length; i++) names[i] = list.get(i).loadLabel(pm).toString();
    new AlertDialog.Builder(this).setTitle("Apps").setItems(names, (d, i) -> {
      ActivityInfo a = list.get(i).activityInfo;
      open(new Intent(Intent.ACTION_MAIN).setClassName(a.packageName, a.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }).show();
  }

  @Override protected void onResume() {
    super.onResume();
    if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        && gps.getAllProviders().contains(LocationManager.GPS_PROVIDER))
      gps.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
  }
  @Override protected void onPause() { super.onPause(); gps.removeUpdates(this); }
  @Override public void onLocationChanged(Location l) {
    if (l.hasSpeed()) speed.setText(Math.round(l.getSpeed() * 3.6f) + "\nkm/h");
  }
  @Override public void onProviderEnabled(String p) {}
  @Override public void onProviderDisabled(String p) {}
  @Override public void onStatusChanged(String p, int s, Bundle e) {}
  @Override public void onBackPressed() {}
}
