package com.fakelag.cryhard8;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class FloatingService extends Service {

    private WindowManager windowManager;
    private View floatingView;
    private WindowManager.LayoutParams params;

    private TextView txtStatus;
    private Button btnToggleFreeze;

    private boolean isFreezeOn = false;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_menu_layout, null);

        int layoutType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 100;
        params.y = 100;

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        windowManager.addView(floatingView, params);

        final ImageView icon = (ImageView) floatingView.findViewById(R.id.img_float_icon);
        final LinearLayout menuContainer = (LinearLayout) floatingView.findViewById(R.id.menu_container);

        txtStatus = (TextView) floatingView.findViewById(R.id.txt_timer);
        btnToggleFreeze = (Button) floatingView.findViewById(R.id.btn_start_freeze);

        // Tap icon to show/hide menu
        icon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (menuContainer.getVisibility() == View.GONE) {
                    menuContainer.setVisibility(View.VISIBLE);
                } else {
                    menuContainer.setVisibility(View.GONE);
                }
            }
        });

        // Toggle freeze ON/OFF manually
        btnToggleFreeze.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isFreezeOn) {
                    // Turn freeze ON — stays on until clicked again
                    isFreezeOn = true;

                    Intent intent = new Intent(FloatingService.this, FakelagOpus1.class);
                    intent.setAction(FakelagOpus1.ACTION_FREEZE);
                    startService(intent);

                    btnToggleFreeze.setText("UNFREEZE");
                    btnToggleFreeze.setBackgroundColor(0xFFDC2626); // red when active
                    txtStatus.setVisibility(View.VISIBLE);
                    txtStatus.setText("● FREEZE ON");

                } else {
                    // Turn freeze OFF — clears isFreeze flag, normal ping resumes instantly
                    isFreezeOn = false;

                    Intent intent = new Intent(FloatingService.this, FakelagOpus1.class);
                    intent.setAction(FakelagOpus1.ACTION_UNFREEZE);
                    startService(intent);

                    btnToggleFreeze.setText("FREEZE");
                    btnToggleFreeze.setBackgroundColor(0xFF1D4ED8); // blue when idle
                    txtStatus.setVisibility(View.GONE);
                }
            }
        });

        // Draggable icon
        icon.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return false;

                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(floatingView, params);
                        return true;
                }
                return false;
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (floatingView != null && windowManager != null) {
            windowManager.removeView(floatingView);
        }
    }
}
