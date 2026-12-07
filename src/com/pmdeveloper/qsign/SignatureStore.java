package com.pmdeveloper.qsign;

import android.content.Context;
import android.content.SharedPreferences;

import com.pmdeveloper.qsign.SignModels.SavedSignature;
import com.pmdeveloper.qsign.SignModels.StrokePoint;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Local JSON persistence for reusable signatures inside private app SharedPreferences.
 */
public final class SignatureStore {

    private static final String PREFS = "qsign_signatures";
    private static final String KEY_LIST = "saved_list_json";

    private SignatureStore() {}

    public static List<SavedSignature> loadAll(Context ctx) {
        List<SavedSignature> list = new ArrayList<>();
        String raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LIST, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                SavedSignature sig = new SavedSignature(obj.optString("label", "Signature"));
                JSONArray strokesArr = obj.optJSONArray("strokes");
                if (strokesArr != null) {
                    for (int j = 0; j < strokesArr.length(); j++) {
                        JSONArray pts = strokesArr.getJSONArray(j);
                        List<StrokePoint> stroke = new ArrayList<>();
                        for (int k = 0; k < pts.length(); k++) {
                            JSONArray xy = pts.getJSONArray(k);
                            stroke.add(new StrokePoint((float) xy.getDouble(0), (float) xy.getDouble(1)));
                        }
                        if (!stroke.isEmpty()) sig.strokes.add(stroke);
                    }
                }
                if (!sig.isEmpty()) list.add(sig);
            }
        } catch (Throwable ignored) {}
        return list;
    }

    public static void saveAll(Context ctx, List<SavedSignature> list) {
        try {
            JSONArray arr = new JSONArray();
            for (SavedSignature sig : list) {
                if (sig.isEmpty()) continue;
                JSONObject obj = new JSONObject();
                obj.put("label", sig.label);
                JSONArray strokesArr = new JSONArray();
                for (List<StrokePoint> stroke : sig.strokes) {
                    JSONArray pts = new JSONArray();
                    for (StrokePoint sp : stroke) {
                        JSONArray xy = new JSONArray();
                        xy.put(Math.round(sp.nx * 1000f) / 1000.0);
                        xy.put(Math.round(sp.ny * 1000f) / 1000.0);
                        pts.put(xy);
                    }
                    strokesArr.put(pts);
                }
                obj.put("strokes", strokesArr);
                arr.put(obj);
            }
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LIST, arr.toString())
                    .apply();
        } catch (Throwable ignored) {}
    }
}
