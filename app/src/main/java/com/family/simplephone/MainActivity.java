package com.family.simplephone;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** The home screen. It replaces the phone's normal home screen while it is chosen as the "Home app". */
public class MainActivity extends Activity {

    private static final int REQ_PERMS = 1;
    private static final int REQ_VOICE = 2;
    private static final int BG = 0xFF101418;

    /** Words that open the SOS question when spoken. */
    private static final String[] SOS_WORDS = {
            "help", "emergency", "sos", "bachao", "madad", "बचाओ", "मदद"
    };

    /** Words people add around a name ("call Raju", "Raju ko phone karo") that are ignored. */
    private static final String[] FILLER_WORDS = {
            "call", "phone", "dial", "please", "to", "a", "the", "now",
            "karo", "kar", "kardo", "do", "ko", "lagao", "milao", "baat", "se",
            "कॉल", "फोन", "फ़ोन", "करो", "कर", "दो", "को", "लगाओ", "मिलाओ", "बात", "से"
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Prefs prefs;
    private Runnable sosTick;
    private int sosCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        askPermissions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildUi(); // rebuilt each time so changes from Settings show up
    }

    @Override
    public void onBackPressed() {
        // Home screen: Back does nothing.
    }

    private void askPermissions() {
        String[] wanted = {
                Manifest.permission.CALL_PHONE,
                Manifest.permission.SEND_SMS,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.READ_CONTACTS
        };
        List<String> missing = new ArrayList<>();
        for (String p : wanted) if (!Actions.has(this, p)) missing.add(p);
        if (!missing.isEmpty()) requestPermissions(missing.toArray(new String[0]), REQ_PERMS);
    }

