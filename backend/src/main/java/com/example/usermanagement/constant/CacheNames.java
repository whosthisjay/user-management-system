package com.example.usermanagement.constant;

/**
 * Central cache region names used across Redis and Spring Cache annotations.
 */
public final class CacheNames {

    public static final String COUNTRIES = "countries";
    public static final String COUNTRIES_LIST = "countries_list";
    public static final String STATES = "states";
    public static final String STATES_LIST = "states_list";

    private CacheNames() {
    }
}
