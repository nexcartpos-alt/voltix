package com.voltix.ui;

import java.awt.Color;
import java.awt.Font;

/** Central place for the clean light look. */
final class Theme {
    static final Color BG = new Color(0xF6F7F9);
    static final Color PANEL = new Color(0xFFFFFF);
    static final Color PANEL_ALT = new Color(0xF1F3F6);
    static final Color HOVER = new Color(0xECEFF4);
    static final Color BORDER = new Color(0xE0E4EA);
    static final Color GRID = new Color(0xCDD2DA);
    static final Color INK = new Color(0x2B3340);
    static final Color WIRE = new Color(0x3A4658);
    static final Color ACCENT = new Color(0x2F6FED);
    static final Color ACCENT_DARK = new Color(0x2559C7);
    static final Color ACCENT_SOFT = new Color(0xE3ECFD);
    static final Color LABEL = new Color(0x6B7A99);
    static final Color WARN = new Color(0xB45309);
    static final Color ERROR = new Color(0xC0392B);
    static final Color SUCCESS = new Color(0x1E8E5A);
    static final Font UI = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    static final Font UI_BOLD = UI.deriveFont(Font.BOLD);
    static final Font HEADER = UI.deriveFont(Font.BOLD, 11f);
    static final Color[] TRACE = {
            new Color(0x2F6FED), new Color(0xE8743B), new Color(0x1E8E5A), new Color(0x8E5BD0),
            new Color(0xD64545), new Color(0x1AA3A3), new Color(0xC94FA0), new Color(0xC9A227)};
    private Theme() {}
}
