package com.outofbounds;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

public final class MainActivity extends Activity implements GameView.Actions {
    private static final long POLL_INTERVAL_MS = 250L;
    private static final long BACKGROUND_RETURN_MIN_MS = 650L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            pollSignals();
            handler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    private GameController controller;
    private GameView gameView;
    private FrameLayout rootView;
    private LinearLayout controlOverlay;
    private Button[] controlButtons;
    private SystemSignalReader signalReader;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private ShakeDetector shakeDetector;
    private long pauseStartedMs;
    private long appReturnToken;
    private long shakeToken;
    private long volumeKeyToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager == null ? null : sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        DeviceCapabilities capabilities = new DeviceCapabilities(accelerometer != null);

        SharedPreferences preferences = getSharedPreferences("out_of_bounds_progress", MODE_PRIVATE);
        GameProgress progress = new GameProgress(preferences);
        controller = new GameController(PuzzleCatalog.create(capabilities), progress, BuildMode.rewardGateway());
        signalReader = new SystemSignalReader(this, capabilities);
        gameView = new GameView(this, controller, this);
        rootView = new FrameLayout(this);
        rootView.addView(gameView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        createControlOverlay();
        setContentView(rootView);
        hideSystemUi();

        shakeDetector = new ShakeDetector(() -> {
            shakeToken++;
            pollSignals();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        if (pauseStartedMs > 0L && SystemClock.elapsedRealtime() - pauseStartedMs > BACKGROUND_RETURN_MIN_MS) {
            appReturnToken++;
        }
        pauseStartedMs = 0L;
        startSensors();
        handler.removeCallbacks(pollRunnable);
        handler.post(pollRunnable);
    }

    @Override
    protected void onPause() {
        pauseStartedMs = SystemClock.elapsedRealtime();
        handler.removeCallbacks(pollRunnable);
        stopSensors();
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
            pollSignals();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_UP
                && (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP
                || event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            volumeKeyToken++;
            handler.postDelayed(this::pollSignals, 80L);
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onPrevious() {
        controller.previous();
        pollSignals();
    }

    @Override
    public void onNext() {
        controller.next();
        pollSignals();
    }

    @Override
    public void onHint() {
        controller.requestHint(() -> {
            Haptics.tick(gameView);
            pollSignals();
        });
    }

    @Override
    public void onReset() {
        controller.reset();
        appReturnToken = 0L;
        shakeToken = 0L;
        volumeKeyToken = 0L;
        pollSignals();
    }

    @Override
    public void onDeveloperToggle() {
        controller.toggleDeveloperMode();
        pollSignals();
    }

    @Override
    public void onControlsChanged() {
        syncControls();
    }

    private void startSensors() {
        if (sensorManager != null && accelerometer != null) {
            sensorManager.registerListener(shakeDetector, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    private void stopSensors() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(shakeDetector);
        }
    }

    private void pollSignals() {
        DeviceSignals signals = signalReader.read(appReturnToken, shakeToken, volumeKeyToken);
        boolean solvedNow = controller.evaluate(signals);
        gameView.setSignals(signals);
        syncControls();
        if (solvedNow) {
            Haptics.success(this, gameView);
        }
    }

    private void createControlOverlay() {
        controlOverlay = new LinearLayout(this);
        controlOverlay.setOrientation(LinearLayout.HORIZONTAL);
        controlOverlay.setGravity(Gravity.CENTER);
        controlOverlay.setBackgroundColor(Color.TRANSPARENT);
        controlOverlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        int count = gameView.controlSlotCount();
        controlButtons = new Button[count];
        int gap = Math.round(dp(7f));
        for (int slot = 0; slot < count; slot++) {
            int controlId = gameView.controlIdForSlot(slot);
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setTextColor(Color.TRANSPARENT);
            button.setBackgroundColor(Color.TRANSPARENT);
            button.setMinWidth(0);
            button.setMinHeight(0);
            button.setMinimumWidth(0);
            button.setMinimumHeight(0);
            button.setPadding(0, 0, 0, 0);
            button.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            button.setOnClickListener(view -> {
                gameView.activateControl(controlId);
                syncControls();
            });
            LinearLayout.LayoutParams childParams = new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    1f
            );
            childParams.leftMargin = slot == 0 ? 0 : gap / 2;
            childParams.rightMargin = slot == count - 1 ? 0 : gap / 2;
            controlOverlay.addView(button, childParams);
            controlButtons[slot] = button;
        }

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                Math.round(dp(58f)),
                Gravity.BOTTOM
        );
        rootView.addView(controlOverlay, params);
        rootView.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            alignControlOverlay();
            syncControls();
        });
        controlOverlay.setOnApplyWindowInsetsListener((view, insets) -> {
            alignControlOverlay();
            return insets;
        });
        syncControls();
    }

    private void alignControlOverlay() {
        if (rootView == null || controlOverlay == null || rootView.getWidth() <= 0) {
            return;
        }
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) controlOverlay.getLayoutParams();
        int sideMargin = Math.round(Math.max(dp(22f), rootView.getWidth() * 0.065f));
        params.leftMargin = sideMargin;
        params.rightMargin = sideMargin;
        params.height = Math.round(dp(58f));
        params.bottomMargin = Math.round(Math.max(dp(18f), bottomSafeInset() + dp(14f)));
        controlOverlay.setLayoutParams(params);
    }

    private void syncControls() {
        if (gameView == null || controlButtons == null) {
            return;
        }
        for (int slot = 0; slot < controlButtons.length; slot++) {
            int controlId = gameView.controlIdForSlot(slot);
            Button button = controlButtons[slot];
            button.setText(gameView.controlLabel(controlId));
            button.setContentDescription(gameView.controlAccessibilityLabel(controlId));
            button.setEnabled(gameView.controlEnabled(controlId));
        }
    }

    private float bottomSafeInset() {
        if (rootView == null || rootView.getRootWindowInsets() == null) {
            return 0f;
        }
        WindowInsets insets = rootView.getRootWindowInsets();
        return Math.max(insets.getStableInsetBottom(), insets.getSystemWindowInsetBottom());
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private void hideSystemUi() {
        Window window = getWindow();
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            WindowInsetsController controller = window.getDecorView().getWindowInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        } else {
            window.getDecorView().setSystemUiVisibility(
                    android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                            | android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            );
        }
    }
}
