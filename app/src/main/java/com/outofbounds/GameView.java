package com.outofbounds;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;

import java.util.ArrayList;
import java.util.Locale;

@SuppressLint("ViewConstructor")
final class GameView extends View {
    interface Actions {
        void onPrevious();

        void onNext();

        void onHint();

        void onReset();

        void onDeveloperToggle();

        void onControlsChanged();
    }

    private static final int BG_DARK = Color.rgb(7, 10, 15);
    private static final int BG_MID = Color.rgb(11, 15, 25);
    private static final int WHITE = Color.rgb(245, 247, 250);
    private static final int MUTED = Color.rgb(155, 165, 180);
    private static final int ACCENT = Color.rgb(0, 242, 254);    // Neon Cyan
    private static final int SUCCESS = Color.rgb(0, 255, 135);   // Neon Mint
    private static final float BUTTON_HEIGHT_DP = 58f;
    private static final float BUTTON_BOTTOM_MARGIN_DP = 18f;

    private final GameController controller;
    private final Actions actions;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final ArrayList<ButtonHit> buttons = new ArrayList<>();
    private final GameAccessibilityNodeProvider accessibilityNodeProvider = new GameAccessibilityNodeProvider();
    private final Drawable logoMarkDrawable;
    private DeviceSignals signals = new DeviceSignals();
    private int pressedButton = -1;
    private int accessibilityFocusedButton = -1;
    private long confirmResetUntilMs;

    GameView(Context context, GameController controller, Actions actions) {
        super(context);
        this.controller = controller;
        this.actions = actions;
        this.logoMarkDrawable = context.getDrawable(R.drawable.ic_tota_logo_mark);
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setContentDescription("TOTA puzzle screen");
    }

