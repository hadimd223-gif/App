package com.fakelag.cryhard8;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.RotateAnimation;
import android.view.animation.ScaleAnimation;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_VPN = 0x3e9;
    private static final int REQ_OVERLAY = 0x3ea;
    private static final int REQ_NOTIF = 0x3eb;

    private static final String PREFS = "xevpn_prefs";
    private static final String KEY_GHOST = "show_ghost";
    private static final String KEY_GHOST_V2 = "show_ghost_v2";
    private static final String KEY_FREEZE = "show_freeze";
    private static final String KEY_TELE = "show_tele";

    private List<android.content.pm.ApplicationInfo> apps = new ArrayList<>();
    private Button btnEngine;
    private TextView tvCtaHint;
    private boolean engineOn = false;
    private boolean loaded = false;
    private String[] names;
    private String selPkg = null;

    private TextView tvApp, tvStatus;
    private View dotEngine, dotApp;

    private View dotVpn, dotDisplay, dotNotif;
    private TextView tvVpnStatus, tvDisplayStatus, tvNotifStatus;
    private TextView cbVpn, cbDisplay, cbNotif;

    private View cbFloatGhost, cbFloatGhostV2, cbFloatFreeze, cbFloatTele;
    private TextView tvFloatGhostStatus, tvFloatGhostV2Status, tvFloatFreezeStatus, tvFloatTeleStatus;

    private boolean waiting = false;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Runnable engineBlinkRunnable;

    private ImageView logoImageView;
    private boolean isRotating = false;

    // Set MHX_SERVER_URL in fakelag/build.gradle to your deployed MHX server URL.
    private static final String SERVER_URL = BuildConfig.MHX_SERVER_URL;
    private String sessionToken = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showLoginScreen();
    }

    private void showLoginScreen() {
        FrameLayout screen = new FrameLayout(this);
        GradientDrawable screenBg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#06101F"), Color.parseColor("#0A1B31"), Color.parseColor("#071322")}
        );
        screen.setBackground(screenBg);

        ScrollView viewport = new ScrollView(this);
        viewport.setFillViewport(true);
        viewport.setClipToPadding(false);
        viewport.setVerticalScrollBarEnabled(false);
        screen.addView(viewport, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(26), dp(28), dp(26), dp(28));
        viewport.addView(content, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout mark = new FrameLayout(this);
        GradientDrawable markBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.parseColor("#55C98A"), Color.parseColor("#238B5B")});
        markBg.setCornerRadius(dp(20));
        mark.setBackground(markBg);
        ImageView loginLogo = new ImageView(this);
        loginLogo.setImageResource(R.drawable.logo);
        loginLogo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mark.setClipToOutline(true);
        mark.addView(loginLogo, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(dp(62), dp(62));
        markParams.bottomMargin = dp(22);
        content.addView(mark, markParams);

        TextView eyebrow = new TextView(this);
        eyebrow.setText("Xit Macro");
        eyebrow.setTextColor(Color.parseColor("#9BE6BA"));
        eyebrow.setTextSize(11);
        eyebrow.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        eyebrow.setLetterSpacing(0.16f);
        eyebrow.setGravity(Gravity.CENTER);
        content.addView(eyebrow, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText("Macro FakeLag");
        title.setTextColor(Color.parseColor("#F3F7FC"));
        title.setTextSize(27);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(8), 0, dp(8));
        content.addView(title, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView subtitle = new TextView(this);
        subtitle.setText("Secure access to your control panel");
        subtitle.setTextColor(Color.parseColor("#9CB2CC"));
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.bottomMargin = dp(26);
        content.addView(subtitle, subtitleParams);

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(20), dp(20), dp(20));
        GradientDrawable formBg = new GradientDrawable();
        formBg.setColor(Color.parseColor("#0D1B2B"));
        formBg.setCornerRadius(dp(22));
        formBg.setStroke(dp(1), Color.parseColor("#294B3B"));
        form.setBackground(formBg);
        form.setElevation(dp(3));
        LinearLayout.LayoutParams formParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        content.addView(form, formParams);

        TextView keyLabel = new TextView(this);
        keyLabel.setText("ACCESS KEY");
        keyLabel.setTextColor(Color.parseColor("#B8CAE0"));
        keyLabel.setTextSize(11);
        keyLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        keyLabel.setLetterSpacing(0.08f);
        form.addView(keyLabel);

        final android.widget.EditText keyInput = new android.widget.EditText(this);
        keyInput.setSingleLine(true);
        keyInput.setHint("Enter your key");
        keyInput.setHintTextColor(Color.parseColor("#7489A2"));
        keyInput.setTextColor(Color.parseColor("#F3F7FC"));
        keyInput.setTextSize(16);
        keyInput.setPadding(dp(16), 0, dp(16), 0);
        keyInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        try { if (getIntent() != null && getIntent().getData() != null) { String k = getIntent().getData().getQueryParameter("k"); if (k != null) keyInput.setText(k); } } catch (Exception ignored) {}
        GradientDrawable inputBg = new GradientDrawable();
        inputBg.setColor(Color.parseColor("#091522"));
        inputBg.setCornerRadius(dp(13));
        inputBg.setStroke(dp(1), Color.parseColor("#315A48"));
        keyInput.setBackground(inputBg);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        inputParams.topMargin = dp(9);
        inputParams.bottomMargin = dp(16);
        form.addView(keyInput, inputParams);

        final Button loginButton = new Button(this);
        loginButton.setText("Continue");
        loginButton.setTextColor(Color.WHITE);
        loginButton.setTextSize(15);
        loginButton.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        loginButton.setAllCaps(false);
        GradientDrawable loginBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#55C98A"), Color.parseColor("#238B5B")});
        loginBg.setCornerRadius(dp(14));
        loginButton.setBackground(loginBg);
        form.addView(loginButton, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        Button telegramButton = new Button(this);
        telegramButton.setText("Join Telegram  ›");
        telegramButton.setTextColor(Color.parseColor("#B8EBD0"));
        telegramButton.setTextSize(14);
        telegramButton.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        telegramButton.setAllCaps(false);
        GradientDrawable telegramBg = new GradientDrawable();
        telegramBg.setColor(Color.parseColor("#122B22"));
        telegramBg.setCornerRadius(dp(14));
        telegramBg.setStroke(dp(1), Color.parseColor("#315A48"));
        telegramButton.setBackground(telegramBg);
        LinearLayout.LayoutParams telegramParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        telegramParams.topMargin = dp(14);
        content.addView(telegramButton, telegramParams);
        Button getKeyButton = new Button(this);
        getKeyButton.setText("Get Key  ›"); getKeyButton.setAllCaps(false);
        getKeyButton.setTextColor(Color.WHITE); getKeyButton.setTextSize(14);
        getKeyButton.setBackground(telegramBg.getConstantState().newDrawable().mutate());
        LinearLayout.LayoutParams getKeyParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        getKeyParams.topMargin = dp(8); content.addView(getKeyButton, getKeyParams);
        getKeyButton.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(SERVER_URL + "/fakelagkey"))); } catch (Exception e) { Toast.makeText(this, "Unable to open Get Key", Toast.LENGTH_SHORT).show(); } });

        TextView footer = new TextView(this);
        footer.setText("GREEN EDITION  •  VERSION 1.0");
        footer.setTextColor(Color.parseColor("#7288A2"));
        footer.setTextSize(10);
        footer.setLetterSpacing(0.12f);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerParams.topMargin = dp(22);
        content.addView(footer, footerParams);

        setContentView(screen);
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String entered = keyInput.getText().toString().trim();
                if (entered.isEmpty()) { keyInput.setError("Enter your password"); return; }
                loginButton.setEnabled(false);
                new Thread(() -> {
                    String message = "Login failed"; boolean ok = false;
                    try {
                        java.net.URL url = new java.net.URL(SERVER_URL + "/api/fakelag/activate");
                        java.net.HttpURLConnection c = (java.net.HttpURLConnection) url.openConnection();
                        c.setRequestMethod("POST"); c.setDoOutput(true); c.setConnectTimeout(12000); c.setReadTimeout(12000);
                        c.setRequestProperty("Content-Type", "application/json");
                        String cid = android.provider.Settings.Secure.getString(getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
                        String body = "{\"key\":\"" + entered.replace("\\", "") + "\",\"cid\":\"" + cid + "\",\"dev\":{\"model\":\"" + android.os.Build.MODEL.replace("\"", "") + "\",\"android\":\"" + android.os.Build.VERSION.RELEASE + "\",\"app\":\"2.0\"}}";
                        try (java.io.OutputStream os = c.getOutputStream()) { os.write(body.getBytes("UTF-8")); }
                        java.io.InputStream is = c.getResponseCode() < 400 ? c.getInputStream() : c.getErrorStream();
                        java.util.Scanner sc = new java.util.Scanner(is, "UTF-8").useDelimiter("\\A"); String response = sc.hasNext()?sc.next():"{}";
                        org.json.JSONObject j = new org.json.JSONObject(response);
                        if (c.getResponseCode() < 300) { sessionToken = j.optString("token"); ok = !sessionToken.isEmpty(); }
                        else message = j.optString("error", message);
                    } catch (Exception ex) { message = "Server connection failed. Check server URL."; }
                    final boolean success = ok; final String msg = message;
                    runOnUiThread(() -> { loginButton.setEnabled(true); if (success) showMainScreen(); else { keyInput.setError(msg); Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show(); } });
                }).start();
            }
        });
        keyInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView view, int actionId, android.view.KeyEvent event) {
                if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                    loginButton.performClick();
                    return true;
                }
                return false;
            }
        });
        telegramButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/Xit_Macro")));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Unable to open Telegram", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void showMainScreen() {
        FrameLayout backdrop = new FrameLayout(this);
        GradientDrawable background = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#06101F"), Color.parseColor("#09182A"), Color.parseColor("#0A1D32")}
        );
        backdrop.setBackground(background);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        backdrop.addView(page, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);
        scrollView.setClipToPadding(false);
        scrollView.setVerticalScrollBarEnabled(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            GradientDrawable thumb = new GradientDrawable();
            thumb.setShape(GradientDrawable.RECTANGLE);
            thumb.setColor(Color.parseColor("#55C98A"));
            thumb.setCornerRadius(dp(4));
            thumb.setSize(dp(4), 0);
            scrollView.setVerticalScrollbarThumbDrawable(thumb);
        }
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(16), dp(20), dp(18));
        scrollView.addView(content, new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(scrollView, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout header = createHeaderWithButtons();
        content.addView(header);
        animateEntrance(header, 0);

        LinearLayout intro = createTitle();
        content.addView(intro);
        animateEntrance(intro, 30);

        LinearLayout status = createStatusContainer();
        content.addView(status);
        animateEntrance(status, 60);

        content.addView(createSectionLabel("GAME MODE", "Choose the game version to configure."));
        LinearLayout gameRow = createGameButtons();
        content.addView(gameRow);

        LinearLayout appCard = createCard("TARGET APPLICATION");
        addAppCardContent(appCard);
        content.addView(appCard);
        animateEntrance(appCard, 100);

        LinearLayout permCard = createCard("SYSTEM PERMISSIONS");
        addPermissionCardContent(permCard);
        content.addView(permCard);
        animateEntrance(permCard, 130);

        LinearLayout floatCard = createCard("FLOATING CONTROLS");
        addFloatCardContent(floatCard);
        content.addView(floatCard);
        animateEntrance(floatCard, 160);

        LinearLayout instructions = createInstructions();
        content.addView(instructions);
        animateEntrance(instructions, 190);

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setPadding(dp(20), dp(12), dp(20), dp(12));
        GradientDrawable footerBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#0C1A2A"), Color.parseColor("#071321")});
        footerBg.setStroke(dp(1), Color.parseColor("#1B3048"));
        footer.setBackground(footerBg);

        tvCtaHint = new TextView(this);
        tvCtaHint.setText("Select a target app to continue");
        tvCtaHint.setTextColor(Color.parseColor("#A2BDAE"));
        tvCtaHint.setTextSize(12);
        tvCtaHint.setGravity(Gravity.CENTER);
        footer.addView(tvCtaHint, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        btnEngine = createGradientButton("START ENGINE", "#55C98A", "#238B5B");
        footer.addView(btnEngine);
        page.addView(footer, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(backdrop);
        setupFloatingToggles();
        setupPermissionToggle();
        setUI(false);
        loadApps();

        btnEngine.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (waiting) return;
                if (!engineOn) {
                    if (selPkg == null) {
                        toast("Please select an app first!");
                        return;
                    }
                    checkOverlay();
                } else {
                    stopEngine();
                }
            }
        });
    }

    private void animateEntrance(final View view, int delayMs) {
        view.setAlpha(0f);
        view.setTranslationY(dp(40));
        view.postDelayed(new Runnable() {
            @Override
            public void run() {
                view.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(400)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            }
        }, delayMs);
    }

    private LinearLayout createHeaderWithButtons() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, dp(2), 0, dp(16));

        ImageView headerLogo = new ImageView(this);
        headerLogo.setImageResource(R.drawable.logo);
        headerLogo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable mark = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.parseColor("#55C98A"), Color.parseColor("#238B5B")});
        mark.setCornerRadius(dp(15));
        headerLogo.setBackground(mark);
        headerLogo.setClipToOutline(true);
        header.addView(headerLogo, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout brandText = new LinearLayout(this);
        brandText.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        brandParams.leftMargin = dp(12);
        header.addView(brandText, brandParams);

        TextView eyebrow = new TextView(this);
        eyebrow.setText("Xit Macro");
        eyebrow.setTextColor(Color.parseColor("#91DDB0"));
        eyebrow.setTextSize(10);
        eyebrow.setLetterSpacing(0.13f);
        eyebrow.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        brandText.addView(eyebrow);

        TextView appTitle = new TextView(this);
        appTitle.setText("FakeLag V1");
        appTitle.setTextColor(Color.parseColor("#F3F7FC"));
        appTitle.setTextSize(18);
        appTitle.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        brandText.addView(appTitle);

        TextView version = new TextView(this);
        version.setText("GREEN  •  V1");
        version.setTextColor(Color.parseColor("#B8EBD0"));
        version.setTextSize(10);
        version.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        version.setGravity(Gravity.CENTER);
        version.setPadding(dp(11), dp(8), dp(11), dp(8));
        GradientDrawable badge = new GradientDrawable();
        badge.setColor(Color.parseColor("#142F25"));
        badge.setCornerRadius(dp(30));
        badge.setStroke(dp(1), Color.parseColor("#315A48"));
        version.setBackground(badge);
        header.addView(version);
        return header;
    }

        private LinearLayout createLogoAura() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER);
        container.setPadding(0, dp(16), 0, dp(8));

        LinearLayout logoContainer = new LinearLayout(this);
        int logoSize = dp(100);
        LinearLayout.LayoutParams containerParams = new LinearLayout.LayoutParams(logoSize, logoSize);
        containerParams.gravity = Gravity.CENTER;
        logoContainer.setLayoutParams(containerParams);
        logoContainer.setGravity(Gravity.CENTER);

        View auraView = new View(this);
        LinearLayout.LayoutParams auraParams = new LinearLayout.LayoutParams(logoSize + dp(20), logoSize + dp(20));
        auraParams.gravity = Gravity.CENTER;
        auraView.setLayoutParams(auraParams);

        GradientDrawable auraBg = new GradientDrawable();
        auraBg.setShape(GradientDrawable.OVAL);
        auraBg.setColor(Color.parseColor("#2055C98A"));
        auraBg.setStroke(dp(2), Color.parseColor("#8055C98A"));
        auraView.setBackground(auraBg);

        logoImageView = new ImageView(this);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(logoSize, logoSize);
        logoParams.gravity = Gravity.CENTER;
        logoImageView.setLayoutParams(logoParams);
        logoImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

        try {
            int resId = getResources().getIdentifier("logo", "drawable", getPackageName());
            if (resId != 0) {
                Bitmap originalBitmap = BitmapFactory.decodeResource(getResources(), resId);
                if (originalBitmap != null) {
                    Bitmap roundedBitmap = getRoundedBitmap(originalBitmap);
                    logoImageView.setImageBitmap(roundedBitmap);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        GradientDrawable borderBg = new GradientDrawable();
        borderBg.setShape(GradientDrawable.OVAL);
        borderBg.setStroke(dp(3), Color.parseColor("#55C98A"));
        logoImageView.setBackground(borderBg);
        logoImageView.setClipToOutline(true);

        logoContainer.addView(auraView);
        logoContainer.addView(logoImageView);
        container.addView(logoContainer);

        return container;
    }

    private Bitmap getRoundedBitmap(Bitmap bitmap) {
        int size = Math.min(bitmap.getWidth(), bitmap.getHeight());
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);

        Paint paint = new Paint();
        paint.setAntiAlias(true);
        paint.setFilterBitmap(true);
        paint.setDither(true);

        RectF rectF = new RectF(0, 0, size, size);
        canvas.drawRoundRect(rectF, size / 2f, size / 2f, paint);
        paint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN));

        float scale = (float) size / Math.min(bitmap.getWidth(), bitmap.getHeight());
        float dx = (size - bitmap.getWidth() * scale) / 2;
        float dy = (size - bitmap.getHeight() * scale) / 2;

        canvas.translate(dx, dy);
        canvas.scale(scale, scale);
        canvas.drawBitmap(bitmap, 0, 0, paint);

        return output;
    }

    private void startLogoRotation() {
        if (logoImageView != null && !isRotating) {
            isRotating = true;
            RotateAnimation rotate = new RotateAnimation(
                0, 360,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f
            );
            rotate.setDuration(8000);
            rotate.setRepeatCount(Animation.INFINITE);
            rotate.setInterpolator(new android.view.animation.LinearInterpolator());
            logoImageView.startAnimation(rotate);
        }
    }

    private void stopLogoRotation() {
        if (logoImageView != null && isRotating) {
            logoImageView.clearAnimation();
            isRotating = false;
        }
    }

    private LinearLayout createTitle() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.START);
        container.setPadding(0, dp(2), 0, dp(17));

        TextView title = new TextView(this);
        title.setText("Control center");
        title.setTextColor(Color.parseColor("#F3F7FC"));
        title.setTextSize(25);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        container.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Configure your session and controls.");
        subtitle.setTextColor(Color.parseColor("#9CB2CC"));
        subtitle.setTextSize(13);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(4);
        container.addView(subtitle, subtitleParams);
        return container;
    }

    private LinearLayout createSectionLabel(String heading, String detail) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(dp(2), dp(18), dp(2), dp(4));

        TextView title = new TextView(this);
        title.setText(heading);
        title.setTextColor(Color.parseColor("#DCEAF8"));
        title.setTextSize(13);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setLetterSpacing(0.06f);
        section.addView(title);

        TextView caption = new TextView(this);
        caption.setText(detail);
        caption.setTextColor(Color.parseColor("#8098B2"));
        caption.setTextSize(12);
        LinearLayout.LayoutParams captionParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        captionParams.topMargin = dp(3);
        section.addView(caption, captionParams);
        return section;
    }

    private LinearLayout createGameButtons() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(7), 0, dp(8));

        final Button btnFFNormal = createSelectableButton("FF NORMAL", true);
        final Button btnFFMax = createSelectableButton("FF MAX", false);
        final Button btnRetry = createSelectableButton("RETRY", false);

        btnFFNormal.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                updateButtonStyle(btnFFNormal, true);
                updateButtonStyle(btnFFMax, false);
                updateButtonStyle(btnRetry, false);
                selectGame("com.dts.freefireth", "Free Fire Normal");
            }
        });
        btnFFMax.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                updateButtonStyle(btnFFNormal, false);
                updateButtonStyle(btnFFMax, true);
                updateButtonStyle(btnRetry, false);
                selectGame("com.dts.freefireth", "Free Fire MAX");
            }
        });
        btnRetry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (selPkg == null) {
                    toast("Please select a target app first!");
                    return;
                }
                if (engineOn) stopEngine();
                startEngine();
            }
        });
        row.addView(btnFFNormal);
        row.addView(btnFFMax);
        row.addView(btnRetry);
        return row;
    }

    private LinearLayout createStatusContainer() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setGravity(Gravity.CENTER_VERTICAL);
        container.setPadding(dp(17), dp(16), dp(17), dp(16));
        LinearLayout.LayoutParams outer = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        outer.bottomMargin = dp(3);
        container.setLayoutParams(outer);

        GradientDrawable statusBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#10243B"), Color.parseColor("#0E1C2E")});
        statusBg.setCornerRadius(dp(18));
        statusBg.setStroke(dp(1), Color.parseColor("#294B3B"));
        container.setBackground(statusBg);

        dotEngine = createNeonDot(false);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(10), dp(10));
        dotParams.rightMargin = dp(13);
        container.addView(dotEngine, dotParams);

        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        container.addView(textColumn, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView overline = new TextView(this);
        overline.setText("ENGINE STATUS");
        overline.setTextColor(Color.parseColor("#85A4C5"));
        overline.setTextSize(10);
        overline.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        overline.setLetterSpacing(0.09f);
        textColumn.addView(overline);

        tvStatus = new TextView(this);
        tvStatus.setText("READY TO START");
        tvStatus.setTextSize(17);
        tvStatus.setTextColor(Color.parseColor("#D7E7F8"));
        tvStatus.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stateParams.topMargin = dp(3);
        textColumn.addView(tvStatus, stateParams);

        TextView version = new TextView(this);
        version.setText("SECURE");
        version.setTextSize(9);
        version.setTextColor(Color.parseColor("#B1E8C7"));
        version.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        version.setGravity(Gravity.CENTER);
        version.setPadding(dp(10), dp(7), dp(10), dp(7));
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(Color.parseColor("#193B2C"));
        pill.setCornerRadius(dp(30));
        version.setBackground(pill);
        LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillParams.leftMargin = dp(8);
        container.addView(version, pillParams);
        return container;
    }

    private LinearLayout createInstructions() {
        LinearLayout container = createCard("QUICK GUIDE");
        TextView guide = new TextView(this);
        guide.setText("1. Select a game mode and target app.\n" +
            "2. Grant the requested VPN and display permissions.\n" +
            "3. Tap START ENGINE and approve the Android VPN prompt.\n" +
            "4. Stop the engine when you finish your session.");
        guide.setTextSize(13);
        guide.setTextColor(Color.parseColor("#AFC2D8"));
        guide.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        guide.setLineSpacing(dp(5), 1f);
        guide.setPadding(0, dp(2), 0, 0);
        container.addView(guide);
        return container;
    }

    private Button createSelectableButton(String text, boolean isSelected) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(isSelected ? Color.WHITE : Color.parseColor("#B5DCC5"));
        btn.setTextSize(11);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        btn.setAllCaps(false);
        GradientDrawable gd = new GradientDrawable();
        if (isSelected) {
            gd.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            gd.setColors(new int[]{Color.parseColor("#55C98A"), Color.parseColor("#238B5B")});
            gd.setStroke(0, Color.TRANSPARENT);
        } else {
            gd.setColor(Color.parseColor("#0E1A29"));
            gd.setStroke(dp(1), Color.parseColor("#29425D"));
        }
        gd.setCornerRadius(dp(12));
        btn.setBackground(gd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        btn.setLayoutParams(lp);
        btn.setPadding(dp(2), dp(4), dp(2), dp(4));
        return btn;
    }

    private void updateButtonStyle(Button btn, boolean selected) {
        GradientDrawable gd = (GradientDrawable) btn.getBackground();
        if (selected) {
            gd.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            gd.setColors(new int[]{Color.parseColor("#55C98A"), Color.parseColor("#238B5B")});
            gd.setStroke(0, Color.TRANSPARENT);
            btn.setTextColor(Color.WHITE);
        } else {
            gd.setColor(Color.parseColor("#0E1A29"));
            gd.setStroke(dp(1), Color.parseColor("#29425D"));
            btn.setTextColor(Color.parseColor("#B5DCC5"));
        }
        btn.invalidate();
    }

    private Button createSimpleButton(String text, String borderColor, String bgColor, String textColor, int width, int height) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.parseColor(textColor));
        btn.setTextSize(14);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        btn.setAllCaps(false);

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(bgColor));
        if (borderColor != null) gd.setStroke(dp(2), Color.parseColor(borderColor));
        gd.setCornerRadius(dp(24));
        btn.setBackground(gd);
        btn.setLayoutParams(new LinearLayout.LayoutParams(width, height));
        return btn;
    }

    private LinearLayout createCard(String titleText) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(16), dp(17), dp(17));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(11), 0, dp(3));
        card.setLayoutParams(lp);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        bg.setColor(Color.parseColor("#0E1A29"));
        bg.setStroke(dp(1), Color.parseColor("#20354D"));
        card.setBackground(bg);
        card.setElevation(dp(2));
        card.setClipToOutline(true);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(Color.parseColor("#DDEAF7"));
        title.setTextSize(13);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setLetterSpacing(0.055f);
        title.setPadding(0, 0, 0, dp(8));
        card.addView(title);
        return card;
    }

    private void addEngineCardContent(LinearLayout card) {
        LinearLayout row = createStatusRow();
        TextView icon = new TextView(this);
        icon.setText("🚀");
        icon.setTextSize(20);
        icon.setPadding(0, 0, dp(12), 0);
        icon.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        row.addView(icon);

        dotEngine = createNeonDot(false);
        row.addView(dotEngine);
        card.addView(row);
    }

    private void addAppCardContent(LinearLayout card) {
        LinearLayout row = createStatusRow();
        TextView icon = createIconBadge("APP");
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(40), dp(32));
        iconParams.rightMargin = dp(12);
        row.addView(icon, iconParams);

        dotApp = createNeonDot(false);
        row.addView(dotApp);

        tvApp = new TextView(this);
        tvApp.setText("No app selected");
        tvApp.setTextColor(Color.parseColor("#9BE6BA"));
        tvApp.setTextSize(15);
        tvApp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.NORMAL));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMarginStart(dp(16));
        tvApp.setLayoutParams(lp);
        row.addView(tvApp);
        card.addView(row);

        Button btn = createSimpleButton("Choose target app", "#315A48", "#122B22", "#B8EBD0", ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        btn.setTextSize(13);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!loaded) {
                    toast("Loading installed apps...");
                    return;
                }
                showPicker();
            }
        });
        card.addView(btn);
    }

    private TextView createIconBadge(String label) {
        TextView badge = new TextView(this);
        badge.setText(label);
        badge.setTextColor(Color.parseColor("#B1E8C7"));
        badge.setTextSize(9);
        badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        badge.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#173528"));
        bg.setCornerRadius(dp(9));
        bg.setStroke(dp(1), Color.parseColor("#315A48"));
        badge.setBackground(bg);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(40), dp(32));
        params.rightMargin = dp(10);
        badge.setLayoutParams(params);
        return badge;
    }

    private void addPermissionCardContent(LinearLayout card) {
        LinearLayout vpnRow = createPermRow();
        vpnRow.addView(createIconBadge("VPN"));

        dotVpn = createNeonDot(false);
        tvVpnStatus = createStatusText("VPN: NOT GRANTED", "#94A3B8");
        cbVpn = createChipToggle("OFF");
        setupPermRow(vpnRow, dotVpn, tvVpnStatus, cbVpn);
        card.addView(vpnRow);

        LinearLayout displayRow = createPermRow();
        displayRow.addView(createIconBadge("OVR"));

        dotDisplay = createNeonDot(false);
        tvDisplayStatus = createStatusText("DISPLAY: NOT GRANTED", "#94A3B8");
        cbDisplay = createChipToggle("OFF");
        setupPermRow(displayRow, dotDisplay, tvDisplayStatus, cbDisplay);
        card.addView(displayRow);

        LinearLayout notifRow = createPermRow();
        notifRow.addView(createIconBadge("NTF"));

        dotNotif = createNeonDot(false);
        tvNotifStatus = createStatusText("NOTIFICATIONS: NOT GRANTED", "#94A3B8");
        cbNotif = createChipToggle("OFF");
        setupPermRow(notifRow, dotNotif, tvNotifStatus, cbNotif);
        card.addView(notifRow);
    }

    private void addFloatCardContent(LinearLayout card) {
        tvFloatGhostStatus = createStatusText("GHOST: ON", "#75D9A0");
        cbFloatGhost = createSlidingToggle(true);
        addFloatRow(card, R.drawable.ic_ghost, tvFloatGhostStatus, cbFloatGhost);

        tvFloatGhostV2Status = createStatusText("PING: ON", "#75D9A0");
        cbFloatGhostV2 = createSlidingToggle(true);
        addFloatRow(card, R.drawable.ic_ping, tvFloatGhostV2Status, cbFloatGhostV2);

        tvFloatFreezeStatus = createStatusText("FREEZE: ON", "#75D9A0");
        cbFloatFreeze = createSlidingToggle(true);
        addFloatRow(card, R.drawable.ic_freeze, tvFloatFreezeStatus, cbFloatFreeze);

        tvFloatTeleStatus = createStatusText("TELEPORT: ON", "#75D9A0");
        cbFloatTele = createSlidingToggle(true);
        addFloatRow(card, R.drawable.ic_teleport, tvFloatTeleStatus, cbFloatTele);
    }

    private void addFloatRow(LinearLayout card, int iconResource, TextView status, View toggle) {
        LinearLayout row = createPermRow();
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconResource);
        icon.setColorFilter(Color.parseColor("#B1E8C7"));
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setContentDescription(status.getText().toString());
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setShape(GradientDrawable.OVAL);
        iconBg.setColor(Color.parseColor("#173528"));
        iconBg.setStroke(dp(1), Color.parseColor("#315A48"));
        icon.setBackground(iconBg);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(30), dp(30));
        iconParams.rightMargin = dp(12);
        row.addView(icon, iconParams);
        setupPermRow(row, null, status, toggle);
        card.addView(row);
    }

    private LinearLayout createStatusRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));
        return row;
    }

    private LinearLayout createPermRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(12), 0, dp(12));
        return row;
    }

    private View createNeonDot(boolean isOn) {
        View dot = new View(this);
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setSize(dp(20), dp(20));
        gd.setColor(isOn ? Color.parseColor("#75D9A0") : Color.parseColor("#FF2D55"));
        gd.setStroke(dp(4), isOn ? Color.parseColor("#8055C98A") : Color.parseColor("#80FF2D55"));
        dot.setBackground(gd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(20), dp(20));
        lp.rightMargin = dp(14);
        dot.setLayoutParams(lp);
        return dot;
    }

    private TextView createStatusText(String text, String colorHex) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor(colorHex));
        tv.setTextSize(15);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        tv.setLayoutParams(lp);
        return tv;
    }

    private Button createGradientButton(String text, String startColorHex, String endColorHex) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setAllCaps(false);
        btn.setTextSize(16);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));

        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor(startColorHex), Color.parseColor(endColorHex)});
        bg.setCornerRadius(dp(30));
        bg.setGradientType(GradientDrawable.LINEAR_GRADIENT);

        RippleDrawable ripple = new RippleDrawable(
            android.content.res.ColorStateList.valueOf(Color.parseColor("#40FFFFFF")), bg, null);
        btn.setBackground(ripple);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        lp.setMargins(0, dp(12), 0, dp(12));
        btn.setLayoutParams(lp);

        btn.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    ScaleAnimation scale = new ScaleAnimation(1f, 0.95f, 1f, 0.95f,
                            ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                            ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
                    scale.setDuration(90);
                    scale.setFillAfter(true);
                    v.startAnimation(scale);
                } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    ScaleAnimation scaleBack = new ScaleAnimation(0.95f, 1f, 0.95f, 1f,
                            ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                            ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
                    scaleBack.setDuration(120);
                    scaleBack.setFillAfter(true);
                    v.startAnimation(scaleBack);
                }
                return false;
            }
        });

        return btn;
    }

    private TextView createChipToggle(String initial) {
        final TextView tv = new TextView(this);
        tv.setText(initial);
        tv.setTextColor(Color.parseColor("#55C98A"));
        tv.setTextSize(13);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tv.setPadding(dp(14), dp(8), dp(14), dp(8));

        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(11));
        gd.setColor(Color.parseColor("#0B1726"));
        gd.setStroke(dp(1), Color.parseColor("#315A48"));
        tv.setBackground(gd);

        tv.setClickable(true);
        tv.setFocusable(true);

        final boolean[] state = {initial.equalsIgnoreCase("ON")};

        tv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int from = state[0] ? Color.parseColor("#000000") : Color.parseColor("#1F1235");
                int to = state[0] ? Color.parseColor("#1F1235") : Color.parseColor("#238B5B");
                ValueAnimator colorAnim = ValueAnimator.ofObject(new ArgbEvaluator(), from, to);
                colorAnim.setDuration(220);
                colorAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        int val = (int) animation.getAnimatedValue();
                        ((GradientDrawable) tv.getBackground()).setColor(val);
                    }
                });
                colorAnim.start();

                state[0] = !state[0];
                tv.setText(state[0] ? "ON" : "OFF");
                tv.setTextColor(state[0] ? Color.parseColor("#75D9A0") : Color.parseColor("#55C98A"));
            }
        });

        return tv;
    }

    private View createSlidingToggle(final boolean initialOn) {
        final FrameLayout container = new FrameLayout(this);
        final int height = dp(32);
        final int width = dp(58);

        final View track = new View(this);
        GradientDrawable trackBg = new GradientDrawable();
        trackBg.setCornerRadius(height / 2f);
        trackBg.setColor(Color.parseColor(initialOn ? "#238B5B" : "#26394F"));
        trackBg.setStroke(dp(1), Color.parseColor(initialOn ? "#55C98A" : "#3A4D63"));
        track.setBackground(trackBg);
        FrameLayout.LayoutParams trackParams = new FrameLayout.LayoutParams(width, height);
        track.setLayoutParams(trackParams);
        container.addView(track);

        final int thumbSize = dp(24);
        final View thumb = new View(this);
        GradientDrawable thumbBg = new GradientDrawable();
        thumbBg.setShape(GradientDrawable.OVAL);
        thumbBg.setColor(Color.WHITE);
        thumb.setBackground(thumbBg);
        FrameLayout.LayoutParams thumbParams = new FrameLayout.LayoutParams(thumbSize, thumbSize);
        thumbParams.gravity = Gravity.CENTER_VERTICAL;
        thumbParams.leftMargin = dp(4);
        thumb.setLayoutParams(thumbParams);
        container.addView(thumb);

        container.setTag(initialOn);
        container.post(new Runnable() {
            @Override
            public void run() {
                if (container.getWidth() > 0) {
                    float targetX = initialOn ? (width - thumbSize - dp(4)) : dp(4);
                    thumb.setTranslationX(targetX);
                    updateSwitchVisual(track, thumb, initialOn);
                }
            }
        });
        return container;
    }

    private void updateSwitchVisual(View track, View thumb, boolean isOn) {
        ((GradientDrawable) track.getBackground()).setColor(Color.parseColor(isOn ? "#238B5B" : "#26394F"));
        ((GradientDrawable) track.getBackground()).setStroke(dp(1), Color.parseColor(isOn ? "#55C98A" : "#3A4D63"));
        ((GradientDrawable) thumb.getBackground()).setColor(isOn ? Color.WHITE : Color.parseColor("#AFC0D2"));
    }

    private void animateSwitchSlide(final View container, final boolean toOn) {
        if (!(container instanceof FrameLayout)) return;
        FrameLayout fl = (FrameLayout) container;
        if (fl.getChildCount() < 2) return;
        View track = fl.getChildAt(0);
        View thumb = fl.getChildAt(1);
        int width = fl.getWidth();
        if (width == 0) {
            fl.post(new Runnable() {
                @Override
                public void run() {
                    animateSwitchSlide(container, toOn);
                }
            });
            return;
        }
        int thumbSize = thumb.getWidth();
        float targetX = toOn ? (width - thumbSize - dp(4)) : dp(4);
        thumb.animate().translationX(targetX).setDuration(280).setInterpolator(new DecelerateInterpolator()).start();
        updateSwitchVisual(track, thumb, toOn);
    }

    private void setupPermRow(LinearLayout row, View dot, TextView label, View toggle) {
        if (dot != null) row.addView(dot);
        if (label != null) row.addView(label);
        if (toggle != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(dp(12));
            row.addView(toggle, lp);
        }
    }

    private void setupFloatingToggles() {
        setupFloatingToggle(cbFloatGhost, tvFloatGhostStatus, KEY_GHOST);
        setupFloatingToggle(cbFloatGhostV2, tvFloatGhostV2Status, KEY_GHOST_V2);
        setupFloatingToggle(cbFloatFreeze, tvFloatFreezeStatus, KEY_FREEZE);
        setupFloatingToggle(cbFloatTele, tvFloatTeleStatus, KEY_TELE);
    }

    private void setupFloatingToggle(final View toggle, final TextView status, final String key) {
        if (toggle == null) return;
        boolean isOn = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(key, true);
        applyFloatingState(toggle, status, isOn);

        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean current = toggle.getTag() != null && (Boolean) toggle.getTag();
                boolean next = !current;
                animateSwitchSlide(toggle, next);
                applyFloatingState(toggle, status, next);
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(key, next).apply();
            }
        });
    }

    private void applyFloatingState(View toggle, TextView status, boolean isOn) {
        toggle.setTag(isOn);
        if (status != null) {
            String base = status.getText().toString().split(":")[0].trim();
            status.setText(base + ": " + (isOn ? "ON" : "OFF"));
            status.setTextColor(isOn ? Color.parseColor("#75D9A0") : Color.parseColor("#FF5555"));
        }
    }

    private void setupPermissionToggle() {
        cbVpn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = VpnService.prepare(MainActivity.this);
                if (i != null) startActivityForResult(i, REQ_VPN);
                else refreshPermissionStates();
            }
        });

        cbDisplay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(MainActivity.this)) {
                    startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, null), REQ_OVERLAY);
                }
            }
        });

        if (Build.VERSION.SDK_INT >= 33) {
            cbNotif.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIF);
                }
            });
        }
    }
    
    private void refreshPermissionStates() {
        boolean vpnOk = VpnService.prepare(this) == null;
        setPermissionState(dotVpn, tvVpnStatus, cbVpn, "VPN", vpnOk);

        boolean displayOk = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
        setPermissionState(dotDisplay, tvDisplayStatus, cbDisplay, "DISPLAY", displayOk);

        boolean notifOk = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
        setPermissionState(dotNotif, tvNotifStatus, cbNotif, "NOTIFICATIONS", notifOk);
    }

    private void setPermissionState(View dot, TextView label, TextView toggle, String name, boolean granted) {
        if (dot != null) {
            GradientDrawable gd = (GradientDrawable) dot.getBackground();
            gd.setColor(granted ? Color.parseColor("#75D9A0") : Color.parseColor("#FF2D55"));
        }
        if (label != null) {
            label.setText(name + ": " + (granted ? "GRANTED" : "NOT GRANTED"));
            label.setTextColor(granted ? Color.parseColor("#75D9A0") : Color.parseColor("#FF8888"));
        }
        if (toggle != null) {
            toggle.setText(granted ? "ON" : "OFF");
            toggle.setTextColor(granted ? Color.parseColor("#75D9A0") : Color.parseColor("#FF5555"));
            toggle.setTag(granted);
            ((GradientDrawable) toggle.getBackground()).setStroke(dp(2), granted ? Color.parseColor("#75D9A0") : Color.parseColor("#55C98A"));
        }
    }

    private void setUI(boolean on) {
        engineOn = on;
        if (dotEngine != null) {
            GradientDrawable gd = (GradientDrawable) dotEngine.getBackground();
            gd.setColor(on ? Color.parseColor("#55C98A") : Color.parseColor("#8297AD"));
        }
        if (on) {
            btnEngine.setText("STOP ENGINE");
            tvStatus.setText("ENGINE RUNNING");
            tvStatus.setTextColor(Color.parseColor("#A5E5BD"));
            if (tvCtaHint != null) tvCtaHint.setText("Engine is running · tap to stop");
            startEngineBlink(dotEngine);
        } else {
            btnEngine.setText("START ENGINE");
            tvStatus.setText("READY TO START");
            tvStatus.setTextColor(Color.parseColor("#D7E7F8"));
            if (tvCtaHint != null) tvCtaHint.setText(selPkg == null ? "Select a target app to continue" : "Target selected · ready to start");
            stopEngineBlink();
        }
    }

    private void loadApps() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    android.content.pm.PackageManager pm = getPackageManager();
                    List<android.content.pm.PackageInfo> pkgs = pm.getInstalledPackages(0x80);
                    final List<android.content.pm.ApplicationInfo> resList = new ArrayList<>();
                    final List<String> nameList = new ArrayList<>();

                    for (android.content.pm.PackageInfo pi : pkgs) {
                        if (pi == null || pi.applicationInfo == null) continue;
                        if (pi.packageName.equals(getPackageName())) continue;
                        if (pm.getLaunchIntentForPackage(pi.packageName) == null) continue;
                        String label = pm.getApplicationLabel(pi.applicationInfo).toString();
                        resList.add(pi.applicationInfo);
                        nameList.add(label);
                    }

                    for (int i = 1; i < resList.size(); i++) {
                        android.content.pm.ApplicationInfo appVal = resList.get(i);
                        String nameVal = nameList.get(i);
                        int j = i - 1;
                        while (j >= 0 && nameList.get(j).compareToIgnoreCase(nameVal) > 0) {
                            resList.set(j + 1, resList.get(j));
                            nameList.set(j + 1, nameList.get(j));
                            j--;
                        }
                        resList.set(j + 1, appVal);
                        nameList.set(j + 1, nameVal);
                    }

                    final String[] arr = nameList.toArray(new String[0]);

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            apps = resList;
                            names = arr;
                            loaded = true;
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private void checkOverlay() {
        waiting = true;
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, null), REQ_OVERLAY);
        } else {
            checkVpn();
        }
    }

    private void checkVpn() {
        try {
            Intent vpnIntent = VpnService.prepare(this);
            if (vpnIntent != null) {
                startActivityForResult(vpnIntent, REQ_VPN);
            } else {
                startEngine();
            }
        } catch (Exception e) {
            waiting = false;
            setUI(false);
            toast("VPN: " + e.getMessage());
        }
    }

    private boolean isFloatEnabled(String key) {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(key, true);
    }

    private void startEngine() {
        waiting = false;
        try {
            Intent i = new Intent(this, Class.forName("com.fakelag.cryhard8.FakelagOpus1"));
            i.setAction("com.fakelag.cryhard8.SET_APP");
            i.putExtra("PACKAGE", selPkg);
            i.putExtra("SHOW_GHOST", isFloatEnabled(KEY_GHOST));
            i.putExtra("SHOW_GHOST_V2", isFloatEnabled(KEY_GHOST_V2));
            i.putExtra("SHOW_FREEZE", isFloatEnabled(KEY_FREEZE));
            i.putExtra("SHOW_TELE", isFloatEnabled(KEY_TELE));
            startService(i);

            final boolean g = isFloatEnabled(KEY_GHOST);
            final boolean g2 = isFloatEnabled(KEY_GHOST_V2);
            final boolean f = isFloatEnabled(KEY_FREEZE);
            final boolean t = isFloatEnabled(KEY_TELE);

            btnEngine.postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        Intent si = new Intent(MainActivity.this, Class.forName("com.fakelag.cryhard8.FakelagOpus2"));
                        si.putExtra("SHOW_GHOST", g);
                        si.putExtra("SHOW_GHOST_V2", g2);
                        si.putExtra("SHOW_FREEZE", f);
                        si.putExtra("SHOW_TELE", t);
                        startService(si);

                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }, 500L);

            setUI(true);
            toast("Engine is ON!");
        } catch (Exception e) {
            waiting = false;
            setUI(false);
            toast("Error: " + e.getMessage());
        }
    }

    private void stopEngine() {
        waiting = false;
        try {
            stopService(new Intent(this, Class.forName("com.fakelag.cryhard8.FakelagOpus2")));
            Intent i = new Intent(this, Class.forName("com.fakelag.cryhard8.FakelagOpus1"));
            i.setAction("com.fakelag.cryhard8.STOP");
            startService(i);
            
            setUI(false);
            toast("Engine is OFF");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void selectGame(String pkg, String name) {
        selPkg = pkg;
        tvApp.setText("SELECTED: " + name);
        if (tvCtaHint != null) tvCtaHint.setText("Target selected · ready to start");
        toast("Selected " + name);
    }

    private void showPicker() {
        if (apps.isEmpty()) {
            toast("No installed apps found!");
            return;
        }

        final String[] appNames = names;
        final List<android.content.pm.ApplicationInfo> appList = apps;

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("SELECT TARGET APP");
        builder.setItems(appNames, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                android.content.pm.ApplicationInfo ai = appList.get(which);
                selPkg = ai.packageName;
                tvApp.setText("SELECTED: " + appNames[which]);
                if (tvCtaHint != null) tvCtaHint.setText("Target selected · ready to start");
                if (dotApp != null) {
                    GradientDrawable gd = (GradientDrawable) dotApp.getBackground();
                    gd.setColor(Color.parseColor("#75D9A0"));
                }
                tvApp.setScaleX(0.96f);
                tvApp.setScaleY(0.96f);
                tvApp.animate().scaleX(1f).scaleY(1f).setDuration(220).start();
                toast("Selected: " + appNames[which]);
            }
        });
        builder.setNegativeButton("CANCEL", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.dismiss();
            }
        });
        builder.show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_OVERLAY) {
            refreshPermissionStates();
            checkVpn();
        } else if (requestCode == REQ_VPN) {
            refreshPermissionStates();
            if (resultCode == RESULT_OK) {
                startEngine();
            } else {
                waiting = false;
                setUI(false);
                toast("VPN permission was denied!");
            }
        } else {
            refreshPermissionStates();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) {
            refreshPermissionStates();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionStates();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLogoRotation();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopLogoRotation();
    }

    private int dp(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    private void toast(final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void startEngineBlink(final View dot) {
        stopEngineBlink();
        engineBlinkRunnable = new Runnable() {
            boolean bright = true;

            @Override
            public void run() {
                if (dot == null || !engineOn) return;
                GradientDrawable gd = (GradientDrawable) dot.getBackground();
                gd.setColor(bright ? Color.parseColor("#75D9A0") : Color.parseColor("#9BE6BA"));
                bright = !bright;
                mainHandler.postDelayed(this, 180);
            }
        };
        mainHandler.post(engineBlinkRunnable);
    }

    private void stopEngineBlink() {
        if (engineBlinkRunnable != null) {
            mainHandler.removeCallbacks(engineBlinkRunnable);
            engineBlinkRunnable = null;
        }
    }
}
