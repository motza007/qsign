package com.pmdeveloper.qsign;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import com.pmdeveloper.qsign.SignCanvasViews.PdfPageSignerView;
import com.pmdeveloper.qsign.SignCanvasViews.SignBackdropView;
import com.pmdeveloper.qsign.SignCanvasViews.SignaturePadView;
import com.pmdeveloper.qsign.SignModels.InkColor;
import com.pmdeveloper.qsign.SignModels.PagePlacement;
import com.pmdeveloper.qsign.SignModels.SavedSignature;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_PICK_PDF = 401;

    private enum ToolMode { SIGN, STAMP, DATE_TEXT }

    private SignTheme theme;
    private boolean isThai;
    private DailyQuotaManager quotaManager;
    private ProEntitlementManager proManager;
    private AdMobRewardedManager adManager;

    private File activePdfFile;
    private int pageCount = 0;
    private int currentPage = 0;
    private Bitmap currentPageBitmap;

    private final List<PagePlacement> placements = new ArrayList<>();
    private final List<SavedSignature> savedSignatures = new ArrayList<>();
    private SavedSignature activeSignature;

    private ToolMode activeMode = ToolMode.SIGN;
    private InkColor activeInk = InkColor.INDIGO;
    private String activeStamp = "APPROVED";

    private PdfPageSignerView pdfView;
    private TextView statusPill;
    private TextView pagePill;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        quotaManager = new DailyQuotaManager(this);
        adManager = new AdMobRewardedManager(this);
        proManager = new ProEntitlementManager(this, (isPro, price, msg) -> {
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshStatus();
        });
        adManager.initAndRequestConsent(this);

        savedSignatures.addAll(SignatureStore.loadAll(this));
        if (!savedSignatures.isEmpty()) {
            activeSignature = savedSignatures.get(0);
        }

        handleIncomingIntent(getIntent());
        rebuildUi();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIncomingIntent(intent);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        Uri uri = null;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        } else if (Intent.ACTION_VIEW.equals(intent.getAction())) {
            uri = intent.getData();
        }
        if (uri != null) {
            loadPdfUri(uri);
        }
    }

    private void rebuildUi() {
        isThai = AppLang.isThai(this);
        boolean dark = AppLang.isDark(this);
        theme = new SignTheme(dark);

        Window w = getWindow();
        w.setStatusBarColor(theme.surfaceBg);
        w.setNavigationBarColor(theme.surfaceBg);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        decor.setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.addView(new SignBackdropView(this, dark),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = SignTheme.dp(this, 14f);
        col.setPadding(pad, SignTheme.dp(this, 12f), pad, SignTheme.dp(this, 10f));

        col.addView(buildTopBar());
        col.addView(buildPdfCard());
        col.addView(buildToolBar());
        col.addView(buildActionDock());

        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        syncCanvas();
        refreshStatus();
    }

    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.bottomMargin = SignTheme.dp(this, 10f);
        bar.setLayoutParams(barLp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(SignTheme.dp(this, 36f), SignTheme.dp(this, 36f));
        logoLp.rightMargin = SignTheme.dp(this, 9f);
        bar.addView(logo, logoLp);

        TextView title = new TextView(this);
        title.setText("QSign");
        title.setTextColor(theme.ink);
        title.setTextSize(19f);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        statusPill = new TextView(this);
        statusPill.setTextColor(theme.ink);
        statusPill.setTextSize(11.5f);
        statusPill.setBackground(theme.pillDrawable(this, false));
        int pH = SignTheme.dp(this, 11f);
        int pV = SignTheme.dp(this, 6f);
        statusPill.setPadding(pH, pV, pH, pV);
        statusPill.setOnClickListener(v -> showUpgradeOrAdDialog());
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillLp.rightMargin = SignTheme.dp(this, 8f);
        bar.addView(statusPill, pillLp);

        FrameLayout menuBtn = new FrameLayout(this);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        int sz = SignTheme.dp(this, 42f);
        ImageView mIcon = new ImageView(this);
        mIcon.setImageResource(R.drawable.ic_menu);
        mIcon.setColorFilter(theme.ink);
        menuBtn.addView(mIcon, new FrameLayout.LayoutParams(
                SignTheme.dp(this, 22f), SignTheme.dp(this, 22f), Gravity.CENTER));
        menuBtn.setOnClickListener(this::openOverflowMenu);
        bar.addView(menuBtn, new LinearLayout.LayoutParams(sz, sz));
        return bar;
    }

    private LinearLayout buildPdfCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 18f));
        int p = SignTheme.dp(this, 10f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.bottomMargin = SignTheme.dp(this, 10f);
        card.setLayoutParams(lp);

        // Compact page navigator header
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        navLp.bottomMargin = SignTheme.dp(this, 6f);

        pagePill = new TextView(this);
        pagePill.setTextColor(theme.muted);
        pagePill.setTextSize(12f);
        nav.addView(pagePill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView prevBtn = new TextView(this);
        prevBtn.setText(AppLang.t(isThai, "ก่อนหน้า", "Prev"));
        prevBtn.setTextColor(theme.ink);
        prevBtn.setTextSize(12f);
        prevBtn.setBackground(theme.pillDrawable(this, false));
        prevBtn.setPadding(SignTheme.dp(this, 10f), SignTheme.dp(this, 5f), SignTheme.dp(this, 10f), SignTheme.dp(this, 5f));
        prevBtn.setOnClickListener(v -> changePage(-1));
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prevLp.rightMargin = SignTheme.dp(this, 6f);
        nav.addView(prevBtn, prevLp);

        TextView nextBtn = new TextView(this);
        nextBtn.setText(AppLang.t(isThai, "ถัดไป", "Next"));
        nextBtn.setTextColor(theme.ink);
        nextBtn.setTextSize(12f);
        nextBtn.setBackground(theme.pillDrawable(this, false));
        nextBtn.setPadding(SignTheme.dp(this, 10f), SignTheme.dp(this, 5f), SignTheme.dp(this, 10f), SignTheme.dp(this, 5f));
        nextBtn.setOnClickListener(v -> changePage(1));
        nav.addView(nextBtn);

        card.addView(nav, navLp);

        pdfView = new PdfPageSignerView(this);
        card.addView(pdfView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return card;
    }

    private LinearLayout buildToolBar() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackground(theme.cardDrawable(this, 16f));
        int p = SignTheme.dp(this, 8f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SignTheme.dp(this, 8f);
        card.setLayoutParams(lp);

        LinearLayout signBtn = theme.buildSatinButton(this, R.drawable.ic_edit,
                AppLang.t(isThai, "ลายเซ็น", "Sign"), activeMode == ToolMode.SIGN);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sLp.rightMargin = SignTheme.dp(this, 5f);
        signBtn.setOnClickListener(v -> {
            activeMode = ToolMode.SIGN;
            if (activeSignature == null) {
                openDrawSignatureDialog();
            } else {
                rebuildUi();
            }
        });
        card.addView(signBtn, sLp);

        LinearLayout stampBtn = theme.buildSatinButton(this, R.drawable.ic_shield,
                AppLang.t(isThai, "ตราประทับ", "Stamp"), activeMode == ToolMode.STAMP);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        stLp.rightMargin = SignTheme.dp(this, 5f);
        stampBtn.setOnClickListener(v -> {
            activeMode = ToolMode.STAMP;
            openStampPicker();
        });
        card.addView(stampBtn, stLp);

        LinearLayout dateBtn = theme.buildSatinButton(this, R.drawable.ic_timer,
                AppLang.t(isThai, "วันที่/ข้อความ", "Date/Text"), activeMode == ToolMode.DATE_TEXT);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dateBtn.setOnClickListener(v -> {
            activeMode = ToolMode.DATE_TEXT;
            rebuildUi();
        });
        card.addView(dateBtn, dLp);
        return card;
    }

    private LinearLayout buildActionDock() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout openBtn = theme.buildSatinButton(this, R.drawable.ic_doc,
                AppLang.t(isThai, "เปิด PDF", "Open PDF"), true);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.05f);
        b1.rightMargin = SignTheme.dp(this, 6f);
        openBtn.setOnClickListener(v -> pickPdf());
        row.addView(openBtn, b1);

        LinearLayout undoBtn = theme.buildSatinButton(this, R.drawable.ic_undo,
                AppLang.t(isThai, "ย้อน", "Undo"), false);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.75f);
        b2.rightMargin = SignTheme.dp(this, 6f);
        undoBtn.setOnClickListener(v -> {
            for (int i = placements.size() - 1; i >= 0; i--) {
                if (placements.get(i).pageIndex == currentPage) {
                    placements.remove(i);
                    syncCanvas();
                    break;
                }
            }
        });
        row.addView(undoBtn, b2);

        LinearLayout exportBtn = theme.buildSatinButton(this, R.drawable.ic_share,
                AppLang.t(isThai, "ส่งออก PDF", "Export PDF"), true);
        LinearLayout.LayoutParams b3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f);
        exportBtn.setOnClickListener(v -> exportSignedDocument());
        row.addView(exportBtn, b3);
        return row;
    }

    private void pickPdf() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/pdf");
        startActivityForResult(intent, REQ_PICK_PDF);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_PDF && resultCode == RESULT_OK && data != null && data.getData() != null) {
            loadPdfUri(data.getData());
        }
    }

    private void loadPdfUri(Uri uri) {
        try {
            activePdfFile = SignedPdfExporter.copyUriToCache(this, uri);
            placements.clear();
            currentPage = 0;
            renderPageBitmap();
            syncCanvas();
            refreshStatus();
        } catch (Exception ex) {
            Toast.makeText(this, "PDF load error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void changePage(int delta) {
        if (activePdfFile == null || pageCount <= 1) return;
        int next = Math.max(0, Math.min(pageCount - 1, currentPage + delta));
        if (next == currentPage) return;
        currentPage = next;
        renderPageBitmap();
        syncCanvas();
        refreshStatus();
    }

    private void renderPageBitmap() {
        if (activePdfFile == null || !activePdfFile.exists()) return;
        try (ParcelFileDescriptor pfd = ParcelFileDescriptor.open(activePdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
             PdfRenderer renderer = new PdfRenderer(pfd)) {
            pageCount = renderer.getPageCount();
            if (currentPage >= pageCount) currentPage = Math.max(0, pageCount - 1);
            PdfRenderer.Page page = renderer.openPage(currentPage);
            int targetW = Math.min(1440, Math.max(720, page.getWidth() * 2));
            int targetH = Math.round(targetW * (page.getHeight() / (float) Math.max(1, page.getWidth())));
            Bitmap bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888);
            bmp.eraseColor(Color.WHITE);
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            page.close();
            if (currentPageBitmap != null && !currentPageBitmap.isRecycled()) {
                currentPageBitmap.recycle();
            }
            currentPageBitmap = bmp;
        } catch (Exception ex) {
            Toast.makeText(this, "Render error: " + ex.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void syncCanvas() {
        if (pdfView == null) return;
        String hint = AppLang.t(isThai,
                "แตะ 'เปิด PDF' เพื่อเริ่มเซ็นและประทับตรา",
                "Tap 'Open PDF' to sign, stamp, and export");
        pdfView.bind(currentPageBitmap, placements, currentPage, hint, new PdfPageSignerView.OnPageTapListener() {
            @Override
            public void onTapAt(float normX, float normY) {
                handleCanvasTap(normX, normY);
            }

            @Override
            public void onPlacementMoved() {
            }
        });
    }

    private void handleCanvasTap(float nx, float ny) {
        if (activeMode == ToolMode.SIGN) {
            if (activeSignature == null) {
                openDrawSignatureDialog();
                return;
            }
            placements.add(SignCore.createSignaturePlacement(
                    currentPage, nx, ny, 1.0f, activeInk, activeSignature));
            syncCanvas();
        } else if (activeMode == ToolMode.STAMP) {
            placements.add(SignCore.createStampPlacement(
                    currentPage, nx, ny, activeStamp, activeInk));
            syncCanvas();
        } else {
            openTextOrDatePrompt(nx, ny);
        }
    }

    private void openDrawSignatureDialog() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        int p = SignTheme.dp(this, 14f);
        wrap.setPadding(p, p, p, p);

        SignaturePadView pad = new SignaturePadView(this, activeInk.argb);
        wrap.addView(pad, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, SignTheme.dp(this, 190f)));

        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "วาดและบันทึกลายเซ็น", "Draw & Save Signature"))
                .setView(wrap)
                .setNegativeButton(AppLang.t(isThai, "ยกเลิก", "Cancel"), null)
                .setPositiveButton(AppLang.t(isThai, "บันทึกลายเซ็น", "Save"), (d, w) -> {
                    if (pad.hasStrokes()) {
                        SavedSignature sig = pad.buildSignature("Sig #" + (savedSignatures.size() + 1));
                        savedSignatures.add(0, sig);
                        if (savedSignatures.size() > 5) {
                            savedSignatures.remove(savedSignatures.size() - 1);
                        }
                        activeSignature = sig;
                        SignatureStore.saveAll(this, savedSignatures);
                        Toast.makeText(this,
                                AppLang.t(isThai, "แตะจุดบนหน้า PDF เพื่อวางลายเซ็น", "Tap anywhere on the PDF page to place"),
                                Toast.LENGTH_SHORT).show();
                        rebuildUi();
                    }
                })
                .show();
    }

    private void openStampPicker() {
        String[] list = isThai ? SignCore.EXECUTIVE_STAMPS_TH : SignCore.EXECUTIVE_STAMPS_EN;
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "เลือกตราประทับ", "Select Executive Stamp"))
                .setItems(list, (d, idx) -> {
                    activeStamp = list[idx];
                    Toast.makeText(this,
                            AppLang.t(isThai, "แตะหน้าเอกสารเพื่อวางตรา: ", "Tap page to stamp: ") + activeStamp,
                            Toast.LENGTH_SHORT).show();
                    rebuildUi();
                })
                .show();
    }

    private void openTextOrDatePrompt(float nx, float ny) {
        EditText input = new EditText(this);
        input.setText(SignCore.todayDate());
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "ใส่วันที่หรือข้อความลงเอกสาร", "Insert Date or Text"))
                .setView(input)
                .setNegativeButton(AppLang.t(isThai, "ยกเลิก", "Cancel"), null)
                .setPositiveButton(AppLang.t(isThai, "วางลงหน้า PDF", "Place"), (d, w) -> {
                    String txt = input.getText().toString().trim();
                    if (!txt.isEmpty()) {
                        placements.add(SignCore.createTextPlacement(currentPage, nx, ny, txt, activeInk));
                        syncCanvas();
                    }
                })
                .show();
    }

    private void exportSignedDocument() {
        if (activePdfFile == null || !activePdfFile.exists()) {
            Toast.makeText(this, AppLang.t(isThai, "กรุณาเปิดไฟล์ PDF ก่อนส่งออก", "Open a PDF document first"),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (!quotaManager.tryConsume(proManager.isPro())) {
            showUpgradeOrAdDialog();
            return;
        }
        try {
            String outName = "qsign_signed_" + System.currentTimeMillis() + ".pdf";
            File outPdf = SignedPdfExporter.exportSignedPdf(this, activePdfFile, placements, outName);
            Uri shareUri = SignShareProvider.buildUri(outPdf.getName());
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/pdf");
            share.putExtra(Intent.EXTRA_STREAM, shareUri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, AppLang.t(isThai, "แชร์ PDF ที่เซ็นแล้ว", "Share Signed PDF")));
            refreshStatus();
        } catch (Exception ex) {
            Toast.makeText(this, "Export error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void openOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, AppLang.t(isThai, "วาดลายเซ็นใหม่", "New Signature"));
        popup.getMenu().add(0, 2, 1, AppLang.t(isThai, "สลับสีหมึก (" + activeInk.labelTh + ")",
                "Cycle Ink (" + activeInk.labelEn + ")"));
        popup.getMenu().add(0, 3, 2, AppLang.t(isThai, "เปลี่ยนภาษา: ไทย / EN", "Language: EN / ไทย"));
        popup.getMenu().add(0, 4, 3, AppLang.t(isThai, "สลับธีม: สว่าง / มืด", "Toggle Light / Dark"));
        popup.getMenu().add(0, 5, 4, AppLang.t(isThai, "ปลดล็อก Pro (" + proManager.getPriceLabel(true) + ")",
                "Unlock Pro (" + proManager.getPriceLabel(false) + ")"));
        popup.getMenu().add(0, 6, 5, AppLang.t(isThai, "กู้คืนการซื้อ (Restore)", "Restore Purchase"));

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    openDrawSignatureDialog();
                    return true;
                case 2:
                    InkColor[] vals = InkColor.values();
                    activeInk = vals[(activeInk.ordinal() + 1) % vals.length];
                    rebuildUi();
                    return true;
                case 3:
                    AppLang.toggleLang(this);
                    rebuildUi();
                    return true;
                case 4:
                    AppLang.toggleDark(this);
                    rebuildUi();
                    return true;
                case 5:
                    proManager.launchPurchaseFlow(this, isThai);
                    return true;
                case 6:
                    proManager.restorePurchases(true);
                    return true;
                default:
                    return false;
            }
        });
        popup.show();
    }

    private void showUpgradeOrAdDialog() {
        if (proManager.isPro()) return;
        String price = proManager.getPriceLabel(isThai);
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "โควต้าส่งออกฟรีวันนี้หมดแล้ว", "Daily PDF Limit Reached"))
                .setMessage(AppLang.t(isThai,
                        "ดูวิดีโอสั้นเพื่อรับสิทธิ์ส่งออกเพิ่ม +" + DailyQuotaManager.REWARD_BONUS_PACK + " ฉบับ หรือปลดล็อก Pro ถาวรเพียง " + price,
                        "Watch a short video for +" + DailyQuotaManager.REWARD_BONUS_PACK + " PDF exports today, or unlock Pro forever for " + price))
                .setNegativeButton(AppLang.t(isThai, "ปลดล็อก Pro " + price, "Unlock Pro " + price),
                        (d, w) -> proManager.launchPurchaseFlow(this, isThai))
                .setPositiveButton(AppLang.t(isThai, "ดูโฆษณารับ +10 ฉบับ", "Watch Ad (+10)"), (d, w) -> {
                    adManager.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
                        @Override
                        public void onRewardGranted() {
                            quotaManager.grantRewardBonus();
                            refreshStatus();
                            Toast.makeText(MainActivity.this,
                                    AppLang.t(isThai, "ได้รับสิทธิ์เพิ่ม +10 ฉบับแล้ว", "+10 PDF exports granted"),
                                    Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onAdUnavailable() {
                            Toast.makeText(MainActivity.this,
                                    AppLang.t(isThai, "โฆษณายังไม่พร้อม โปรดลองอีกครั้งในครู่เดียว",
                                            "Ad still loading, please retry shortly"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .show();
    }

    private void refreshStatus() {
        if (statusPill != null) {
            if (proManager.isPro()) {
                statusPill.setText("PRO");
            } else {
                int rem = quotaManager.getRemainingQuota();
                statusPill.setText(AppLang.t(isThai, "เหลือ " + rem + " ฉบับ", rem + " left"));
            }
        }
        if (pagePill != null) {
            if (activePdfFile == null || pageCount == 0) {
                pagePill.setText(AppLang.t(isThai, "ยังไม่ได้เลือกไฟล์ PDF • โหมด " + activeMode.name(),
                        "No PDF loaded • Mode: " + activeMode.name()));
            } else {
                pagePill.setText(AppLang.t(isThai,
                        "หน้า " + (currentPage + 1) + " / " + pageCount + " • แตะบนหน้าเพื่อวาง",
                        "Page " + (currentPage + 1) + " / " + pageCount + " • Tap page to place"));
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (proManager != null) proManager.destroy();
        if (currentPageBitmap != null && !currentPageBitmap.isRecycled()) currentPageBitmap.recycle();
        super.onDestroy();
    }
}
