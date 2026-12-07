package com.pmdeveloper.qsign;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Pure-Java domain models for QSign multi-page PDF signing, executive stamps, and text/date placements.
 */
public final class SignModels {

    public enum PlacementType { SIGNATURE, STAMP, TEXT }

    public enum InkColor {
        INDIGO(0xFF1D4ED8, "Blue Ink", "หมึกน้ำเงิน"),
        BLACK(0xFF111827, "Black Ink", "หมึกดำ"),
        CRIMSON(0xFFBE123C, "Crimson Ink", "หมึกแดง"),
        EMERALD(0xFF047857, "Green Ink", "หมึกเขียว");

        public final int argb;
        public final String labelEn;
        public final String labelTh;

        InkColor(int argb, String labelEn, String labelTh) {
            this.argb = argb;
            this.labelEn = labelEn;
            this.labelTh = labelTh;
        }
    }

    public static final class StrokePoint {
        public final float nx;
        public final float ny;

        public StrokePoint(float nx, float ny) {
            this.nx = clamp01(nx);
            this.ny = clamp01(ny);
        }
    }

    public static final class SavedSignature {
        public final String id;
        public String label;
        public final List<List<StrokePoint>> strokes = new ArrayList<>();

        public SavedSignature(String label) {
            this.id = UUID.randomUUID().toString();
            this.label = label == null ? "Signature" : label;
        }

        public boolean isEmpty() {
            for (List<StrokePoint> s : strokes) {
                if (!s.isEmpty()) return false;
            }
            return true;
        }
    }

    public static final class PagePlacement {
        public final String id;
        public final int pageIndex;
        public final PlacementType type;
        public float centerX;
        public float centerY;
        public float widthNorm;
        public float heightNorm;
        public InkColor inkColor;
        public String textContent;
        public SavedSignature signatureRef;

        public PagePlacement(
                int pageIndex,
                PlacementType type,
                float centerX,
                float centerY,
                float widthNorm,
                float heightNorm,
                InkColor inkColor,
                String textContent,
                SavedSignature signatureRef
        ) {
            this.id = UUID.randomUUID().toString();
            this.pageIndex = Math.max(0, pageIndex);
            this.type = type;
            this.centerX = clamp01(centerX);
            this.centerY = clamp01(centerY);
            this.widthNorm = Math.max(0.08f, Math.min(0.85f, widthNorm));
            this.heightNorm = Math.max(0.04f, Math.min(0.45f, heightNorm));
            this.inkColor = inkColor != null ? inkColor : InkColor.INDIGO;
            this.textContent = textContent != null ? textContent : "";
            this.signatureRef = signatureRef;
        }
    }

    public static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private SignModels() {}
}
