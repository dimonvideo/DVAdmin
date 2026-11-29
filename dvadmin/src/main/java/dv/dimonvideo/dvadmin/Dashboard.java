package dv.dimonvideo.dvadmin;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

import dv.dimonvideo.dvadmin.databinding.LayoutBinding;
import dv.dimonvideo.dvadmin.databinding.RowBinding;
import dv.dimonvideo.dvadmin.util.AppController;

final class Dashboard {
    private enum Section {
        PENDING(R.string.dashboard_pending, 2, R.color.dashboard_surface, R.color.dashboard_outline,
                R.color.dashboard_accent_bg, R.color.dashboard_accent_ink),
        REPORTS(R.string.dashboard_reports, 2, R.color.dashboard_complaint, R.color.dashboard_complaint_outline,
                R.color.dashboard_complaint_bg, R.color.dashboard_complaint_ink),
        STATS(R.string.dashboard_stats, 3, R.color.dashboard_metric, R.color.dashboard_metric_outline,
                R.color.dashboard_metric_bg, R.color.dashboard_metric_ink);

        final int title;
        final int columns;
        final int surface;
        final int outline;
        final int iconBackground;
        final int iconColor;

        Section(int title, int columns, int surface, int outline, int iconBackground, int iconColor) {
            this.title = title;
            this.columns = columns;
            this.surface = surface;
            this.outline = outline;
            this.iconBackground = iconBackground;
            this.iconColor = iconColor;
        }
    }

    private enum Card {
        UPLOADER(Section.PENDING, R.string.uploader, R.string.dashboard_uploader,
                R.drawable.ic_dashboard_folder, AppController::is_uploader, "/logs/uploader/0", "uploader"),
        VIDEO(Section.PENDING, R.string.vuploader, R.string.dashboard_video,
                R.drawable.ic_dashboard_video, AppController::is_vuploader, "/logs/vuploader/0", "vuploader"),
        MUSIC(Section.PENDING, R.string.muzon, R.string.dashboard_music,
                R.drawable.ic_dashboard_music, AppController::is_muzon, "/logs/muzon/0", "muzon"),
        NEWS(Section.PENDING, R.string.usernews, R.string.dashboard_news,
                R.drawable.ic_dashboard_news, AppController::is_usernews, "/logs/usernews/0", "usernews"),
        GALLERY(Section.PENDING, R.string.gallery, R.string.dashboard_gallery,
                R.drawable.ic_dashboard_gallery, AppController::is_gallery, "/logs/gallery/0", "gallery"),
        DEVICES(Section.PENDING, R.string.devices, R.string.dashboard_devices,
                R.drawable.ic_dashboard_devices, AppController::is_devices, "/logs/device/0", "device"),
        FORUM(Section.PENDING, R.string.forum, R.string.dashboard_forum,
                R.drawable.ic_dashboard_forum, AppController::is_forum, "/fadmin", null),
        REPORT_FILES(Section.REPORTS, R.string.abuse_file, R.string.dashboard_report_files,
                R.drawable.ic_dashboard_report, AppController::is_abuse_file, "/forum/topic_1728146352", null),
        REPORT_FORUM(Section.REPORTS, R.string.abuse_forum, R.string.dashboard_report_forum,
                R.drawable.ic_dashboard_forum, AppController::is_abuse_forum, "/forum/topic_1728146368", null),
        SPACE(Section.STATS, R.string.space, R.string.dashboard_space,
                R.drawable.ic_dashboard_space, AppController::is_space, null, null),
        VISITORS(Section.STATS, R.string.visitors, R.string.dashboard_visitors,
                R.drawable.ic_dashboard_visitors, AppController::is_visitors, null, null),
        INDEX(Section.STATS, R.string.tic, R.string.dashboard_yandex,
                R.drawable.ic_dashboard_index, controller -> true, null, null);

        final Section section;
        final int dataLabel;
        final int label;
        final int icon;
        final Predicate<AppController> enabled;
        final String path;
        final String clientAction;