    void setSignals(DeviceSignals signals) {
        this.signals = signals.copy();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        drawBackground(canvas, width, height);

        float padding = Math.max(22f, width * 0.065f);
        float top = padding + 8f;
        drawHeader(canvas, width, top, padding);
        drawProgress(canvas, width, padding, top + dp(45f));
        drawPuzzle(canvas, width, height, padding);
        if (controller.isGameComplete()) {
            drawEndgamePanel(canvas, width, height, padding);
        } else if (controller.hasFreshClearMessage()) {
            drawCompletionPanel(canvas, width, height, padding);
        } else {
            drawHints(canvas, width, height, padding);
        }
        drawButtons(canvas, width, height, padding);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            pressedButton = hitButton(x, y);
            if (pressedButton >= 0) {
                Haptics.tick(this);
                invalidate();
                return true;
            }
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            int hit = hitButton(x, y);
            int previousPressed = pressedButton;
            pressedButton = -1;
            invalidate();
            if (hit >= 0 && hit == previousPressed) {
                performClick();
                triggerButton(hit);
                return true;
            }
        } else if (event.getAction() == MotionEvent.ACTION_CANCEL) {
            pressedButton = -1;
            invalidate();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    int controlSlotCount() {
        return 4;
    }

    int controlIdForSlot(int slot) {
        return slot;
    }

    String controlLabel(int id) {
        if (id == 0) {
            return "PREV";
        } else if (id == 1) {
            return controller.nextHintLabel();
        } else if (id == 2) {
            return "NEXT";
        } else if (id == 3) {
            return resetLabel();
        }
        return "";
    }

    boolean controlEnabled(int id) {
        if (id == 0) {
            return controller.canGoPrevious();
        } else if (id == 1) {
            return controller.canRequestHint();
        } else if (id == 2) {
            return controller.canGoNext();
        } else if (id == 3) {
            return true;
        }
        return false;
    }

    String controlAccessibilityLabel(int id) {
        String label = controlLabel(id);
        if (id == 0) {
            return "Previous level";
        } else if (id == 1) {
            return controlEnabled(id) ? "Reveal " + label.toLowerCase(Locale.US) : label;
        } else if (id == 2) {
            return "Next level";
        } else if (id == 3) {
            return "SURE?".equals(label) ? "Confirm reset progress" : "Reset progress";
        }
        return label;
    }

    void activateControl(int id) {
        if (!controlEnabled(id)) {
            return;
        }
        Haptics.tick(this);
        performClick();
        triggerButton(id);
    }

    @Override
    public AccessibilityNodeProvider getAccessibilityNodeProvider() {
        return accessibilityNodeProvider;
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        buttons.clear();
        sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
    }

    private void drawBackground(Canvas canvas, int width, int height) {
        // Deep Obsidian Base Gradient
        paint.setShader(new LinearGradient(
                0f, 0f, 0f, height,
                new int[]{BG_DARK, BG_MID, BG_DARK},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0f, 0f, width, height, paint);
        paint.setShader(null);

        // Ambient Puzzle Aura (Center Glow)
        boolean solved = controller.isCurrentSolved();
        int auraColor = solved ? SUCCESS : ACCENT;
        float auraRadius = width * 0.75f;
        float auraCenterY = height * 0.38f;
        paint.setShader(new RadialGradient(
                width / 2f, auraCenterY, auraRadius,
                new int[]{Color.argb(solved ? 38 : 22, Color.red(auraColor), Color.green(auraColor), Color.blue(auraColor)), Color.TRANSPARENT},
                new float[]{0f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(width / 2f, auraCenterY, auraRadius, paint);
        paint.setShader(null);

        // Tech Corner Bracket Frame
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.2f));
        paint.setColor(Color.argb(32, 0, 242, 254));
        float inset = Math.max(16f, width * 0.045f);
        float corner = dp(16f);
        
        // Top-Left Corner Bracket
        Path pathTL = new Path();
        pathTL.moveTo(inset, inset + corner);
        pathTL.lineTo(inset, inset);
        pathTL.lineTo(inset + corner * 1.5f, inset);
        canvas.drawPath(pathTL, paint);

        // Top-Right Corner Bracket
        Path pathTR = new Path();
        pathTR.moveTo(width - inset - corner * 1.5f, inset);
        pathTR.lineTo(width - inset, inset);
        pathTR.lineTo(width - inset, inset + corner);
        canvas.drawPath(pathTR, paint);

        // Bottom-Left Corner Bracket
        Path pathBL = new Path();
        pathBL.moveTo(inset, height - inset - corner);
        pathBL.lineTo(inset, height - inset);
        pathBL.lineTo(inset + corner * 1.5f, height - inset);
        canvas.drawPath(pathBL, paint);

        // Bottom-Right Corner Bracket
        Path pathBR = new Path();
        pathBR.moveTo(width - inset - corner * 1.5f, height - inset);
        pathBR.lineTo(width - inset, height - inset);
        pathBR.lineTo(width - inset, height - inset - corner);
        canvas.drawPath(pathBR, paint);

        paint.setStyle(Paint.Style.FILL);
    }

    private void drawHeader(Canvas canvas, int width, float top, float padding) {
        float logoSize = dp(24f);
        float logoY = top - dp(18f);

        // Vector Logo Mark
        if (logoMarkDrawable != null) {
            logoMarkDrawable.setBounds(
                    (int) padding,
                    (int) logoY,
                    (int) (padding + logoSize),
                    (int) (logoY + logoSize)
            );
            logoMarkDrawable.draw(canvas);
        }

        // App Title Text
        textPaint.setColor(WHITE);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(scaled(18f));
        textPaint.setLetterSpacing(0.14f);
        textPaint.setFakeBoldText(true);
        canvas.drawText("TOTA", padding + logoSize + dp(8f), top, textPaint);

        // Subtitle / Tagline
        textPaint.setFakeBoldText(false);
        textPaint.setTextSize(scaled(7.5f));
        textPaint.setLetterSpacing(0.1f);
        textPaint.setColor(ACCENT);
        canvas.drawText(
                getResources().getString(R.string.app_tagline).toUpperCase(Locale.US),
                padding + logoSize + dp(8f),
                top + dp(15f),
                textPaint
        );

        // Level Pill Badge (Top Right)
        String level = controller.isGameComplete()
                ? "DONE"
                : String.format(Locale.US, "%02d / %02d", controller.currentIndex() + 1, controller.count());

        textPaint.setLetterSpacing(0.06f);
        textPaint.setTextSize(scaled(11.5f));
        textPaint.setFakeBoldText(true);
        float textWidth = textPaint.measureText(level);
        
        float pillPaddingH = dp(10f);
        float pillHeight = dp(24f);
        RectF pillRect = new RectF(
                width - padding - textWidth - pillPaddingH * 2f,
                top - dp(14f),
                width - padding,
                top - dp(14f) + pillHeight
        );

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(45, 0, 242, 254));
        canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.2f));
        paint.setColor(ACCENT);
        canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, paint);
        paint.setStyle(Paint.Style.FILL);

