package com.pmdeveloper.qsign;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import com.pmdeveloper.qsign.SignModels.PagePlacement;
import com.pmdeveloper.qsign.SignModels.PlacementType;
import com.pmdeveloper.qsign.SignModels.SavedSignature;
import com.pmdeveloper.qsign.SignModels.StrokePoint;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom Canvas Views for QSign:
 * 1. SignBackdropView: Indigo/Champagne 3D ambient spheres behind frosted Liquid Glass cards.
 * 2. PdfPageSignerView: Interactive whole-page PDF viewer supporting tap placement & drag repositioning.
 * 3. SignaturePadView: Multi-stroke pen canvas exporting normalized 0..1 strokes.
 */
public final class SignCanvasViews {

    private SignCanvasViews() {}

    public static final class SignBackdropView extends View {
        private final boolean dark;
        private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public SignBackdropView(Context ctx, boolean dark) {
            super(ctx);
            this.dark = dark;
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            c.drawColor(dark ? 0xFF090914 : 0xFFF4F3FC);

            float r1 = w * 0.48f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.14f, h * 0.12f, r1,
                    new int[]{dark ? 0x554F46E5 : 0x44818CF8, 0x004F46E5},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.14f, h * 0.12f, r1, orbPaint);

            float r2 = w * 0.42f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.88f, h * 0.42f, r2,
                    new int[]{dark ? 0x44E11D48 : 0x3DF472B6, 0x00E11D48},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.88f, h * 0.42f, r2, orbPaint);

