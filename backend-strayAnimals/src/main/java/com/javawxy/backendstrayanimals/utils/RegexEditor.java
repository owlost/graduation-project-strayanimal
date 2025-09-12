package com.javawxy.backendstrayanimals.utils;

public abstract class RegexEditor {
    /**
     * uk phone
     */
    public static final String PHONE_REGEX = "^(\\+44\\s?7\\d{3}|\\(?07\\d{3}\\)?)\\s?\\d{3}\\s?\\d{3}$";

    /**
     * email
     */
    public static final String EMAIL_REGEX = "^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\\.[a-zA-Z0-9_-]+)+$";
}