        Card(Section section, int dataLabel, int label, int icon, Predicate<AppController> enabled,
             String path, String clientAction) {
            this.section = section;
            this.dataLabel = dataLabel;
            this.label = label;
            this.icon = icon;
            this.enabled = enabled;
            this.path = path;
            this.clientAction = clientAction;
        }
    }

    interface OpenCard {
        void open(String url, String clientAction, int label);
    }

    private final Context context;
    private final LayoutBinding binding;
    private final AppController controller;
    private final OpenCard openCard;
    private final LayoutInflater inflater;
    private final List<Resources> dataResources;
    private final Map<String, Integer> dataLabels = new HashMap<>();
    private final Map<Integer, String> values = new HashMap<>();
    private final int gap;

    Dashboard(LayoutBinding binding, AppController controller, OpenCard openCard) {
        this.context = binding.getRoot().getContext();
        this.binding = binding;
        this.controller = controller;
        this.openCard = openCard;
        inflater = LayoutInflater.from(context);
        gap = dp(10);

        // Older cached data stores the labels in the app language used when it was saved.
        dataResources = Arrays.asList(context.getResources(), resourcesFor(Locale.ENGLISH),
                resourcesFor(Locale.forLanguageTag("ru")));
        registerLabel(R.string.today);
        for (Card card : Card.values()) {
            registerLabel(card.dataLabel);
        }

        setUpdated(null);
        render();
    }

    // This context reads old cache labels without switching the app language.
    @SuppressLint("AppBundleLocaleChanges")
    private Resources resourcesFor(Locale locale) {
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        configuration.setLocale(locale);
        return context.createConfigurationContext(configuration).getResources();
    }

    private void registerLabel(int label) {
        for (Resources resources : dataResources) {
            dataLabels.put(resources.getString(label), label);
        }
    }

    void setData(List<String> names, List<String> counts) {
        values.clear();
        int length = Math.min(names.size(), counts.size());
        for (int index = 0; index < length; index++) {
            Integer label = dataLabels.get(names.get(index));
            if (label != null) {
                values.put(label, counts.get(index));
            }
        }
        render();
    }

    void setUpdated(String subtitle) {
        String value = subtitle;
        for (Resources resources : dataResources) {
            if (subtitle == null || subtitle.equals(resources.getString(R.string.no_data))) {
                value = null;
                break;
            }
            String prefix = resources.getString(R.string.actually);
            if (subtitle.startsWith(prefix)) {
                value = subtitle.substring(prefix.length());
                break;
            }
        }
        binding.updated.setText(context.getString(R.string.dashboard_updated, displayValue(value)));
    }

    private String displayValue(String value) {
        return value == null || value.trim().isEmpty()
                ? context.getString(R.string.dashboard_no_value)
                : value;
    }

    private void render() {
        binding.today.setText(materialsSummary());
        String today = values.get(R.string.today);
        boolean hasToday = today != null && !today.trim().isEmpty();
        binding.todayDetails.setText(today);
        binding.todayDetails.setVisibility(hasToday ? View.VISIBLE : View.GONE);
        binding.dashboardSections.removeAllViews();
        for (Section section : Section.values()) {
            renderSection(section);
        }
    }

    private String materialsSummary() {
        int total = 0;
        boolean hasPendingSection = false;
        for (Card card : Card.values()) {
            if (card.section != Section.PENDING || !card.enabled.test(controller)) {
                continue;
            }
            String value = values.get(card.dataLabel);
            if (value == null) {
                return context.getString(R.string.dashboard_no_value);
            }
            try {
                int count = Integer.parseInt(value.trim());
                if (count < 0) {
                    return context.getString(R.string.dashboard_no_value);
                }
                total = Math.addExact(total, count);
            } catch (NumberFormatException | ArithmeticException ignored) {
                return context.getString(R.string.dashboard_no_value);
            }
            hasPendingSection = true;
        }
        if (!hasPendingSection) {
            return context.getString(R.string.dashboard_no_value);
        }
        return total == 0
                ? context.getString(R.string.dashboard_no_new_items)
                : context.getResources().getQuantityString(R.plurals.dashboard_materials, total, total);
    }

