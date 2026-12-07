package com.pmdeveloper.qsign;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class SignTheme {

    public final boolean dark;
    public final int surfaceBg;
    public final int frostedCard;
    public final int pillBg;
    public final int rimColor;
    public final int ink;
    public final int muted;
    public final int accentStart;
    public final int accentEnd;
    public final int accentLip;
    public final int neutralStart;
    public final int neutralEnd;
    public final int neutralLip;

    public SignTheme(boolean dark) {
        this.dark = dark;
        if (dark) {
            surfaceBg = 0xFF090914;
            frostedCard = 0xD6141326;
            pillBg = 0xCC211E3A;
            rimColor = 0x29FFFFFF;
            ink = 0xFFF3F2FC;
            muted = 0xFF9A96BA;
            accentStart = 0xFF4F46E5;
            accentEnd = 0xFF4338CA;
            accentLip = 0xFF312E81;
            neutralStart = 0xFF252342;
            neutralEnd = 0xFF1B1932;
            neutralLip = 0xFF100F21;
        } else {
            surfaceBg = 0xFFF4F3FC;
            frostedCard = 0xD8FFFFFF;
            pillBg = 0xE6FFFFFF;
            rimColor = 0xFFFFFFFF;
            ink = 0xFF141229;
            muted = 0xFF635F82;
            accentStart = 0xFF4F46E5;
            accentEnd = 0xFF4338CA;
            accentLip = 0xFF312E81;
            neutralStart = 0xFFFFFFFF;
            neutralEnd = 0xFFEDEBFB;
            neutralLip = 0xFFD2CEEE;
        }
    }

    public static int dp(Context ctx, float dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    public Drawable cardDrawable(Context ctx, float radiusDp) {
        GradientDrawable body = new GradientDrawable();
        body.setShape(GradientDrawable.RECTANGLE);
        body.setCornerRadius(dp(ctx, radiusDp));
        body.setColor(frostedCard);
        body.setStroke(dp(ctx, 1f), rimColor);
        return body;
    }

    /** 2.5D Satin Slab button (2dp bevel underside lip + smooth satin face) */
    public Drawable satinSlabDrawable(Context ctx, boolean primary, float radiusDp) {
        int r = dp(ctx, radiusDp);
        int lipPx = dp(ctx, 2f);

        GradientDrawable lip = new GradientDrawable();
        lip.setShape(GradientDrawable.RECTANGLE);
        lip.setCornerRadius(r);
        lip.setColor(primary ? accentLip : neutralLip);

        GradientDrawable face = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{primary ? accentStart : neutralStart, primary ? accentEnd : neutralEnd}
        );
        face.setShape(GradientDrawable.RECTANGLE);
        face.setCornerRadius(r);
        face.setStroke(dp(ctx, 0.75f), primary ? 0x33FFFFFF : (dark ? 0x24FFFFFF : 0xCCFFFFFF));

        LayerDrawable layers = new LayerDrawable(new Drawable[]{lip, face});
        layers.setLayerInset(1, 0, 0, 0, lipPx);
        return layers;
    }

    public Drawable pillDrawable(Context ctx, boolean active) {
        if (active) return satinSlabDrawable(ctx, true, 20f);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(ctx, 20f));
        d.setColor(pillBg);
        d.setStroke(dp(ctx, 0.75f), rimColor);
        return d;
    }

    public LinearLayout buildSatinButton(Context ctx, int iconRes, String label, boolean primary) {
        LinearLayout btn = new LinearLayout(ctx);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(satinSlabDrawable(ctx, primary, 14f));
        int pxH = dp(ctx, 10f);
        int pxV = dp(ctx, 10f);
        btn.setPadding(pxH, pxV, pxH, pxV + dp(ctx, 1.5f));
        btn.setMinimumHeight(dp(ctx, 48f));
        btn.setClickable(true);
        btn.setFocusable(true);

        int fg = primary ? Color.WHITE : ink;
        if (iconRes != 0) {
            ImageView iv = new ImageView(ctx);
            iv.setImageResource(iconRes);
            iv.setColorFilter(fg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, 17f), dp(ctx, 17f));
            lp.rightMargin = dp(ctx, 6f);
            btn.addView(iv, lp);
        }

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(fg);
        tv.setTextSize(13f);
        tv.setMaxLines(1);
        tv.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        btn.addView(tv);
        return btn;
    }
}
