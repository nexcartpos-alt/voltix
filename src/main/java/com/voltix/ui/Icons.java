package com.voltix.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.function.Consumer;

/** Small vector icons for the toolbar, drawn with Java2D (18x18 design grid). */
final class Icons {
    private Icons() {}

    private static Icon make(Consumer<Graphics2D> painter) {
        return new Icon() {
            public int getIconWidth() { return 18; }
            public int getIconHeight() { return 18; }
            public void paintIcon(java.awt.Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g.translate(x, y);
                g.setColor(c != null && !c.isEnabled() ? new Color(0xB8BFCC) : Theme.INK);
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                painter.accept(g);
                g.dispose();
            }
        };
    }

    private static void line(Graphics2D g, double a, double b, double c, double d) { g.draw(new Line2D.Double(a, b, c, d)); }

    static Icon select() {
        return make(g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(4, 2); p.lineTo(4, 14); p.lineTo(7.2, 10.8); p.lineTo(9.6, 16); p.lineTo(11.6, 15); p.lineTo(9.3, 10); p.lineTo(13.8, 10); p.closePath();
            g.fill(p);
        });
    }
    static Icon wire() {
        return make(g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(3, 14); p.lineTo(8, 14); p.lineTo(8, 5); p.lineTo(15, 5);
            g.draw(p);
            g.fill(new Ellipse2D.Double(1.5, 12.5, 3, 3)); g.fill(new Ellipse2D.Double(13.5, 3.5, 3, 3));
        });
    }
    static Icon rotate() {
        return make(g -> {
            g.draw(new Arc2D.Double(3.5, 3.5, 11, 11, 40, 280, Arc2D.OPEN));
            Path2D p = new Path2D.Double();
            p.moveTo(13.6, 3.2); p.lineTo(14.6, 7.4); p.lineTo(10.4, 6.6); p.closePath();
            g.fill(p);
        });
    }
    static Icon delete() {
        return make(g -> {
            g.draw(new RoundRectangle2D.Double(4.5, 6, 9, 9.5, 1.5, 1.5));
            line(g, 3, 5, 15, 5); line(g, 7, 3, 11, 3); line(g, 7, 8, 7, 13); line(g, 11, 8, 11, 13);
        });
    }
    static Icon undo() {
        return make(g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(14.5, 14); p.curveTo(14.5, 8, 10, 6.5, 5.5, 7.5);
            g.draw(p);
            Path2D h = new Path2D.Double();
            h.moveTo(3, 7.8); h.lineTo(7.4, 3.8); h.lineTo(7.8, 10.6); h.closePath();
            g.fill(h);
        });
    }
    static Icon redo() {
        return make(g -> {
            g.translate(18, 0); g.scale(-1, 1);
            Path2D p = new Path2D.Double();
            p.moveTo(14.5, 14); p.curveTo(14.5, 8, 10, 6.5, 5.5, 7.5);
            g.draw(p);
            Path2D h = new Path2D.Double();
            h.moveTo(3, 7.8); h.lineTo(7.4, 3.8); h.lineTo(7.8, 10.6); h.closePath();
            g.fill(h);
        });
    }
    static Icon zoomIn() { return zoom(true); }
    static Icon zoomOut() { return zoom(false); }
    private static Icon zoom(boolean plus) {
        return make(g -> {
            g.draw(new Ellipse2D.Double(2.5, 2.5, 9.5, 9.5));
            line(g, 11, 11, 15.5, 15.5);
            line(g, 5, 7.25, 9.5, 7.25);
            if (plus) line(g, 7.25, 5, 7.25, 9.5);
        });
    }
    static Icon fit() {
        return make(g -> {
            line(g, 3, 6.5, 3, 3); line(g, 3, 3, 6.5, 3);
            line(g, 11.5, 3, 15, 3); line(g, 15, 3, 15, 6.5);
            line(g, 15, 11.5, 15, 15); line(g, 15, 15, 11.5, 15);
            line(g, 6.5, 15, 3, 15); line(g, 3, 15, 3, 11.5);
        });
    }
    static Icon newDoc() {
        return make(g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(4.5, 2.5); p.lineTo(10.5, 2.5); p.lineTo(13.5, 5.5); p.lineTo(13.5, 15.5); p.lineTo(4.5, 15.5); p.closePath();
            g.draw(p);
            line(g, 10.5, 2.5, 10.5, 5.5); line(g, 10.5, 5.5, 13.5, 5.5);
        });
    }
    static Icon settings() {
        return make(g -> {
            line(g, 3, 4.5, 15, 4.5); line(g, 3, 9, 15, 9); line(g, 3, 13.5, 15, 13.5);
            for (double[] k : new double[][]{{6, 4.5}, {12, 9}, {8, 13.5}}) {
                Ellipse2D e = new Ellipse2D.Double(k[0] - 2, k[1] - 2, 4, 4);
                Color c = g.getColor(); g.setColor(Color.WHITE); g.fill(e); g.setColor(c); g.draw(e);
            }
        });
    }
    static Icon play(Color c) {
        return new Icon() {
            public int getIconWidth() { return 18; }
            public int getIconHeight() { return 18; }
            public void paintIcon(java.awt.Component comp, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y); g.setColor(c);
                Path2D p = new Path2D.Double(); p.moveTo(5, 3); p.lineTo(15, 9); p.lineTo(5, 15); p.closePath();
                g.fill(p); g.dispose();
            }
        };
    }
    static Icon stop() {
        return make(g -> g.fill(new RoundRectangle2D.Double(4, 4, 10, 10, 2, 2)));
    }
    static Icon export() {
        return make(g -> {
            line(g, 9, 3, 9, 11); line(g, 5.5, 7.5, 9, 11); line(g, 12.5, 7.5, 9, 11);
            line(g, 3.5, 14.5, 14.5, 14.5);
        });
    }
}