    private void renderSection(Section section) {
        LinearLayout row = null;
        int column = 0;
        for (Card card : Card.values()) {
            if (card.section != section || !card.enabled.test(controller)) {
                continue;
            }
            if (row == null) {
                TextView title = (TextView) inflater.inflate(R.layout.dashboard_section, binding.dashboardSections, false);
                title.setText(section.title);
                binding.dashboardSections.addView(title);
                row = addRow();
            } else if (column == section.columns) {
                column = 0;
                row = addRow();
            }
            addCard(row, column++, card);
        }
    }

    private LinearLayout addRow() {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = gap;
        binding.dashboardSections.addView(row, params);
        return row;
    }

    private LinearLayout.LayoutParams cellLayoutParams(int column) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        if (column > 0) {
            params.setMarginStart(gap);
        }
        return params;
    }

    private void addCard(LinearLayout row, int column, Card card) {
        Section section = card.section;
        RowBinding cell = RowBinding.inflate(inflater, row, false);
        cell.getRoot().setCardBackgroundColor(color(section.surface));
        cell.getRoot().setStrokeColor(color(section.outline));

        String label = context.getString(card.label);
        String value = displayValue(values.get(card.dataLabel));
        cell.cardLabel.setText(label);
        cell.cardValue.setText(value);
        cell.cardIcon.setImageResource(card.icon);
        cell.cardIcon.setColorFilter(color(section.iconColor));
        GradientDrawable iconBackground = new GradientDrawable();
        iconBackground.setShape(GradientDrawable.OVAL);
        iconBackground.setColor(color(section.iconBackground));
        cell.cardIcon.setBackground(iconBackground);
        cell.cardLink.setColorFilter(color(section.iconColor));

        cell.getRoot().setScreenReaderFocusable(true);
        if (section == Section.STATS) {
            int iconSize = dp(22);
            LinearLayout.LayoutParams iconParams = (LinearLayout.LayoutParams) cell.cardIcon.getLayoutParams();
            iconParams.width = iconSize;
            iconParams.height = iconSize;
            cell.cardIcon.setLayoutParams(iconParams);
            int iconPadding = dp(4);
            cell.cardIcon.setPadding(iconPadding, iconPadding, iconPadding, iconPadding);
            int horizontalPadding = dp(8);
            cell.cardContent.setPadding(horizontalPadding, dp(12), horizontalPadding, dp(12));
            LinearLayout.LayoutParams valueParams = (LinearLayout.LayoutParams) cell.cardValue.getLayoutParams();
            valueParams.width = LinearLayout.LayoutParams.WRAP_CONTENT;
            valueParams.weight = 0f;
            valueParams.setMarginStart(dp(4));
            cell.cardValue.setLayoutParams(valueParams);
            cell.cardValue.setAutoSizeTextTypeUniformWithConfiguration(10, 16, 1, TypedValue.COMPLEX_UNIT_SP);
            cell.cardHeading.setGravity(Gravity.CENTER);
            cell.cardValue.setGravity(Gravity.CENTER);
            cell.cardLabel.setGravity(Gravity.CENTER);
            TextViewCompat.setTextAppearance(cell.cardLabel, R.style.TextAppearance_DVAdmin_Dashboard_MetricLabel);
            cell.cardLink.setVisibility(View.GONE);
        } else {
            cell.getRoot().setFocusable(true);
            cell.getRoot().setContentDescription(context.getString(
                    R.string.dashboard_card_description, context.getString(section.title), label, value));
            cell.getRoot().setOnClickListener(view -> openCard.open(
                    Config.BASE_URL + card.path, card.clientAction, card.label));
        }

        row.addView(cell.getRoot(), cellLayoutParams(column));
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private int color(int resource) {
        return ContextCompat.getColor(context, resource);
    }
}
