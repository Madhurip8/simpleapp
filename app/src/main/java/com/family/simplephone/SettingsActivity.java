package com.family.simplephone;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Family-only setup screen, opened by holding the clock and typing the PIN. */
public class SettingsActivity extends Activity {

    private static final int BG = 0xFF101418;

    private Prefs prefs;
    private LinearLayout root;
    private EditText name, pin;
    private RadioGroup langGroup, payGroup;
    private final EditText[][] contactFields = new EditText[Prefs.MAX_CONTACTS][3];
    private final EditText[] emergencyFields = new EditText[Prefs.MAX_EMERGENCY];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Actions.dp(this, 16);
        root.setPadding(p, p, p, p * 3);
        scroll.addView(root);

        title("Simple Phone setup");

        header("About the user");
        name = field("Name used in SOS messages (e.g. Dadaji)", prefs.name(), InputType.TYPE_CLASS_TEXT);
        pin = field("Settings PIN (at least 4 digits)", prefs.pin(),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);

        header("Voice language");
        note("For Hindi, type the voice words in Hindi script too (e.g. बेटा).");
        langGroup = new RadioGroup(this);
        addRadio(langGroup, "English (India)", "en-IN", prefs.lang());
        addRadio(langGroup, "Hindi", "hi-IN", prefs.lang());
        root.addView(langGroup);

        header("Family contacts (big buttons)");
        note("Voice calling also works for ANYONE saved in the phone's Contacts: he just says their name. These 6 are extra big buttons, plus nicknames.");
        note("Voice words: what he will say, separated by commas. Example: beta, bete, raju");
        List<Prefs.Contact> saved = prefs.contacts();
        for (int i = 0; i < Prefs.MAX_CONTACTS; i++) {
            Prefs.Contact c = i < saved.size() ? saved.get(i) : new Prefs.Contact("", "", "");
            sub("Contact " + (i + 1));
            contactFields[i][0] = field("Name on button", c.name, InputType.TYPE_CLASS_TEXT);
            contactFields[i][1] = field("Voice words", c.words, InputType.TYPE_CLASS_TEXT);
            contactFields[i][2] = field("Phone number", c.phone, InputType.TYPE_CLASS_PHONE);
        }

        header("SOS: who gets the help message");
        note("Up to 5 numbers. ALL of them get an SMS with his location. "
                + "The FIRST number is also called, so put the person most likely to answer first. "
                + "If none are set, SOS calls 112.");
        List<String> em = prefs.emergency();
        for (int i = 0; i < Prefs.MAX_EMERGENCY; i++) {
            emergencyFields[i] = field("Emergency number " + (i + 1),
                    i < em.size() ? em.get(i) : "", InputType.TYPE_CLASS_PHONE);
        }

        header("Pay button opens");
        payGroup = new RadioGroup(this);
        addRadio(payGroup, "Automatic (first one installed)", "", prefs.payPackage());
        for (int i = 0; i < Prefs.PAY_PACKAGES.length; i++) {
            if (Actions.isInstalled(this, Prefs.PAY_PACKAGES[i])) {
                addRadio(payGroup, Prefs.PAY_NAMES[i], Prefs.PAY_PACKAGES[i], prefs.payPackage());
            }
        }
        root.addView(payGroup);

        button("Save", 0xFF2E7D32, v -> { if (save()) finish(); });
        button("Save and send a test SOS SMS", 0xFF455A64, v -> {
            if (!save()) return;
            int n = Actions.sendSms(this, prefs.emergency(),
                    "TEST from " + prefs.name() + "'s Simple Phone. SOS messages will come like this.");
            toast(n > 0 ? "Test SMS sent to " + n + " number(s)" : "No SMS sent. Check numbers and SMS permission.");
        });

        header("Switch back to the old home screen");
        note("Tap below, then choose the phone's original home app (e.g. One UI Home, "
                + "System launcher, Pixel Launcher). To come back, choose Simple Phone again. "
                + "Uninstalling this app also brings the old screen back.");
        button("Choose home screen", 0xFF1565C0, v -> openHomeSettings());
        button("Open phone Settings", 0xFF455A64, v -> {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (Exception ignored) { }
        });
        button("Close without saving", 0xFF37474F, v -> finish());

        setContentView(scroll);
    }

    private boolean save() {
        String newPin = pin.getText().toString().trim();
        if (newPin.length() < 4) {
            toast("PIN must be at least 4 digits");
            return false;
        }
        List<Prefs.Contact> contacts = new ArrayList<>();
        for (EditText[] f : contactFields) {
            Prefs.Contact c = new Prefs.Contact(f[0].getText().toString(),
                    f[1].getText().toString(), f[2].getText().toString());
            if (c.isValid()) contacts.add(c);
        }
        List<String> em = new ArrayList<>();
        for (EditText f : emergencyFields) {
            String n = f.getText().toString().trim();
            if (!n.isEmpty()) em.add(n);
        }
        String nm = name.getText().toString().trim();
        prefs.save(nm.isEmpty() ? "Grandfather" : nm, newPin,
                checkedTag(langGroup, "en-IN"), checkedTag(payGroup, ""), contacts, em);
        toast("Saved");
        return true;
    }

    private void openHomeSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (Exception ignored) { }
            toast("Go to Settings → Apps → Default apps → Home app");
        }
    }

    // ---------------------------------------------------------------- small UI helpers

    private void title(String s) {
        TextView t = label(s, 28, Color.WHITE);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(t);
    }

    private void header(String s) {
        TextView t = label(s, 21, 0xFFFFD54F);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, Actions.dp(this, 22), 0, Actions.dp(this, 4));
        root.addView(t);
    }

    private void sub(String s) {
        TextView t = label(s, 16, 0xFF90A4AE);
        t.setPadding(0, Actions.dp(this, 10), 0, 0);
        root.addView(t);
    }

    private void note(String s) {
        root.addView(label(s, 15, 0xFFB0BEC5));
    }

    private TextView label(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    private EditText field(String hint, String value, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setInputType(type);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xFF78909C);
        e.setSingleLine(true);
        root.addView(e);
        return e;
    }

    private void addRadio(RadioGroup g, String text, String tag, String current) {
        RadioButton r = new RadioButton(this);
        r.setId(View.generateViewId());
        r.setText(text);
        r.setTag(tag);
        r.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        r.setTextColor(Color.WHITE);
        g.addView(r);
        if (tag.equals(current)) g.check(r.getId());
        else if (g.getCheckedRadioButtonId() == View.NO_ID && g.getChildCount() == 1) g.check(r.getId());
    }

    private String checkedTag(RadioGroup g, String fallback) {
        int id = g.getCheckedRadioButtonId();
        if (id == View.NO_ID) return fallback;
        View v = g.findViewById(id);
        return v != null && v.getTag() != null ? v.getTag().toString() : fallback;
    }

    private void button(String text, int color, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        b.setTextColor(Color.WHITE);
        b.setBackground(Actions.rounded(this, color));
        b.setStateListAnimator(null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Actions.dp(this, 60));
        lp.setMargins(0, Actions.dp(this, 10), 0, 0);
        b.setLayoutParams(lp);
        b.setOnClickListener(click);
        root.addView(b);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
