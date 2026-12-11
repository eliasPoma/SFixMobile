package com.example.SFixMobile.security;

import java.util.Set;

public final class AppPermissions {
    public static final String ORDERS = "ORDERS";
    public static final String INVENTORY_READ = "INVENTORY_READ";
    public static final String PARTS_ASSIGNMENT = "PARTS_ASSIGNMENT";
    public static final String CLIENTS = "CLIENTS";
    public static final String PAYMENTS = "PAYMENTS";
    public static final String DASHBOARD = "DASHBOARD";
    public static final String USERS = "USERS";
    public static final String INVENTORY_ADMIN = "INVENTORY_ADMIN";

    public static final Set<String> ALL = Set.of(
        ORDERS, INVENTORY_READ, PARTS_ASSIGNMENT, CLIENTS,
        PAYMENTS, DASHBOARD, USERS, INVENTORY_ADMIN
    );

    private AppPermissions() {}
}
