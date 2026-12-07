package com.pmdeveloper.qsign;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import com.pmdeveloper.qsign.SignModels.PagePlacement;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

/**
 * Multi-page PdfRenderer + PdfDocument compositor for QSign (100% on-device).
 */
public final class SignedPdfExporter {

    private SignedPdfExporter() {}

    public static File copyUriToCache(Context ctx, Uri uri) throws Exception {
        File cacheFile = new File(ctx.getCacheDir(), "active_source.pdf");
        try (InputStream is = ctx.getContentResolver().openInputStream(uri);
             FileOutputStream fos = new FileOutputStream(cacheFile)) {
            if (is == null) throw new IllegalStateException("Cannot open selected PDF");
            byte[] buf = new byte[16384];
            int n;
            while ((n = is.read(buf)) > 0) {
                fos.write(buf, 0, n);
            }
            fos.flush();
        }
        return cacheFile;
    }

    public static File exportSignedPdf(Context ctx, File srcPdf, List<PagePlacement> placements, String outName)
            throws Exception {
        PdfDocument outDoc = new PdfDocument();
        try (ParcelFileDescriptor pfd = ParcelFileDescriptor.open(srcPdf, ParcelFileDescriptor.MODE_READ_ONLY);
             PdfRenderer renderer = new PdfRenderer(pfd)) {
            int count = renderer.getPageCount();
            Paint bmpPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

            for (int i = 0; i < count; i++) {
                PdfRenderer.Page page = renderer.openPage(i);
                int ptW = Math.max(200, page.getWidth());
                int ptH = Math.max(200, page.getHeight());
                // Render underlying page at crisp 2x print density while keeping PDF page point dimensions
                int bmpW = Math.min(2400, ptW * 2);
                int bmpH = Math.min(3400, ptH * 2);
                Bitmap pageBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888);
                pageBmp.eraseColor(Color.WHITE);
                page.render(pageBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                page.close();

                PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(ptW, ptH, i + 1).create();
                PdfDocument.Page outPage = outDoc.startPage(info);
                Canvas c = outPage.getCanvas();
                c.drawBitmap(pageBmp, null, new RectF(0f, 0f, ptW, ptH), bmpPaint);
                pageBmp.recycle();

                List<PagePlacement> pageItems = SignCore.filterByPage(placements, i);
                for (PagePlacement p : pageItems) {
                    SignCanvasViews.drawPlacement(c, 0f, 0f, ptW, ptH, p, false);
                }
                outDoc.finishPage(outPage);
            }
        }

        File outFile = new File(SignShareProvider.getExportsDir(ctx), outName);
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            outDoc.writeTo(fos);
            fos.flush();
        } finally {
            outDoc.close();
        }
        return outFile;
    }
}