    // ---------------------------------------------------------------- UI

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Actions.dp(this, 12);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        // Clock (press and hold it to open Settings)
        TextClock time = new TextClock(this);
        time.setFormat12Hour("h:mm a");
        time.setFormat24Hour("HH:mm");
        time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 54);
        time.setTextColor(Color.WHITE);
        time.setTypeface(Typeface.DEFAULT_BOLD);
        time.setGravity(Gravity.CENTER);
        time.setOnLongClickListener(v -> { askPin(); return true; });
        root.addView(time);

        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEEE, d MMMM");
        date.setFormat24Hour("EEEE, d MMMM");
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        date.setTextColor(0xFFB0BEC5);
        date.setGravity(Gravity.CENTER);
        date.setOnLongClickListener(v -> { askPin(); return true; });
        root.addView(date);

        List<Prefs.Contact> contacts = prefs.contacts();
        if (contacts.isEmpty()) {
            TextView hint = text(getString(R.string.setup_hint), 18, 0xFFFFD54F);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(0, Actions.dp(this, 6), 0, 0);
            root.addView(hint);
        }

        // 4 big app tiles
        LinearLayout row1 = row();
        row1.addView(tile("📞", getString(R.string.phone), 0xFF2E7D32, v -> openDialer()));
        row1.addView(tile("💬", getString(R.string.whatsapp), 0xFF128C7E, v -> openWhatsApp()));
        root.addView(row1);

        LinearLayout row2 = row();
        row2.addView(tile("📷", getString(R.string.camera), 0xFF1565C0, v -> openCamera()));
        row2.addView(tile("₹", getString(R.string.pay), 0xFF6A1B9A, v -> openPay()));
        root.addView(row2);

        // Family contacts, 2 per row
        if (!contacts.isEmpty()) {
            TextView label = text(getString(R.string.family), 22, 0xFFB0BEC5);
            label.setPadding(Actions.dp(this, 8), Actions.dp(this, 12), 0, Actions.dp(this, 4));
            root.addView(label);

            LinearLayout r = null;
            for (int i = 0; i < contacts.size(); i++) {
                if (i % 2 == 0) { r = row(); root.addView(r); }
                final Prefs.Contact c = contacts.get(i);
                Button b = bigButton(c.name, 0xFF37474F, Color.WHITE, 80);
                b.setOnClickListener(v -> confirmCall(c));
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
                lp.width = 0;
                lp.weight = 1;
                r.addView(b);
            }
            if (contacts.size() % 2 == 1 && r != null) {
                View spacer = new View(this);
                spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1));
                r.addView(spacer);
            }
        }

        // Voice
        Button speak = bigButton(getString(R.string.speak), 0xFFF9A825, Color.BLACK, 90);
        speak.setOnClickListener(v -> startVoice());
        root.addView(speak);

        // SOS: press and hold for 3 seconds
        final Button sos = bigButton(getString(R.string.sos), 0xFFC62828, Color.WHITE, 110);
        sos.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        sos.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    sosCount = 3;
                    sosTick = new Runnable() {
                        @Override public void run() {
                            if (sosCount == 0) {
                                sosTick = null;
                                vibrate();
                                sos.setText(R.string.sos_sent);
                                triggerSos();
                                handler.postDelayed(() -> sos.setText(R.string.sos), 6000);
                                return;
                            }
                            sos.setText(getString(R.string.sos_keep_holding, sosCount));
                            sosCount--;
                            handler.postDelayed(this, 1000);
                        }
                    };
                    handler.post(sosTick);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (sosTick != null) {
                        handler.removeCallbacks(sosTick);
                        sosTick = null;
                        sos.setText(R.string.sos);
                    }
                    if (e.getActionMasked() == MotionEvent.ACTION_UP) v.performClick();
                    return true;
                default:
                    return true;
            }
        });
        root.addView(sos);

        setContentView(scroll);
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return r;
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    private View tile(String icon, String label, int color, View.OnClickListener click) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Actions.rounded(this, color));
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(click);
        t.setContentDescription(label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Actions.dp(this, 140), 1);
        int m = Actions.dp(this, 6);
        lp.setMargins(m, m, m, m);
        t.setLayoutParams(lp);

        TextView i = text(icon, 46, Color.WHITE);
        i.setGravity(Gravity.CENTER);
        TextView l = text(label, 24, Color.WHITE);
        l.setTypeface(Typeface.DEFAULT_BOLD);
        l.setGravity(Gravity.CENTER);
        t.addView(i);
        t.addView(l);
        return t;
    }

    private Button bigButton(String label, int bg, int fg, int heightDp) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(fg);
        b.setBackground(Actions.rounded(this, bg));
        b.setStateListAnimator(null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Actions.dp(this, heightDp));
        int m = Actions.dp(this, 6);
        lp.setMargins(m, m, m, m);
        b.setLayoutParams(lp);
        return b;
    }

    // ---------------------------------------------------------------- Apps

    private void openDialer() {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL));
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.not_installed, getString(R.string.phone)));
        }
    }

    private void openWhatsApp() {
        if (Actions.openApp(this, "com.whatsapp")) return;
        if (Actions.openApp(this, "com.whatsapp.w4b")) return;
        toast(getString(R.string.not_installed, "WhatsApp"));
    }

    private void openCamera() {
        try {
            startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.not_installed, getString(R.string.camera)));
        }
    }

    private void openPay() {
        String chosen = prefs.payPackage();
        if (!chosen.isEmpty() && Actions.openApp(this, chosen)) return;
        for (String p : Prefs.PAY_PACKAGES) if (Actions.openApp(this, p)) return;
        toast(getString(R.string.not_installed, "Google Pay / PhonePe / Paytm / BHIM"));
    }

    // ---------------------------------------------------------------- Calling

    /** Shows "Calling NAME" for 3 seconds so a wrong tap can be cancelled, then calls. */
    private void confirmCall(Prefs.Contact c) {
        final boolean[] stop = {false};
        TextView msg = text(getString(R.string.calling) + "\n" + c.name, 34, Color.WHITE);
        msg.setGravity(Gravity.CENTER);
        msg.setTypeface(Typeface.DEFAULT_BOLD);
        int p = Actions.dp(this, 24);
        msg.setPadding(p, p, p, p);

        final AlertDialog d = new AlertDialog.Builder(this)
                .setView(msg)
                .setPositiveButton(R.string.call_now, (x, w) -> { stop[0] = true; Actions.call(this, c.phone); })
                .setNegativeButton(R.string.cancel, (x, w) -> stop[0] = true)
                .setOnCancelListener(x -> stop[0] = true)
                .create();
        d.show();
        enlarge(d);
        handler.postDelayed(() -> {
            if (!stop[0] && d.isShowing()) {
                stop[0] = true;
                d.dismiss();
                Actions.call(this, c.phone);
            }
        }, 3000);
    }

    private void enlarge(AlertDialog d) {
        Button pos = d.getButton(AlertDialog.BUTTON_POSITIVE);
        Button neg = d.getButton(AlertDialog.BUTTON_NEGATIVE);
        if (pos != null) pos.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        if (neg != null) neg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
    }

    // ---------------------------------------------------------------- Voice

    private void startVoice() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.lang());
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt));
        try {
            startActivityForResult(i, REQ_VOICE);
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.voice_unavailable));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_VOICE || resultCode != RESULT_OK || data == null) return;
        ArrayList<String> heard = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (heard == null || heard.isEmpty()) { toast(getString(R.string.voice_no_match)); return; }

        // 1. A family contact? Pick the longest matching word, so "Raju bhai" beats "Raju".
        Prefs.Contact best = null;
        int bestLen = 0;
        for (String h : heard) {
            String said = h.toLowerCase(Locale.ROOT).trim();
            for (Prefs.Contact c : prefs.contacts()) {
                for (String k : c.keywords()) {
                    if (matches(said, k) && k.length() > bestLen) { best = c; bestLen = k.length(); }
                }
            }
        }
        if (best != null) { confirmCall(best); return; }

        // 2. A help word?
        for (String h : heard) {
            String said = h.toLowerCase(Locale.ROOT).trim();
            for (String w : SOS_WORDS) {
                if (matches(said, w)) { askSos(); return; }
            }
        }

        // 3. Anyone in the phone's own contacts.
        List<Prefs.Contact> found = searchPhoneContacts(heard);
        if (found.size() == 1) { confirmCall(found.get(0)); return; }
        if (found.size() > 1) { chooseContact(found); return; }

        toast(getString(R.string.voice_no_match));
    }

    /** Removes "call", "karo", "ko"... so only the name is left. */
    private static String cleanSpeech(String heard) {
        StringBuilder b = new StringBuilder();
        outer:
        for (String w : heard.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
            for (String f : FILLER_WORDS) if (w.equals(f)) continue outer;
            if (b.length() > 0) b.append(' ');
            b.append(w);
        }
        return b.toString();
    }

    /** Full name said = best. Otherwise each part of the name that was said counts. */
    private static int score(String said, String contactName) {
        if (said.isEmpty()) return 0;
        if (matches(said, contactName)) return 1000 + contactName.length();
        int s = 0;
        for (String part : contactName.split("[\\s.,()_-]+")) {
            if (part.length() >= 3 && matches(said, part)) s += 10 + part.length();
        }
        return s;
    }

    /** Finds the best-matching people in the phone's contacts (at most 6). */
    private List<Prefs.Contact> searchPhoneContacts(List<String> heard) {
        List<Prefs.Contact> out = new ArrayList<>();
        if (!Actions.has(this, Manifest.permission.READ_CONTACTS)) {
            toast("Contacts permission is off. Allow it in Settings → Apps → Simple Phone.");
            return out;
        }
        List<String> said = new ArrayList<>();
        for (String h : heard) said.add(cleanSpeech(h));

        String[] cols = {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };
        Set<String> seen = new HashSet<>();
        int best = 0;
        try (Cursor c = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI, cols, null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")) {
            if (c == null) return out;
            while (c.moveToNext()) {
                String name = c.getString(0);
                String number = c.getString(1);
                if (name == null || number == null) continue;
                String lower = name.toLowerCase(Locale.ROOT).trim();
                int s = 0;
                for (String x : said) s = Math.max(s, score(x, lower));
                if (s == 0 || s < best) continue;
                if (s > best) { best = s; out.clear(); seen.clear(); }
                if (seen.add(lower) && out.size() < 6) out.add(new Prefs.Contact(name, "", number));
            }
        } catch (Exception ignored) { }
        return out;
    }

    /** Several people match (e.g. two "Raju"): show a big list to pick from. */
    private void chooseContact(final List<Prefs.Contact> list) {
        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++) names[i] = list.get(i).name;
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, names) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView t = (TextView) super.getView(position, convertView, parent);
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
                int p = Actions.dp(MainActivity.this, 14);
                t.setPadding(p, p, p, p);
                return t;
            }
        };
        new AlertDialog.Builder(this)
                .setTitle("Who do you want to call?")
                .setAdapter(adapter, (d, which) -> confirmCall(list.get(which)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static boolean matches(String said, String keyword) {
        if (keyword.isEmpty()) return false;
        if ((" " + said + " ").contains(" " + keyword + " ")) return true;
        return keyword.length() >= 4 && said.contains(keyword);
    }

    // ---------------------------------------------------------------- SOS

    private void askSos() {
        AlertDialog d = new AlertDialog.Builder(this)
                .setMessage(R.string.sos_confirm)
                .setPositiveButton(R.string.sos_yes, (x, w) -> triggerSos())
                .setNegativeButton(R.string.no, null)
                .create();
        d.show();
        enlarge(d);
    }

    /**
     * 1) SMS every emergency number at once (with the last known location if there is one),
     * 2) call the first emergency number (or 112 if none are set),
     * 3) send a second SMS with the fresh GPS location as soon as the phone gets it.
     */
    private void triggerSos() {
        final List<String> numbers = prefs.emergency();
        final String who = prefs.name();

        if (numbers.isEmpty()) {
            Actions.call(this, "112");
            return;
        }

        Location last = lastKnownLocation();
        String first = "SOS! " + who + " needs help. Please call now."
                + (last != null ? " Last location: " + mapLink(last) : " Sending location soon.");
        int sent = Actions.sendSms(this, numbers, first);
        if (sent > 0) toast(getString(R.string.sos_sent));

        freshLocation(loc -> Actions.sendSms(this, numbers,
                "SOS location of " + who + " (now): " + mapLink(loc)));

        Actions.call(this, numbers.get(0));
    }

    private static String mapLink(Location l) {
        return String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f",
                l.getLatitude(), l.getLongitude());
    }

    private Location lastKnownLocation() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;
        Location best = null;
        try {
            for (String p : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
        } catch (SecurityException ignored) { }
        return best;
    }

    private void freshLocation(Consumer<Location> callback) {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return;
        final AtomicBoolean done = new AtomicBoolean(false);
        final Consumer<Location> once = l -> {
            if (l != null && done.compareAndSet(false, true)) callback.accept(l);
        };
        String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER};
        for (String p : providers) {
            try {
                if (!lm.isProviderEnabled(p)) continue;
                if (Build.VERSION.SDK_INT >= 30) {
                    lm.getCurrentLocation(p, null, getMainExecutor(), once);
                } else {
                    lm.requestSingleUpdate(p, new LocationListener() {
                        @Override public void onLocationChanged(Location l) { once.accept(l); }
                        @Override public void onStatusChanged(String s, int i, Bundle b) { }
                        @Override public void onProviderEnabled(String s) { }
                        @Override public void onProviderDisabled(String s) { }
                    }, Looper.getMainLooper());
                }
            } catch (SecurityException | IllegalArgumentException ignored) { }
        }
    }

    private void vibrate() {
        Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (v == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            v.vibrate(VibrationEffect.createOneShot(800, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            v.vibrate(800);
        }
    }

    // ---------------------------------------------------------------- Settings (PIN)

    private void askPin() {
        final EditText in = new EditText(this);
        in.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        in.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        in.setGravity(Gravity.CENTER);
        new AlertDialog.Builder(this)
                .setTitle(R.string.enter_pin)
                .setView(in)
                .setPositiveButton(R.string.ok, (d, w) -> {
                    if (in.getText().toString().equals(prefs.pin())) {
                        startActivity(new Intent(this, SettingsActivity.class));
                    } else {
                        toast(getString(R.string.wrong_pin));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
