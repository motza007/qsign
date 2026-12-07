package com.pmdeveloper.qsign;

import com.pmdeveloper.qsign.SignModels.InkColor;
import com.pmdeveloper.qsign.SignModels.PagePlacement;
import com.pmdeveloper.qsign.SignModels.PlacementType;
import com.pmdeveloper.qsign.SignModels.SavedSignature;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java placement manager, executive stamp presets, and coordinate hit-testing/clamping helpers.
 */
public final class SignCore {

    public static final String[] EXECUTIVE_STAMPS_EN = {
            "APPROVED",
            "PAID",
            "CONFIDENTIAL",
            "VERIFIED",
            "RECEIVED"
    };

    public static final String[] EXECUTIVE_STAMPS_TH = {
            "อนุมัติแล้ว / APPROVED",
            "ชำระแล้ว / PAID",
            "สำเนาถูกต้อง",
            "ตรวจรับแล้ว / VERIFIED",
            "ลับเฉพาะ / CONFIDENTIAL"
    };

    private SignCore() {}

    public static String todayDate() {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());
    }

    public static PagePlacement createSignaturePlacement(
            int pageIndex, float cx, float cy, float scale, InkColor color, SavedSignature sig) {
        float w = 0.26f * Math.max(0.5f, Math.min(1.8f, scale));
        float h = 0.10f * Math.max(0.5f, Math.min(1.8f, scale));
        return new PagePlacement(pageIndex, PlacementType.SIGNATURE, cx, cy, w, h, color, "", sig);
    }

    public static PagePlacement createStampPlacement(
            int pageIndex, float cx, float cy, String stampText, InkColor color) {
        return new PagePlacement(pageIndex, PlacementType.STAMP, cx, cy, 0.30f, 0.075f, color, stampText, null);
    }

    public static PagePlacement createTextPlacement(
            int pageIndex, float cx, float cy, String text, InkColor color) {
        return new PagePlacement(pageIndex, PlacementType.TEXT, cx, cy, 0.28f, 0.055f, color, text, null);
    }

    public static List<PagePlacement> filterByPage(List<PagePlacement> all, int pageIndex) {
        List<PagePlacement> out = new ArrayList<>();
        if (all == null) return out;
        for (PagePlacement p : all) {
            if (p.pageIndex == pageIndex) out.add(p);
        }
        return out;
    }

    public static PagePlacement findTopHit(List<PagePlacement> all, int pageIndex, float nx, float ny) {
        if (all == null) return null;
        for (int i = all.size() - 1; i >= 0; i--) {
            PagePlacement p = all.get(i);
            if (p.pageIndex != pageIndex) continue;
            float hw = p.widthNorm * 0.5f;
            float hh = p.heightNorm * 0.5f;
            if (nx >= p.centerX - hw && nx <= p.centerX + hw && ny >= p.centerY - hh && ny <= p.centerY + hh) {
                return p;
            }
        }
        return null;
    }
}
