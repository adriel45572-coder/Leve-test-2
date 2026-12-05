package com.leve.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Launcher minimalista: lista de texto, sem icones, sem servicos, sem polling. */
public class MainActivity extends Activity {

    private String[] labels = new String[0];
    private String[] lower = new String[0];
    private String[] pkgs = new String[0];
    private String[] classes = new String[0];
    private int[] shown = new int[0];
    private int shownCount = 0;

    private EditText search;
    private ListView list;
    private BaseAdapter adapter;
    private int pad;

    private final BroadcastReceiver pkgReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            loadApps();
            filter(search.getText().toString());
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        float d = getResources().getDisplayMetrics().density;
        pad = (int) (16 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        search = new EditText(this);
        search.setHint("Buscar app");
        search.setHintTextColor(0xFF777777);
        search.setTextColor(Color.WHITE);
        search.setTextSize(18);
        search.setSingleLine(true);
        search.setBackground(null);
        search.setPadding(pad, pad, pad, pad);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_GO);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable e) { filter(e.toString()); }
        });
        search.setOnEditorActionListener((v, id, ev) -> {
            if (shownCount > 0) launch(0);
            return true;
        });
        root.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        list = new ListView(this);
        list.setDivider(null);
        list.setSelector(android.R.color.transparent);
        list.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list.setScrollingCacheEnabled(false);
        list.setAnimationCacheEnabled(false);
        adapter = new BaseAdapter() {
            public int getCount() { return shownCount; }
            public Object getItem(int p) { return null; }
            public long getItemId(int p) { return p; }
            public View getView(int p, View v, ViewGroup parent) {
                TextView t = (TextView) v;
                if (t == null) {
                    t = new TextView(MainActivity.this);
                    t.setTextColor(Color.WHITE);
                    t.setTextSize(18);
                    t.setSingleLine(true);
                    t.setGravity(Gravity.CENTER_VERTICAL);
                    t.setPadding(pad, pad, pad, pad);
                }
                t.setText(labels[shown[p]]);
                return t;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((a, v, p, id) -> launch(p));
        list.setOnItemLongClickListener((a, v, p, id) -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + pkgs[shown[p]]));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        });
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        loadApps();
        filter("");

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        f.addDataScheme("package");
        registerReceiver(pkgReceiver, f);
    }

    private void loadApps() {
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm = getPackageManager();
        List<ResolveInfo> ri = pm.queryIntentActivities(q, 0);
        List<String[]> tmp = new ArrayList<>(ri.size());
        for (ResolveInfo r : ri) {
            tmp.add(new String[]{
                    String.valueOf(r.loadLabel(pm)),
                    r.activityInfo.packageName,
                    r.activityInfo.name});
        }
        Collections.sort(tmp, new Comparator<String[]>() {
            public int compare(String[] a, String[] b) { return a[0].compareToIgnoreCase(b[0]); }
        });
        int n = tmp.size();
        labels = new String[n];
        lower = new String[n];
        pkgs = new String[n];
        classes = new String[n];
        shown = new int[n];
        for (int i = 0; i < n; i++) {
            String[] t = tmp.get(i);
            labels[i] = t[0];
            lower[i] = t[0].toLowerCase(Locale.ROOT);
            pkgs[i] = t[1];
            classes[i] = t[2];
        }
    }

    private void filter(String q) {
        q = q.trim().toLowerCase(Locale.ROOT);
        int c = 0;
        for (int i = 0; i < labels.length; i++) {
            if (q.isEmpty() || lower[i].contains(q)) shown[c++] = i;
        }
        shownCount = c;
        adapter.notifyDataSetChanged();
    }

    private void launch(int pos) {
        int i = shown[pos];
        Intent in = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(new ComponentName(pkgs[i], classes[i]))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try { startActivity(in); } catch (Exception ignored) {}
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        search.setText("");
        list.setSelection(0);
    }

    @Override
    public void onBackPressed() {
        search.setText("");
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(pkgReceiver);
        super.onDestroy();
    }
}