        textPaint.setColor(WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(level, pillRect.centerX(), pillRect.centerY() + dp(4f), textPaint);
        textPaint.setFakeBoldText(false);
    }

    private void drawProgress(Canvas canvas, int width, float padding, float y) {
        float trackLeft = padding;
        float trackRight = width - padding;

        // Base Track
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(3f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Color.argb(35, 255, 255, 255));
        canvas.drawLine(trackLeft, y, trackRight, y, paint);

        // Active Glowing Gradient Line
        float fraction = controller.count() <= 1 ? 1f : controller.currentIndex() / (float) (controller.count() - 1);
        float activeRight = trackLeft + (trackRight - trackLeft) * fraction;

        if (activeRight > trackLeft) {
            paint.setStrokeWidth(dp(4.5f));
            paint.setShader(new LinearGradient(
                    trackLeft, y, activeRight, y,
                    new int[]{ACCENT, SUCCESS},
                    null,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawLine(trackLeft, y, activeRight, y, paint);
            paint.setShader(null);
        }

        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawPuzzle(Canvas canvas, int width, int height, float padding) {
        Puzzle puzzle = controller.currentPuzzle();
        boolean solved = controller.isCurrentSolved();
        float centerY = height * (controller.isGameComplete() ? 0.34f : 0.38f);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        textPaint.setLetterSpacing(0.02f);
        textPaint.setColor(solved ? SUCCESS : WHITE);
        textPaint.setTextSize(scaled(width < 420 ? 32f : 38f));
        StaticLayout clue = layout(puzzle.clue, (int) (width - padding * 2f), Layout.Alignment.ALIGN_CENTER);
        canvas.save();
        canvas.translate(padding, centerY - clue.getHeight() / 2f);
        clue.draw(canvas);
        canvas.restore();

        textPaint.setFakeBoldText(false);
        textPaint.setTextSize(scaled(14f));
        textPaint.setColor(solved ? SUCCESS : MUTED);
        String subline = controller.isGameComplete()
                ? "Season complete."
                : solved ? puzzle.successLine : "Think out of the app.";
        StaticLayout sub = layout(subline, (int) (width - padding * 2f), Layout.Alignment.ALIGN_CENTER);
        canvas.save();
        canvas.translate(padding, centerY + clue.getHeight() / 2f + dp(24f));
        sub.draw(canvas);
        canvas.restore();

        // Solved Celebration Double Pulse Ring
        long sinceSolve = controller.lastSolveRealtimeMs() == 0L
                ? Long.MAX_VALUE
                : SystemClock.elapsedRealtime() - controller.lastSolveRealtimeMs();
        if (sinceSolve < 1400L) {
            float radius1 = dp(24f) + sinceSolve * 0.12f;
            float radius2 = dp(12f) + sinceSolve * 0.08f;
            int alpha = Math.max(0, 220 - (int) (sinceSolve * 0.15f));

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2.5f));
            paint.setColor(Color.argb(alpha, 0, 255, 135));
            canvas.drawCircle(width / 2f, centerY, radius1, paint);

            paint.setStrokeWidth(dp(1.5f));
            paint.setColor(Color.argb(alpha / 2, 0, 242, 254));
            canvas.drawCircle(width / 2f, centerY, radius2, paint);

            paint.setStyle(Paint.Style.FILL);
        }
    }

    private void drawHints(Canvas canvas, int width, int height, float padding) {
        String hint = controller.visibleHint();
        if (hint.isEmpty()) {
            return;
        }
        float boxTop = height * 0.55f;
        float boxBottom = Math.min(controlsTop(height) - dp(40f), boxTop + Math.max(dp(130f), height * 0.18f));
        RectF rect = new RectF(padding, boxTop, width - padding, boxBottom);

        // Glassmorphic Card Background
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                new int[]{Color.argb(220, 22, 31, 48), Color.argb(240, 11, 15, 25)},
                null, Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, dp(14f), dp(14f), paint);
        paint.setShader(null);

        // Glowing Dual-Tone Border
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.5f));
        paint.setColor(Color.argb(120, 0, 242, 254));
        canvas.drawRoundRect(rect, dp(14f), dp(14f), paint);
        paint.setStyle(Paint.Style.FILL);

        // Hint Badge
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setFakeBoldText(true);
        textPaint.setLetterSpacing(0.08f);
        textPaint.setTextSize(scaled(11f));
        textPaint.setColor(ACCENT);
        canvas.drawText("HINT UNLOCKED", rect.left + dp(18f), rect.top + dp(28f), textPaint);

        textPaint.setFakeBoldText(false);
        textPaint.setLetterSpacing(0f);
        textPaint.setTextSize(scaled(14f));
        textPaint.setColor(WHITE);
        StaticLayout layout = layout(hint, (int) (rect.width() - dp(36f)), Layout.Alignment.ALIGN_NORMAL);
        canvas.save();
        canvas.translate(rect.left + dp(18f), rect.top + dp(42f));
        layout.draw(canvas);
        canvas.restore();
    }

    private void drawCompletionPanel(Canvas canvas, int width, int height, float padding) {
        float boxTop = height * 0.56f;
        float boxBottom = Math.min(controlsTop(height) - dp(40f), boxTop + Math.max(dp(145f), height * 0.18f));
        RectF rect = new RectF(padding, boxTop, width - padding, boxBottom);

        // Glassmorphic Green Card Fill
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                new int[]{Color.argb(230, 10, 35, 25), Color.argb(240, 11, 25, 18)},
                null, Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, dp(14f), dp(14f), paint);
        paint.setShader(null);

        // Glowing Mint Border
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.8f));
        paint.setColor(Color.argb(180, 0, 255, 135));
        canvas.drawRoundRect(rect, dp(14f), dp(14f), paint);
        paint.setStyle(Paint.Style.FILL);

        // Checkmark Icon
        float checkCx = rect.left + dp(26f);
        float checkCy = rect.top + dp(26f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(dp(3f));
        paint.setColor(SUCCESS);
        Path check = new Path();
        check.moveTo(checkCx - dp(6f), checkCy);
        check.lineTo(checkCx - dp(1f), checkCy + dp(5f));
        check.lineTo(checkCx + dp(9f), checkCy - dp(7f));
        canvas.drawPath(check, paint);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStyle(Paint.Style.FILL);

        // Header Title
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setFakeBoldText(true);
        textPaint.setLetterSpacing(0.1f);
        textPaint.setTextSize(scaled(11.5f));
        textPaint.setColor(SUCCESS);
        canvas.drawText("LEVEL CLEAR", rect.left + dp(44f), rect.top + dp(30f), textPaint);

        // Fresh Clear Quote
        textPaint.setFakeBoldText(false);
        textPaint.setLetterSpacing(0f);
        textPaint.setTextSize(scaled(15.5f));
        textPaint.setColor(WHITE);
        StaticLayout quote = layout(controller.freshClearQuote(), (int) (rect.width() - dp(36f)), Layout.Alignment.ALIGN_NORMAL);
        canvas.save();
        canvas.translate(rect.left + dp(18f), rect.top + dp(50f));
        quote.draw(canvas);
        canvas.restore();

        // Footer Text
        textPaint.setTextSize(scaled(12f));
        textPaint.setColor(MUTED);
        StaticLayout footer = layout("Take the win. The next wall is waiting.", (int) (rect.width() - dp(36f)), Layout.Alignment.ALIGN_NORMAL);
        canvas.save();
        canvas.translate(rect.left + dp(18f), rect.bottom - footer.getHeight() - dp(14f));
        footer.draw(canvas);
        canvas.restore();
    }

    private void drawEndgamePanel(Canvas canvas, int width, int height, float padding) {
        float boxTop = height * 0.51f;
        float boxBottom = Math.min(controlsTop(height) - dp(40f), boxTop + Math.max(dp(220f), height * 0.26f));
        RectF rect = new RectF(padding, boxTop, width - padding, boxBottom);

        // Glassmorphic Victory Fill
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                new int[]{Color.argb(230, 15, 38, 48), Color.argb(240, 10, 20, 30)},
                null, Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, dp(16f), dp(16f), paint);
        paint.setShader(null);

        // Dual Neon Glowing Border
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.8f));
        paint.setColor(Color.argb(180, 0, 255, 135));
        canvas.drawRoundRect(rect, dp(16f), dp(16f), paint);
        paint.setStyle(Paint.Style.FILL);

        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setFakeBoldText(true);
        textPaint.setLetterSpacing(0.12f);
        textPaint.setTextSize(scaled(11.5f));
        textPaint.setColor(SUCCESS);
        canvas.drawText("SEASON 01 COMPLETE", rect.left + dp(18f), rect.top + dp(30f), textPaint);

        textPaint.setFakeBoldText(true);
        textPaint.setLetterSpacing(0f);
        textPaint.setTextSize(scaled(19f));
        textPaint.setColor(WHITE);
        StaticLayout title = layout("Version 2 begins in 60 days.", (int) (rect.width() - dp(36f)), Layout.Alignment.ALIGN_NORMAL);
        canvas.save();
        canvas.translate(rect.left + dp(18f), rect.top + dp(50f));
        title.draw(canvas);
        canvas.restore();

        textPaint.setFakeBoldText(false);
        textPaint.setTextSize(scaled(13.5f));
        textPaint.setColor(MUTED);
        StaticLayout body = layout(
                "New out-of-app mechanics, sharper device tricks, and a harder premium route are next.",
                (int) (rect.width() - dp(36f)),
                Layout.Alignment.ALIGN_NORMAL
        );
        canvas.save();
        canvas.translate(rect.left + dp(18f), rect.top + dp(105f));
        body.draw(canvas);
        canvas.restore();

        textPaint.setTextSize(scaled(12f));
        textPaint.setColor(ACCENT);
        StaticLayout footer = layout("Keep TOTA installed. Your progress is saved.", (int) (rect.width() - dp(36f)), Layout.Alignment.ALIGN_NORMAL);
        canvas.save();
        canvas.translate(rect.left + dp(18f), rect.bottom - footer.getHeight() - dp(14f));
        footer.draw(canvas);
        canvas.restore();
    }

    private void drawButtons(Canvas canvas, int width, int height, float padding) {
        updateButtonLayout(width, height, padding);

        for (ButtonHit button : buttons) {
            drawButton(canvas, button);
        }
    }

    private void updateButtonLayout(int width, int height, float padding) {
        buttons.clear();
        float y = controlsTop(height);
        float gap = dp(9f);
        int visibleButtons = 4; // Always 4 buttons for end users: PREV, HINT, NEXT, RESET
        float buttonWidth = (width - padding * 2f - gap * (visibleButtons - 1)) / visibleButtons;
        for (int i = 0; i < visibleButtons; i++) {
            float left = padding + (buttonWidth + gap) * i;
            RectF rect = new RectF(left, y, left + buttonWidth, y + buttonHeight());
            if (i == 0) {
                addButton(0, rect, "PREV", controller.canGoPrevious());
            } else if (i == 1) {
                addButton(1, rect, controller.nextHintLabel(), controller.canRequestHint());
            } else if (i == 2) {
                addButton(2, rect, "NEXT", controller.canGoNext());
            } else if (i == 3) {
                addButton(3, rect, resetLabel(), true);
            }
        }
    }

    private void addButton(int id, RectF rect, String label, boolean enabled) {
        buttons.add(new ButtonHit(id, rect, label, enabled));
    }

    private void drawButton(Canvas canvas, ButtonHit button) {
        float radius = dp(14f); // Sleek modern pill shape
        boolean isPressed = button.id == pressedButton;

        // Button Background Fill
        paint.setStyle(Paint.Style.FILL);
        if (!button.enabled) {
            paint.setColor(Color.argb(20, 255, 255, 255));
        } else if (isPressed) {
            paint.setShader(new LinearGradient(
                    button.rect.left, button.rect.top, button.rect.left, button.rect.bottom,
                    new int[]{Color.argb(120, 0, 242, 254), Color.argb(80, 0, 255, 135)},
                    null, Shader.TileMode.CLAMP
            ));
        } else {
            paint.setShader(new LinearGradient(
                    button.rect.left, button.rect.top, button.rect.left, button.rect.bottom,
                    new int[]{Color.argb(80, 22, 31, 48), Color.argb(100, 11, 15, 25)},
                    null, Shader.TileMode.CLAMP
            ));
        }
        canvas.drawRoundRect(button.rect, radius, radius, paint);
        paint.setShader(null);

        // Button Border Stroke
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.4f));
        if (!button.enabled) {
            paint.setColor(Color.argb(30, 255, 255, 255));
        } else if (isPressed) {
            paint.setColor(SUCCESS);
        } else if (button.id == 1 && button.enabled) {
            paint.setColor(Color.argb(160, 0, 255, 135)); // Highlight hint button when ready
        } else {
            paint.setColor(Color.argb(110, 0, 242, 254));
        }
        canvas.drawRoundRect(button.rect, radius, radius, paint);
        paint.setStyle(Paint.Style.FILL);

        // Button Icon & Label
        drawButtonIcon(canvas, button);
        textPaint.setTextSize(scaled(button.label.length() > 6 ? 10f : 11.5f));
        textPaint.setFakeBoldText(true);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(button.enabled ? WHITE : Color.argb(70, 255, 255, 255));
        textPaint.setLetterSpacing(0.04f);
        canvas.drawText(button.label, button.rect.centerX(), button.rect.bottom - dp(8.5f), textPaint);
        textPaint.setFakeBoldText(false);
        textPaint.setLetterSpacing(0f);
    }

    private void drawButtonIcon(Canvas canvas, ButtonHit button) {
        float cx = button.rect.centerX();
        float cy = button.rect.top + button.rect.height() * 0.36f;
        float icon = Math.min(button.rect.width(), button.rect.height()) * 0.16f;

        int strokeColor = !button.enabled ? Color.argb(70, 255, 255, 255)
                : (button.id == 1 ? SUCCESS : ACCENT);

        paint.setColor(strokeColor);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2.2f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);

        if (button.id == 0) {
            // PREV Arrow
            canvas.drawLine(cx + icon * 0.7f, cy - icon, cx - icon * 0.35f, cy, paint);
            canvas.drawLine(cx - icon * 0.35f, cy, cx + icon * 0.7f, cy + icon, paint);
        } else if (button.id == 1) {
            // HINT Lightbulb
            canvas.drawCircle(cx, cy - icon * 0.25f, icon * 0.82f, paint);
            canvas.drawLine(cx - icon * 0.5f, cy + icon * 0.75f, cx + icon * 0.5f, cy + icon * 0.75f, paint);
            canvas.drawLine(cx - icon * 0.25f, cy + icon * 1.2f, cx + icon * 0.25f, cy + icon * 1.2f, paint);
        } else if (button.id == 2) {
            // NEXT Arrow
            canvas.drawLine(cx - icon * 0.7f, cy - icon, cx + icon * 0.35f, cy, paint);
            canvas.drawLine(cx + icon * 0.35f, cy, cx - icon * 0.7f, cy + icon, paint);
        } else if (button.id == 3) {
            // RESET Loop
            RectF arc = new RectF(cx - icon, cy - icon, cx + icon, cy + icon);
            canvas.drawArc(arc, 35f, 285f, false, paint);
            Path head = new Path();
            head.moveTo(cx + icon * 0.9f, cy - icon * 1.1f);
            head.lineTo(cx + icon * 1.45f, cy - icon * 0.65f);
            head.lineTo(cx + icon * 0.75f, cy - icon * 0.35f);
            canvas.drawPath(head, paint);
        }

        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStyle(Paint.Style.FILL);
    }

    private int hitButton(float x, float y) {
        for (ButtonHit button : buttons) {
            if (button.enabled && button.rect.contains(x, y)) {
                return button.id;
            }
        }
        return -1;
    }

    private void triggerButton(int id) {
        if (id == 0) {
            confirmResetUntilMs = 0L;
            actions.onPrevious();
        } else if (id == 1) {
            confirmResetUntilMs = 0L;
            actions.onHint();
        } else if (id == 2) {
            confirmResetUntilMs = 0L;
            actions.onNext();
        } else if (id == 3) {
            long now = SystemClock.elapsedRealtime();
            if (now <= confirmResetUntilMs) {
                confirmResetUntilMs = 0L;
                actions.onReset();
            } else {
                confirmResetUntilMs = now + 2600L;
                invalidate();
                postDelayed(() -> {
                    invalidate();
                    actions.onControlsChanged();
                }, 2700L);
            }
        }
        actions.onControlsChanged();
        sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
    }

    private String resetLabel() {
        return SystemClock.elapsedRealtime() <= confirmResetUntilMs ? "SURE?" : "RESET";
    }

    private StaticLayout layout(String text, int width, Layout.Alignment alignment) {
        TextPaint layoutPaint = new TextPaint(textPaint);
        layoutPaint.setTextAlign(Paint.Align.LEFT);
        return StaticLayout.Builder.obtain(text, 0, text.length(), layoutPaint, Math.max(1, width))
                .setAlignment(alignment)
                .setLineSpacing(0f, 1.08f)
                .setIncludePad(false)
                .build();
    }

    private float controlsTop(int height) {
        return controlsBottom(height) - buttonHeight();
    }

    private float controlsBottom(int height) {
        return height - Math.max(dp(BUTTON_BOTTOM_MARGIN_DP), bottomSafeInset() + dp(14f));
    }

    private float bottomSafeInset() {
        WindowInsets insets = getRootWindowInsets();
        if (insets == null) {
            return 0f;
        }
        return Math.max(insets.getStableInsetBottom(), insets.getSystemWindowInsetBottom());
    }

    private float scaled(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float buttonHeight() {
        return dp(BUTTON_HEIGHT_DP);
    }

    private void ensureButtonsForAccessibility() {
        if (buttons.isEmpty() && getWidth() > 0 && getHeight() > 0) {
            float padding = Math.max(22f, getWidth() * 0.065f);
            updateButtonLayout(getWidth(), getHeight(), padding);
        }
    }

    private ButtonHit buttonByAccessibilityId(int accessibilityId) {
        ensureButtonsForAccessibility();
        for (ButtonHit button : buttons) {
            if (button.accessibilityId() == accessibilityId) {
                return button;
            }
        }
        return null;
    }

    private void sendVirtualButtonEvent(ButtonHit button, int eventType) {
        if (button == null || getParent() == null) {
            return;
        }
        AccessibilityEvent event = AccessibilityEvent.obtain(eventType);
        event.setPackageName(getContext().getPackageName());
        event.setClassName("android.widget.Button");
        event.setContentDescription(button.accessibilityLabel());
        event.setSource(this, button.accessibilityId());
        getParent().requestSendAccessibilityEvent(this, event);
    }

    private static final class ButtonHit {
        final int id;
        final RectF rect;
        final String label;
        final boolean enabled;

        ButtonHit(int id, RectF rect, String label, boolean enabled) {
            this.id = id;
            this.rect = rect;
            this.label = label;
            this.enabled = enabled;
        }

        int accessibilityId() {
            return id + 1;
        }

        String accessibilityLabel() {
            if (id == 0) {
                return "Previous level";
            } else if (id == 1) {
                return enabled ? "Reveal " + label.toLowerCase(Locale.US) : label;
            } else if (id == 2) {
                return "Next level";
            } else if (id == 3) {
                return "SURE?".equals(label) ? "Confirm reset progress" : "Reset progress";
            }
            return label;
        }
    }

    private final class GameAccessibilityNodeProvider extends AccessibilityNodeProvider {
        @Override
        public AccessibilityNodeInfo createAccessibilityNodeInfo(int virtualViewId) {
            ensureButtonsForAccessibility();
            if (virtualViewId == View.NO_ID) {
                AccessibilityNodeInfo info = AccessibilityNodeInfo.obtain(GameView.this);
                info.setSource(GameView.this);
                info.setPackageName(getContext().getPackageName());
                info.setClassName(GameView.class.getName());
                info.setContentDescription("TOTA puzzle screen");
                info.setFocusable(true);
                for (ButtonHit button : buttons) {
                    info.addChild(GameView.this, button.accessibilityId());
                }
                return info;
            }

            ButtonHit button = buttonByAccessibilityId(virtualViewId);
            if (button == null) {
                return null;
            }

            AccessibilityNodeInfo info = AccessibilityNodeInfo.obtain(GameView.this, virtualViewId);
            info.setSource(GameView.this, virtualViewId);
            info.setParent(GameView.this);
            info.setPackageName(getContext().getPackageName());
            info.setClassName("android.widget.Button");
            info.setText(button.label);
            info.setContentDescription(button.accessibilityLabel());
            info.setClickable(true);
            info.setEnabled(button.enabled);
            info.setFocusable(true);
            info.setVisibleToUser(isShown());
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_ACCESSIBILITY_FOCUS);
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLEAR_ACCESSIBILITY_FOCUS);
            info.setAccessibilityFocused(accessibilityFocusedButton == button.id);

            Rect bounds = new Rect(
                    Math.round(button.rect.left),
                    Math.round(button.rect.top),
                    Math.round(button.rect.right),
                    Math.round(button.rect.bottom)
            );
            info.setBoundsInParent(bounds);
            int[] location = new int[2];
            getLocationOnScreen(location);
            bounds.offset(location[0], location[1]);
            info.setBoundsInScreen(bounds);
            return info;
        }

        @Override
        public boolean performAction(int virtualViewId, int action, Bundle arguments) {
            ButtonHit button = buttonByAccessibilityId(virtualViewId);
            if (button == null) {
                return false;
            }
            if (action == AccessibilityNodeInfo.ACTION_CLICK) {
                if (!button.enabled) {
                    return false;
                }
                Haptics.tick(GameView.this);
                sendVirtualButtonEvent(button, AccessibilityEvent.TYPE_VIEW_CLICKED);
                triggerButton(button.id);
                return true;
            }
            if (action == AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS) {
                accessibilityFocusedButton = button.id;
                sendVirtualButtonEvent(button, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED);
                invalidate();
                return true;
            }
            if (action == AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS) {
                if (accessibilityFocusedButton == button.id) {
                    accessibilityFocusedButton = -1;
                    sendVirtualButtonEvent(button, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);
                    invalidate();
                }
                return true;
            }
            return false;
        }
    }
}
