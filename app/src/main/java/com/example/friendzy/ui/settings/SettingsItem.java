package com.example.friendzy.ui.settings;

public class SettingsItem {
    public static final int TYPE_HEADER = 0;
    public static final int TYPE_ITEM = 1;
    public static final int TYPE_LOGOUT = 2;
    
    public static final String ACTION_EDIT_PROFILE = "edit_profile";
    public static final String ACTION_CHANGE_PASSWORD = "change_password";
    public static final String ACTION_LANGUAGE = "language";
    public static final String ACTION_THEME = "theme";
    public static final String ACTION_PRIVACY = "privacy";
    public static final String ACTION_BLOCKED_USERS = "blocked_users";
    public static final String ACTION_PUSH_NOTIFICATIONS = "push_notifications";
    public static final String ACTION_EMAIL_NOTIFICATIONS = "email_notifications";
    public static final String ACTION_HELP = "help";
    public static final String ACTION_ABOUT = "about";
    public static final String ACTION_LOGOUT = "logout";
    
    private int type;
    private String title;
    private String description;
    private String action;
    
    public SettingsItem(int type, String title, String description, String action) {
        this.type = type;
        this.title = title;
        this.description = description;
        this.action = action;
    }
    
    public int getType() {
        return type;
    }
    
    public String getTitle() {
        return title;
    }
    
    public String getDescription() {
        return description;
    }
    
    public String getAction() {
        return action;
    }
}

