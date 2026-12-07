package com.antigem.rajexamtracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.antigem.rajexamtracker.data.AppPrefs;
import com.antigem.rajexamtracker.logic.DateUtil;
import com.antigem.rajexamtracker.logic.StudyMethod;
import com.antigem.rajexamtracker.ui.UiHelper;

/**
 * First-launch onboarding screen where the user permanently chooses their study method.
 */
public class OnboardingActivity extends Activity {

    private static final String STATE_SELECTED_METHOD = "state_selected_method";
    private static final String STATE_EXAM_DATE = "state_exam_date";

    private String selectedMethodId;
    private String selectedExamDate;

    private LinearLayout methodsContainer;
    private TextView btnConfirm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (AppPrefs.isOnboardingDone(this)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_onboarding);

        selectedMethodId = AppPrefs.getDefaultMethodId(this);
        selectedExamDate = AppPrefs.getExamDate(this);

        if (savedInstanceState != null) {
            selectedMethodId = savedInstanceState.getString(STATE_SELECTED_METHOD, selectedMethodId);
            selectedExamDate = savedInstanceState.getString(STATE_EXAM_DATE, selectedExamDate);
        }

        methodsContainer = findViewById(R.id.ob_methods_container);
        btnConfirm = findViewById(R.id.btn_ob_confirm);

        btnConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmSelectionAndStart();
            }
        });

        renderMethodCards();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_METHOD, selectedMethodId);
        outState.putString(STATE_EXAM_DATE, selectedExamDate);
    }

    private void confirmSelectionAndStart() {
        final StudyMethod.Preset activePreset = StudyMethod.findById(selectedMethodId);
        String msg = "You selected:\n" + activePreset.title + "\n\n"
                + "⚠ Warning: Once you confirm, this study method is locked and cannot be changed later. "
                + "If you ever want a different method, you will need to reinstall the app and start from the beginning.\n\n"
                + "Continue with this method?";

        new AlertDialog.Builder(this)
                .setTitle("Confirm Study Method")
                .setMessage(msg)
                .setPositiveButton("Confirm & Start", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        AppPrefs.setDefaultMethodId(OnboardingActivity.this, activePreset.id);
                        AppPrefs.setExamDate(OnboardingActivity.this, selectedExamDate);
                        AppPrefs.setOnboardingDone(OnboardingActivity.this, true);
                        startActivity(new Intent(OnboardingActivity.this, MainActivity.class));
                        finish();
                    }
                })
                .setNegativeButton("Go Back", null)
                .show();
    }

    private void renderMethodCards() {
        methodsContainer.removeAllViews();
        StudyMethod.Preset activePreset = StudyMethod.findById(selectedMethodId);

        for (final StudyMethod.Preset preset : StudyMethod.getAllPresets()) {
            boolean selected = preset.id.equals(activePreset.id);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            int pad = UiHelper.dp(this, 14);
            card.setPadding(pad, pad, pad, pad);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(getColor(R.color.bg_surface));
            bg.setCornerRadius(UiHelper.dp(this, 14));
            bg.setStroke(
                    UiHelper.dp(this, selected ? 2 : 1),
                    getColor(selected ? R.color.accent_primary : R.color.border_subtle));
            card.setBackground(bg);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = UiHelper.dp(this, 10);
            card.setLayoutParams(lp);

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);

            TextView tvTitle = new TextView(this);
            tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tvTitle.setText((selected ? "●  " : "○  ") + preset.title);
            tvTitle.setTextColor(getColor(selected ? R.color.accent_primary : R.color.text_primary));
            tvTitle.setTextSize(15f);
            tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            top.addView(tvTitle);

            if (preset.recommended) {
                TextView rec = UiHelper.createPill(this, "Recommended",
                        getColor(R.color.accent_success_soft), getColor(R.color.accent_success));
                top.addView(rec);
            }
            card.addView(top);

            TextView schedPill = UiHelper.createPill(this, preset.scheduleBadge,
                    getColor(selected ? R.color.accent_primary_soft : R.color.bg_surface_alt),
                    getColor(selected ? R.color.accent_primary : R.color.text_secondary));
            LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            spLp.topMargin = UiHelper.dp(this, 7);
            schedPill.setLayoutParams(spLp);
            card.addView(schedPill);

            TextView tvDesc = new TextView(this);
            tvDesc.setText("Best used for: " + preset.bestUsedFor);
            tvDesc.setTextColor(getColor(R.color.text_secondary));
            tvDesc.setTextSize(12.5f);
            tvDesc.setPadding(0, UiHelper.dp(this, 7), 0, 0);
            card.addView(tvDesc);

            if (selected && preset.countdown) {
                LinearLayout examRow = new LinearLayout(this);
                examRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams erLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                erLp.topMargin = UiHelper.dp(this, 10);
                examRow.setLayoutParams(erLp);

                String examLabel = selectedExamDate != null
                        ? "Target Exam Date: " + DateUtil.formatShortDate(selectedExamDate)
                        : "Set Exam Date (optional)";
                TextView btnExamDate = UiHelper.createChip(this, examLabel, true);
                btnExamDate.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String init = selectedExamDate != null
                                ? selectedExamDate
                                : DateUtil.addDays(DateUtil.todayIso(), 20);
                        int[] ymd = DateUtil.parseIso(init);
                        new DatePickerDialog(OnboardingActivity.this, new DatePickerDialog.OnDateSetListener() {
                            @Override
                            public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                                selectedExamDate = DateUtil.formatIso(year, month + 1, dayOfMonth);
                                renderMethodCards();
                            }
                        }, ymd[0], ymd[1] - 1, ymd[2]).show();
                    }
                });
                examRow.addView(btnExamDate);

                if (selectedExamDate != null) {
                    TextView btnClear = UiHelper.createChip(this, "Clear", false);
                    btnClear.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            selectedExamDate = null;
                            renderMethodCards();
                        }
                    });
                    examRow.addView(btnClear);
                }
                card.addView(examRow);
            }

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedMethodId = preset.id;
                    renderMethodCards();
                }
            });
            methodsContainer.addView(card);
        }

        btnConfirm.setText("Start with " + activePreset.title + " →");
    }
}
