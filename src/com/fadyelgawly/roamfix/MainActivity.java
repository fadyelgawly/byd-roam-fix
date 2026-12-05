package com.fadyelgawly.roamfix;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("RoamFix — keep U-SIM data roaming on");
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        Button apply = new Button(this);
        apply.setText("Apply now");
        apply.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int n = Roaming.apply(MainActivity.this);
                refresh(n < 0 ? "Permission missing — run the ADB grant below."
                        : "Done. Keys changed: " + n);
            }
        });
        root.addView(apply);

        final CheckBox enforce = new CheckBox(this);
        enforce.setText("Keep enforcing (auto-start on boot, fix if reset)");
        enforce.setChecked(Roaming.prefs(this).getBoolean(Roaming.KEY_ENFORCE, true));
        enforce.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton bt, boolean on) {
                Roaming.prefs(MainActivity.this).edit().putBoolean(Roaming.KEY_ENFORCE, on).apply();
                if (on) GuardService.start(MainActivity.this); else GuardService.stop(MainActivity.this);
                refresh(null);
            }
        });
        root.addView(enforce);

        CheckBox mobile = new CheckBox(this);
        mobile.setText("Also force mobile data ON");
        mobile.setChecked(Roaming.prefs(this).getBoolean(Roaming.KEY_MOBILE_DATA, false));
        mobile.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton bt, boolean on) {
                Roaming.prefs(MainActivity.this).edit().putBoolean(Roaming.KEY_MOBILE_DATA, on).apply();
                Roaming.apply(MainActivity.this);
                refresh(null);
            }
        });
        root.addView(mobile);

        status = new TextView(this);
        status.setTypeface(Typeface.MONOSPACE);
        status.setTextSize(15);
        status.setPadding(0, pad / 2, 0, pad / 2);
        status.setTextIsSelectable(true);
        root.addView(status);

        TextView help = new TextView(this);
        help.setTypeface(Typeface.MONOSPACE);
        help.setTextSize(13);
        help.setTextIsSelectable(true);
        help.setText("One-time setup over ADB:\n"
                + "adb shell pm grant com.fadyelgawly.roamfix android.permission.WRITE_SECURE_SETTINGS\n"
                + "adb shell pm grant com.fadyelgawly.roamfix android.permission.READ_PHONE_STATE\n");
        root.addView(help);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);

        if (Roaming.prefs(this).getBoolean(Roaming.KEY_ENFORCE, true)) GuardService.start(this);
    }

    @Override protected void onResume() {
        super.onResume();
        refresh(null);
    }

    private void refresh(String msg) {
        status.setText((msg == null ? "" : msg + "\n\n") + Roaming.status(this));
    }
}