            float r3 = w * 0.44f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.25f, h * 0.86f, r3,
                    new int[]{dark ? 0x33F59E0B : 0x33FBBF24, 0x00F59E0B},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.25f, h * 0.86f, r3, orbPaint);
        }
    }

    public static void drawPlacement(Canvas c, float pageX, float pageY, float pageW, float pageH,
                                     PagePlacement p, boolean highlightBox) {
        float bw = p.widthNorm * pageW;
        float bh = p.heightNorm * pageH;
        float left = pageX + p.centerX * pageW - bw * 0.5f;
        float top = pageY + p.centerY * pageH - bh * 0.5f;
        RectF box = new RectF(left, top, left + bw, top + bh);

        if (highlightBox) {
            Paint sel = new Paint(Paint.ANTI_ALIAS_FLAG);
            sel.setStyle(Paint.Style.STROKE);
            sel.setStrokeWidth(2.5f);
            sel.setColor(0x994F46E5);
            sel.setPathEffect(new DashPathEffect(new float[]{10f, 6f}, 0f));
            c.drawRoundRect(box, 8f, 8f, sel);
        }

        if (p.type == PlacementType.SIGNATURE && p.signatureRef != null) {
            Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
            pen.setColor(p.inkColor.argb);
            pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeCap(Paint.Cap.ROUND);
            pen.setStrokeJoin(Paint.Join.ROUND);
            pen.setStrokeWidth(Math.max(2.6f, Math.min(pageW, pageH) * 0.0042f));

            for (List<StrokePoint> stroke : p.signatureRef.strokes) {
                if (stroke.isEmpty()) continue;
                Path path = new Path();
                StrokePoint first = stroke.get(0);
                path.moveTo(left + first.nx * bw, top + first.ny * bh);
                for (int i = 1; i < stroke.size(); i++) {
                    StrokePoint pt = stroke.get(i);
                    path.lineTo(left + pt.nx * bw, top + pt.ny * bh);
                }
                c.drawPath(path, pen);
            }
        } else if (p.type == PlacementType.STAMP) {
            Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
            border.setColor(p.inkColor.argb);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(Math.max(2.6f, bh * 0.07f));
            c.drawRoundRect(box, 8f, 8f, border);

            Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
            txt.setColor(p.inkColor.argb);
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD));
            txt.setTextSize(Math.max(12f, bh * 0.42f));
            Paint.FontMetrics fm = txt.getFontMetrics();
            float textY = box.centerY() - (fm.ascent + fm.descent) * 0.5f;
            c.drawText(p.textContent, box.centerX(), textY, txt);
        } else if (p.type == PlacementType.TEXT) {
            Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
            txt.setColor(p.inkColor.argb);
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
            txt.setTextSize(Math.max(12f, bh * 0.56f));
            Paint.FontMetrics fm = txt.getFontMetrics();
            float textY = box.centerY() - (fm.ascent + fm.descent) * 0.5f;
            c.drawText(p.textContent, box.centerX(), textY, txt);
        }
    }

    public static final class PdfPageSignerView extends View {
        public interface OnPageTapListener {
            void onTapAt(float normX, float normY);
            void onPlacementMoved();
        }

        private Bitmap pageBitmap;
        private List<PagePlacement> allPlacements;
        private int currentPageIndex;
        private String emptyHint = "Tap Open PDF to sign";
        private OnPageTapListener listener;

        private final RectF pageRect = new RectF();
        private final Paint emptyBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint emptyBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pageShadow = new Paint(Paint.ANTI_ALIAS_FLAG);

        private PagePlacement draggingItem;
        private float downX, downY;
        private boolean moved;

        public PdfPageSignerView(Context ctx) {
            super(ctx);
            emptyBg.setColor(0x1E4F46E5);
            emptyBorder.setStyle(Paint.Style.STROKE);
            emptyBorder.setStrokeWidth(3f);
            emptyBorder.setColor(0x664F46E5);
            emptyBorder.setPathEffect(new DashPathEffect(new float[]{14f, 10f}, 0f));
            hintPaint.setColor(0xFF55517A);
            hintPaint.setTextAlign(Paint.Align.CENTER);
            hintPaint.setTextSize(38f);
            pageShadow.setColor(0x1F000000);
        }

        public void bind(Bitmap bmp, List<PagePlacement> allPlacements, int pageIndex,
                         String hint, OnPageTapListener listener) {
            this.pageBitmap = bmp;
            this.allPlacements = allPlacements;
            this.currentPageIndex = pageIndex;
            if (hint != null) this.emptyHint = hint;
            this.listener = listener;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            if (pageBitmap == null) {
                RectF r = new RectF(16f, 16f, w - 16f, h - 16f);
                c.drawRoundRect(r, 22f, 22f, emptyBg);
                c.drawRoundRect(r, 22f, 22f, emptyBorder);
                c.drawText(emptyHint, w * 0.5f, h * 0.52f, hintPaint);
                return;
            }

            float pad = 12f;
            float scale = Math.min((w - pad * 2f) / pageBitmap.getWidth(), (h - pad * 2f) / pageBitmap.getHeight());
            float dw = pageBitmap.getWidth() * scale;
            float dh = pageBitmap.getHeight() * scale;
            float ox = (w - dw) * 0.5f;
            float oy = (h - dh) * 0.5f;
            pageRect.set(ox, oy, ox + dw, oy + dh);

            c.drawRoundRect(new RectF(ox + 3f, oy + 5f, ox + dw + 3f, oy + dh + 7f), 10f, 10f, pageShadow);
            c.drawBitmap(pageBitmap, null, pageRect, null);

            if (allPlacements != null) {
                for (PagePlacement p : allPlacements) {
                    if (p.pageIndex == currentPageIndex) {
                        drawPlacement(c, ox, oy, dw, dh, p, p == draggingItem);
                    }
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (pageBitmap == null || pageRect.width() <= 0f) {
                return super.onTouchEvent(ev);
            }
            float x = Math.max(pageRect.left, Math.min(pageRect.right, ev.getX()));
            float y = Math.max(pageRect.top, Math.min(pageRect.bottom, ev.getY()));
            float nx = (x - pageRect.left) / pageRect.width();
            float ny = (y - pageRect.top) / pageRect.height();

            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    downX = x;
                    downY = y;
                    moved = false;
                    draggingItem = SignCore.findTopHit(allPlacements, currentPageIndex, nx, ny);
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (draggingItem != null) {
                        if (Math.hypot(x - downX, y - downY) > 6f) {
                            moved = true;
                        }
                        draggingItem.centerX = SignModels.clamp01(nx);
                        draggingItem.centerY = SignModels.clamp01(ny);
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    if (draggingItem != null) {
                        draggingItem = null;
                        if (moved && listener != null) listener.onPlacementMoved();
                        invalidate();
                    } else if (Math.hypot(x - downX, y - downY) < 18f && listener != null) {
                        listener.onTapAt(nx, ny);
                    }
                    return true;
                default:
                    return false;
            }
        }
    }

    public static final class SignaturePadView extends View {
        private final List<List<StrokePoint>> strokes = new ArrayList<>();
        private List<StrokePoint> activeStroke;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public SignaturePadView(Context ctx, int inkColor) {
            super(ctx);
            paint.setColor(inkColor);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(7f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        public void clear() {
            strokes.clear();
            activeStroke = null;
            invalidate();
        }

        public boolean hasStrokes() {
            return !strokes.isEmpty();
        }

        public SavedSignature buildSignature(String label) {
            SavedSignature sig = new SavedSignature(label);
            for (List<StrokePoint> s : strokes) {
                sig.strokes.add(new ArrayList<>(s));
            }
            return sig;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawColor(0x0A4F46E5);
            int w = Math.max(1, getWidth());
            int h = Math.max(1, getHeight());
            for (List<StrokePoint> s : strokes) {
                if (s.isEmpty()) continue;
                Path path = new Path();
                path.moveTo(s.get(0).nx * w, s.get(0).ny * h);
                for (int i = 1; i < s.size(); i++) {
                    path.lineTo(s.get(i).nx * w, s.get(i).ny * h);
                }
                canvas.drawPath(path, paint);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int w = Math.max(1, getWidth());
            int h = Math.max(1, getHeight());
            float nx = SignModels.clamp01(ev.getX() / w);
            float ny = SignModels.clamp01(ev.getY() / h);
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    activeStroke = new ArrayList<>();
                    activeStroke.add(new StrokePoint(nx, ny));
                    strokes.add(activeStroke);
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (activeStroke != null) {
                        activeStroke.add(new StrokePoint(nx, ny));
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    if (activeStroke != null) {
                        activeStroke.add(new StrokePoint(nx, ny));
                        activeStroke = null;
                        invalidate();
                    }
                    return true;
                default:
                    return false;
            }
        }
    }
}
