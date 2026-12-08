package ui;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Localised UI strings (Chapter 08 §8.4): {@link #tr(String)}
 * looks a key up in the bundle for the current language.
 * A key missing from every bundle reads back as
 * {@code !key!} — visible in the UI and in screenshots, so a
 * missing translation can never silently show a blank label
 * or the wrong language's text.
 *
 * <p>Bundles are {@code src/main/resources/i18n/messages*.properties}:
 * {@code messages.properties} is English (the fallback),
 * {@code messages_ro.properties} is Romanian. Only
 * {@code "en"} and {@code "ro"} are offered today; any other
 * tag falls back to English with a WARN.
 */
public final class I18n {

    private static final Logger LOGGER = LoggerFactory.getLogger(I18n.class);
    private static final String BASE_NAME = "i18n.messages";

    /** The language tag for English. */
    public static final String ENGLISH = "en";
    /** The language tag for Romanian. */
    public static final String ROMANIAN = "ro";

    private Locale locale;
    private ResourceBundle bundle;

    /** English by default. */
    public I18n() {
        this(ENGLISH);
    }

    /** The given language tag ({@code "en"} or {@code "ro"}). */
    public I18n(String languageTag) {
        setLanguage(languageTag);
    }

    /**
     * The localised string for {@code key}, or {@code !key!}
     * when no bundle has it.
     */
    public String tr(String key) {
        if (key == null) {
            return "!!";
        }
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            return "!" + key + "!";
        }
    }

    /** The localised string with {@code {0}}, {@code {1}} … replaced by the given values. */
    public String tr(String key, Object... args) {
        String pattern = tr(key);
        for (int index = 0; index < args.length; index++) {
            pattern = pattern.replace("{" + index + "}",
                    args[index] == null ? "" : args[index].toString());
        }
        return pattern;
    }

    /** The current language tag ({@code "en"} or {@code "ro"}). */
    public String language() {
        return locale.getLanguage();
    }

    /**
     * Switches language: {@code "en"} or {@code "ro"} (a
     * {@code "ro-RO"} tag is accepted and shortened). Anything
     * else falls back to English with a WARN.
     */
    public void setLanguage(String languageTag) {
        String tag = languageTag == null ? "" : languageTag.trim().toLowerCase(Locale.ROOT);
        if (tag.startsWith("ro")) {
            tag = ROMANIAN;
        } else if (!tag.equals(ENGLISH)) {
            if (!tag.isEmpty()) {
                LOGGER.warn("Unsupported UI language '{}'; using English", languageTag);
            }
            tag = ENGLISH;
        }
        locale = Locale.forLanguageTag(tag);
        bundle = ResourceBundle.getBundle(BASE_NAME, locale);
    }
}
