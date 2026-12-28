package com.gdxstudio.runtime;

import java.util.LinkedHashMap;

/** Traducciones del documento: textos por clave y locale (B2). */
public final class I18nData {
    public String bundle;
    public String defaultLocale = "es";
    /** locale -> (clave -> texto). */
    public final LinkedHashMap<String, LinkedHashMap<String, String>> locales = new LinkedHashMap<>();

    /** Resuelve una clave en el locale dado (con fallback al por defecto);
     *  {@code null} si no existe en ninguno. */
    public String resolve(String key, String locale) {
        LinkedHashMap<String, String> byLocale = locales.get(locale);
        if (byLocale != null && byLocale.containsKey(key)) return byLocale.get(key);
        LinkedHashMap<String, String> byDefault = locales.get(defaultLocale);
        return byDefault == null ? null : byDefault.get(key);
    }

    public boolean isMissing(String key, String locale) {
        return resolve(key, locale) == null;
    }
}
