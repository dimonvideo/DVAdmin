package dv.dimonvideo.dvadmin;

import android.content.Context;
import android.content.res.Configuration;

import androidx.preference.PreferenceManager;

final class FontScale {
    static final String PREFERENCE_KEY = "dvc_scale";

    private FontScale() {
    }

    static Context applyTo(Context base) {
        Configuration override = new Configuration();
        override.fontScale = readScale(base);
        return base.createConfigurationContext(override);
    }

    private static float readScale(Context context) {
        try {
            String preference = PreferenceManager.getDefaultSharedPreferences(context)
                    .getString(PREFERENCE_KEY, "1.0f");
            if (preference != null) {
                float scale = Float.parseFloat(preference);
                if (Float.isFinite(scale) && scale > 0f) {
                    return scale;
                }
            }
        } catch (NumberFormatException | ClassCastException ignored) {
            // Для повреждённого значения из настроек используется масштаб по умолчанию.
        }
        return 1f;
    }
}
