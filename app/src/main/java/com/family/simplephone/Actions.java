package com.family.simplephone;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.telephony.SmsManager;
import android.util.TypedValue;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Small shared helpers: calling, SMS, opening apps, sizes. */
public final class Actions {
    private Actions() { }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    public static GradientDrawable rounded(Context c, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, 22));
        return g;
    }

    public static boolean has(Context c, String permission) {
        return c.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    /** Calls straight away if allowed, otherwise opens the dialer with the number filled in. */
    public static void call(Activity a, String number) {
        Uri uri = Uri.parse("tel:" + Uri.encode(number));
        String action = has(a, Manifest.permission.CALL_PHONE) ? Intent.ACTION_CALL : Intent.ACTION_DIAL;
        try {
            a.startActivity(new Intent(action, uri));
        } catch (Exception e) {
            try { a.startActivity(new Intent(Intent.ACTION_DIAL, uri)); } catch (Exception ignored) { }
        }
    }

    /** Sends the text to every number. Returns how many were sent. */
    public static int sendSms(Context c, List<String> numbers, String text) {
        if (!has(c, Manifest.permission.SEND_SMS)) {
            Toast.makeText(c, "SMS permission is off", Toast.LENGTH_LONG).show();
            return 0;
        }
        SmsManager sms;
        if (Build.VERSION.SDK_INT >= 31) {
            sms = c.getSystemService(SmsManager.class);
        } else {
            sms = SmsManager.getDefault();
        }
        if (sms == null) return 0;
        int sent = 0;
        for (String n : numbers) {
            try {
                ArrayList<String> parts = sms.divideMessage(text);
                sms.sendMultipartTextMessage(n, null, parts, null, null);
                sent++;
            } catch (Exception ignored) { }
        }
        return sent;
    }

    public static boolean openApp(Activity a, String pkg) {
        Intent i = a.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) return false;
        try {
            a.startActivity(i);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    public static boolean isInstalled(Context c, String pkg) {
        return c.getPackageManager().getLaunchIntentForPackage(pkg) != null;
    }
}
