package com.voltix.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** The Voltix mark: a bolt on a blue rounded square, drawn in code so it needs no image files. */
public final class LogoIcon {
    private LogoIcon() {}

    /** Paints the logo into a size×size square at the origin of g. Matches branding/logo.svg (256-unit design grid). */
    public static void paint(Graphics2D g0, int size) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(size / 256.0, size / 256.0);

        g.setPaint(new GradientPaint(0, 0, new Color(0x4F8BFF), 256, 256, new Color(0x1B46C8)));
        g.fill(new RoundRectangle2D.Double(0, 0, 256, 256, 58, 58));

        if (size >= 48) { // component leads: only where they stay legible
            g.setColor(new Color(255, 255, 255, 150));
            g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(34, 128, 66, 128));
            g.draw(new Line2D.Double(190, 128, 222, 128));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(24, 118, 20, 20));
            g.fill(new Ellipse2D.Double(212, 118, 20, 20));
        }

        Path2D bolt = new Path2D.Double();
        bolt.moveTo(150, 30); bolt.lineTo(72, 146); bolt.lineTo(121, 146);
        bolt.lineTo(105, 226); bolt.lineTo(186, 104); bolt.lineTo(136, 104); bolt.closePath();
        g.setColor(Color.WHITE);
        g.fill(bolt);
        g.dispose();
    }

    public static BufferedImage image(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        paint(g, size);
        g.dispose();
        return img;
    }

    /** Several sizes so the OS picks a sharp one for the title bar, taskbar and Alt-Tab. */
    public static List<Image> images() {
        List<Image> l = new ArrayList<>();
        for (int s : new int[]{16, 24, 32, 48, 64, 128, 256}) l.add(image(s));
        return l;
    }

    public static Icon icon(int size) { return new ImageIcon(image(size * 2).getScaledInstance(size, size, Image.SCALE_SMOOTH)); }
}
