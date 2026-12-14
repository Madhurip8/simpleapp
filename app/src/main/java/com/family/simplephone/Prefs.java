package com.family.simplephone;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Stores everything the family sets up (contacts, emergency numbers, PIN...). */
public class Prefs {
    public static final int MAX_CONTACTS = 6;
    public static final int MAX_EMERGENCY = 5;

    /** UPI apps the Pay button can open, in the order they are tried. */
    public static final String[] PAY_PACKAGES = {
            "com.google.android.apps.nbu.paisa.user",
            "com.phonepe.app",
            "net.one97.paytm",
            "in.org.npci.upiapp"
    };
    public static final String[] PAY_NAMES = {"Google Pay", "PhonePe", "Paytm", "BHIM"};

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getSharedPreferences("simple_phone", Context.MODE_PRIVATE);
    }

    public String pin() { return sp.getString("pin", "1234"); }
    public String name() { return sp.getString("name", "Grandfather"); }
    public String lang() { return sp.getString("lang", "en-IN"); }
    public String payPackage() { return sp.getString("pay", ""); }

    public static class Contact {
        public final String name;
        public final String words;
        public final String phone;

        public Contact(String name, String words, String phone) {
            this.name = name == null ? "" : name.trim();
            this.words = words == null ? "" : words.trim();
            this.phone = phone == null ? "" : phone.trim();
        }

        public boolean isValid() { return !name.isEmpty() && !phone.isEmpty(); }

        /** The name plus every comma-separated voice word, lower-case. */
        public List<String> keywords() {
            List<String> k = new ArrayList<>();
            if (!name.isEmpty()) k.add(name.toLowerCase(Locale.ROOT));
            for (String w : words.split(",")) {
                String t = w.trim().toLowerCase(Locale.ROOT);
                if (!t.isEmpty()) k.add(t);
            }
            return k;
        }
    }

    public List<Contact> contacts() {
        List<Contact> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("contacts", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Contact(o.optString("name"), o.optString("words"), o.optString("phone")));
            }
        } catch (Exception ignored) { }
        return out;
    }

    public List<String> emergency() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("emergency", "[]"));
            for (int i = 0; i < a.length(); i++) {
                String n = a.optString(i).trim();
                if (!n.isEmpty()) out.add(n);
            }
        } catch (Exception ignored) { }
        return out;
    }

    public void save(String name, String pin, String lang, String pay,
                     List<Contact> contacts, List<String> emergency) {
        JSONArray c = new JSONArray();
        try {
            for (Contact x : contacts) {
                JSONObject o = new JSONObject();
                o.put("name", x.name);
                o.put("words", x.words);
                o.put("phone", x.phone);
                c.put(o);
            }
        } catch (Exception ignored) { }
        JSONArray e = new JSONArray();
        for (String n : emergency) e.put(n);

        sp.edit()
                .putString("name", name)
                .putString("pin", pin)
                .putString("lang", lang)
                .putString("pay", pay)
                .putString("contacts", c.toString())
                .putString("emergency", e.toString())
                .apply();
    }
}
