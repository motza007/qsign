package com.pmdeveloper.qsign;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DailyQuotaManager {

    private static final String PREFS = "qsign_quota";
    private static final String KEY_DATE = "quota_date";
    private static final String KEY_USED = "quota_used";
    private static final String KEY_BONUS = "quota_bonus";
    public static final int FREE_DAILY_LIMIT = 6;
    public static final int REWARD_BONUS_PACK = 10;

    private final SharedPreferences prefs;

    public DailyQuotaManager(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        rolloverIfNeeded();
    }

    private String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private void rolloverIfNeeded() {
        String today = todayKey();
        if (!today.equals(prefs.getString(KEY_DATE, ""))) {
            prefs.edit()
                    .putString(KEY_DATE, today)
                    .putInt(KEY_USED, 0)
                    .putInt(KEY_BONUS, 0)
                    .apply();
        }
    }

    public int getRemainingQuota() {
        rolloverIfNeeded();
        int total = FREE_DAILY_LIMIT + prefs.getInt(KEY_BONUS, 0);
        int used = prefs.getInt(KEY_USED, 0);
        return Math.max(0, total - used);
    }

    public boolean tryConsume(boolean isPro) {
        if (isPro) {
            return true;
        }
        rolloverIfNeeded();
        if (getRemainingQuota() <= 0) {
            return false;
        }
        prefs.edit().putInt(KEY_USED, prefs.getInt(KEY_USED, 0) + 1).apply();
        return true;
    }

    public void grantRewardBonus() {
        rolloverIfNeeded();
        prefs.edit().putInt(KEY_BONUS, prefs.getInt(KEY_BONUS, 0) + REWARD_BONUS_PACK).apply();
    }
}
