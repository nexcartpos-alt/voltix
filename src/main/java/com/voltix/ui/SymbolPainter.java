package com.voltix.ui;

import com.voltix.model.ComponentType;
import com.voltix.model.PinDef;

import java.awt.*;
import java.awt.geom.*;

/**
 * Draws component symbols in local grid units. The caller sets up the transform
 * (translate, rotate, scale by grid size) and the stroke. Rendering only: no electrical logic.
 * gridPx > 0: canvas mode. gridPx < 0: palette icon mode (-gridPx = icon scale; small text is skipped).
 */
final class SymbolPainter {
    private SymbolPainter() {}

    static void paint(Graphics2D g, ComponentType t, Color ink, int rot, double gridPx) {
        g.setColor(ink);
        switch (t) {
            case RESISTOR -> { resistor(g); }
            case POTENTIOMETER -> { resistor(g); arrow(g, 0, -2, 0, -0.7, 0.35); }
            case CAPACITOR -> {
                line(g, -3, 0, -0.35, 0); line(g, 0.35, 0, 3, 0);
                line(g, -0.35, -1.1, -0.35, 1.1); line(g, 0.35, -1.1, 0.35, 1.1);
            }
            case ELECTROLYTIC -> {
                line(g, -3, 0, -0.35, 0); line(g, 0.4, 0, 3, 0);
                line(g, -0.35, -1.1, -0.35, 1.1);
                g.draw(new QuadCurve2D.Double(0.4, -1.1, 1.0, 0, 0.4, 1.1));
                line(g, -1.5, -0.8, -0.9, -0.8); line(g, -1.2, -1.1, -1.2, -0.5);
            }
            case INDUCTOR -> {
                line(g, -3, 0, -2, 0); line(g, 2, 0, 3, 0);
                for (int i = 0; i < 4; i++) g.draw(new Arc2D.Double(-2 + i, -0.5, 1, 1, 0, 180, Arc2D.OPEN));
            }
            case FUSE -> {
                line(g, -3, 0, -1.5, 0); line(g, 1.5, 0, 3, 0);
                g.draw(new Rectangle2D.Double(-1.5, -0.5, 3, 1)); line(g, -1.5, 0, 1.5, 0);
            }
            case TRANSFORMER -> {
                line(g, -3, -2, -0.9, -2); line(g, -3, 2, -0.9, 2);
                line(g, 0.9, -2, 3, -2); line(g, 0.9, 2, 3, 2);
                for (int i = 0; i < 4; i++) {
                    g.draw(new Arc2D.Double(-1.4, -2 + i, 1, 1, 90, 180, Arc2D.OPEN));
                    g.draw(new Arc2D.Double(0.4, -2 + i, 1, 1, -90, 180, Arc2D.OPEN));
                }
                line(g, -0.2, -2, -0.2, 2); line(g, 0.2, -2, 0.2, 2);
            }
            case DC_SOURCE -> {
                line(g, -3, 0, -0.3, 0); line(g, 0.3, 0, 3, 0);
                line(g, -0.3, -1.0, -0.3, 1.0); // long plate = +
                Stroke s = g.getStroke();
                g.setStroke(new BasicStroke(((BasicStroke) s).getLineWidth() * 2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                line(g, 0.3, -0.5, 0.3, 0.5);
                g.setStroke(s);
            }
            case AC_SOURCE -> {
                circle(g, 1.5); line(g, -3, 0, -1.5, 0); line(g, 1.5, 0, 3, 0);
                wave(g, 0, 0, 0.9, 0.5);
            }
            case CURRENT_SOURCE -> {
                circle(g, 1.5); line(g, -3, 0, -1.5, 0); line(g, 1.5, 0, 3, 0);
                arrow(g, -0.8, 0, 0.8, 0, 0.4);
            }
            case VCC -> { line(g, 0, 0, 0, -0.9); line(g, -0.8, -0.9, 0.8, -0.9); }
            case GROUND -> {
                line(g, 0, 0, 0, 0.8);
                line(g, -0.9, 0.8, 0.9, 0.8); line(g, -0.55, 1.2, 0.55, 1.2); line(g, -0.2, 1.6, 0.2, 1.6);
            }
            case SWITCH -> {
                line(g, -3, 0, -1.5, 0); line(g, 1.5, 0, 3, 0);
                dot(g, -1.5, 0); dot(g, 1.5, 0); line(g, -1.5, 0, 1.2, -1.1);
            }
            case PUSH_BUTTON -> {
                line(g, -3, 0, -1.2, 0); line(g, 1.2, 0, 3, 0);
                line(g, -1.2, 0, -1.2, -0.5); line(g, 1.2, 0, 1.2, -0.5);
                line(g, -1.6, -0.8, 1.6, -0.8); line(g, 0, -0.8, 0, -1.6); line(g, -0.6, -1.6, 0.6, -1.6);
            }
            case SWITCH_SPDT -> {
                line(g, -3, 0, -1.5, 0); line(g, 1.5, -1, 3, -1); line(g, 1.5, 1, 3, 1);
                dot(g, -1.5, 0); dot(g, 1.5, -1); dot(g, 1.5, 1); line(g, -1.5, 0, 1.3, -0.8);
            }
            case DIODE, LED, ZENER, SCHOTTKY -> {
                diode(g);
                if (t == ComponentType.LED) { arrow(g, -0.2, -1.0, 0.6, -1.8, 0.3); arrow(g, 0.5, -0.8, 1.3, -1.6, 0.3); }
                if (t == ComponentType.ZENER) { line(g, 0.8, -1, 0.4, -1.3); line(g, 0.8, 1, 1.2, 1.3); }
                if (t == ComponentType.SCHOTTKY) {
                    line(g, 0.8, -1, 1.2, -1); line(g, 1.2, -1, 1.2, -0.7);
                    line(g, 0.8, 1, 0.4, 1); line(g, 0.4, 1, 0.4, 0.7);
                }
            }
            case NPN, PNP -> {
                line(g, -3, 0, -0.8, 0); line(g, -0.8, -1.2, -0.8, 1.2);
                line(g, -0.8, -0.6, 1, -1.6); line(g, 1, -1.6, 1, -3);
                line(g, -0.8, 0.6, 1, 1.6); line(g, 1, 1.6, 1, 3);
                if (t == ComponentType.NPN) arrow(g, 0.01, 1.05, 0.64, 1.4, 0.35);
                else arrow(g, 0.28, 1.2, -0.44, 0.8, 0.35);
            }
            case NMOS, PMOS -> {
                line(g, -3, 0, -1, 0); line(g, -1, -1.0, -1, 1.0);
                line(g, -0.5, -1.2, -0.5, -0.7); line(g, -0.5, -0.25, -0.5, 0.25); line(g, -0.5, 0.7, -0.5, 1.2);
                line(g, -0.5, -1, 1, -1); line(g, 1, -1, 1, -3);
                line(g, -0.5, 1, 1, 1); line(g, 1, 1, 1, 3);
                line(g, 1, 0, 1, 1);
                if (t == ComponentType.NMOS) arrow(g, 1, 0, -0.45, 0, 0.35); else arrow(g, -0.5, 0, 0.95, 0, 0.35);
            }
            case OPAMP -> {
                line(g, -3, -1, -2, -1); line(g, -3, 1, -2, 1); line(g, 2, 0, 3, 0);
                Path2D tri = new Path2D.Double();
                tri.moveTo(-2, -2); tri.lineTo(-2, 2); tri.lineTo(2, 0); tri.closePath();
                fillWhite(g, tri); g.draw(tri);
                line(g, -1.8, -1, -1.2, -1); line(g, -1.5, -1.3, -1.5, -0.7); line(g, -1.8, 1, -1.2, 1);
            }
            case THERMISTOR -> { resistor(g); line(g, -1.4, 1.1, 1.4, -1.1); }
            case LDR -> { resistor(g); arrow(g, -1.8, -2.2, -0.9, -1.1, 0.3); arrow(g, -0.9, -2.3, 0.0, -1.2, 0.3); }
            case CRYSTAL -> {
                line(g, -3, 0, -0.7, 0); line(g, 0.7, 0, 3, 0);
                line(g, -0.7, -1, -0.7, 1); line(g, 0.7, -1, 0.7, 1);
                g.draw(new Rectangle2D.Double(-0.35, -0.7, 0.7, 1.4));
            }
            case BUZZER -> {
                line(g, -3, 0, -1.2, 0); line(g, 1.2, 0, 3, 0);
                g.draw(new Rectangle2D.Double(-1.2, -1, 2.4, 2));
                line(g, -0.9, 0, -0.3, 0); line(g, -0.6, -0.3, -0.6, 0.3);
                g.draw(new Arc2D.Double(0.1, -0.5, 0.8, 1.0, -60, 120, Arc2D.OPEN));
            }
            case SPEAKER -> {
                line(g, -3, -1, -1.5, -1); line(g, -3, 1, -1.5, 1);
                g.draw(new Rectangle2D.Double(-1.5, -1.2, 1, 2.4));
                Path2D cone = new Path2D.Double();
                cone.moveTo(-0.5, -1.2); cone.lineTo(1.5, -1.8); cone.lineTo(1.5, 1.8); cone.lineTo(-0.5, 1.2);
                g.draw(cone);
            }
            case MOTOR -> {
                line(g, -3, 0, -1.2, 0); line(g, 1.2, 0, 3, 0);
                circle(g, 1.2);
                label(g, "M", 0, 0, rot, gridPx, 15f, 2);
            }
            case PHOTODIODE -> { diode(g); arrow(g, -0.9, -2.0, -0.1, -1.2, 0.3); arrow(g, 0.1, -2.0, 0.9, -1.2, 0.3); }
            case BRIDGE -> {
                line(g, -3, 0, -2, 0); line(g, 2, 0, 3, 0); line(g, 0, -3, 0, -2); line(g, 0, 2, 0, 3);
                Path2D d = new Path2D.Double();
                d.moveTo(-2, 0); d.lineTo(0, -2); d.lineTo(2, 0); d.lineTo(0, 2); d.closePath();
                fillWhite(g, d); g.draw(d);
                label(g, "+", 0, -1.0, rot, gridPx, 11f, 2); label(g, "−", 0, 1.0, rot, gridPx, 11f, 2);
                label(g, "~", -1.0, 0, rot, gridPx, 11f, 2); label(g, "~", 1.0, 0, rot, gridPx, 11f, 2);
            }
            case NJFET, PJFET -> {
                line(g, -3, 0, -1.2, 0); line(g, 0, -1.5, 0, 1.5);
                line(g, 0, -1.5, 1, -1.5); line(g, 1, -1.5, 1, -3);
                line(g, 0, 1.5, 1, 1.5); line(g, 1, 1.5, 1, 3);
                if (t == ComponentType.NJFET) arrow(g, -1.2, 0, -0.05, 0, 0.35); else arrow(g, -0.05, 0, -1.2, 0, 0.35);
            }
            case SCR -> {
                line(g, 0, -3, 0, -1); line(g, 0, 1, 0, 3);
                Path2D tri = new Path2D.Double();
                tri.moveTo(-1, -1); tri.lineTo(1, -1); tri.lineTo(0, 1); tri.closePath();
                fillWhite(g, tri); g.draw(tri);
                line(g, -1, 1, 1, 1);
                line(g, -3, 2, -1.2, 2); line(g, -1.2, 2, -0.5, 1);
            }
            case REGULATOR -> box(g, t, "REG", rot, gridPx);
            case COUNTER -> box(g, t, "CTR", rot, gridPx);
            case SHIFT_REG -> box(g, t, "SR", rot, gridPx);
            case LOGIC_PROBE -> {
                line(g, -3, 0, -1.2, 0); circle(g, 1.2);
                g.fill(new Ellipse2D.Double(-0.4, -0.4, 0.8, 0.8));
            }
            case AND, OR, NOT, NAND, NOR, XOR, BUFFER, XNOR -> gate(g, t);
            case TIMER_555 -> box(g, t, "555", rot, gridPx);
            case FLIP_FLOP -> box(g, t, "D FF", rot, gridPx);
            case FULL_ADDER -> box(g, t, "FA", rot, gridPx);
            case MULTIMETER -> box(g, t, "MM", rot, gridPx);
            case OSCILLOSCOPE -> { box(g, t, null, rot, gridPx); wave(g, 0, 0, 0.9, 0.6); }
            case FUNC_GEN -> { box(g, t, null, rot, gridPx); wave(g, -0.3, 0, 0.8, 0.6); }
            case VOLTMETER, AMMETER -> {
                line(g, -3, 0, -1.2, 0); line(g, 1.2, 0, 3, 0);
                circle(g, 1.2);
                label(g, t == ComponentType.VOLTMETER ? "V" : "A", 0, 0, rot, gridPx, 15f, 2);
            }
            case LAMP -> {
                line(g, -3, 0, -1.2, 0); line(g, 1.2, 0, 3, 0);
                circle(g, 1.2);
                line(g, -0.85, -0.85, 0.85, 0.85); line(g, -0.85, 0.85, 0.85, -0.85);
            }
        }
    }

    // ---------- shapes ----------
    private static void resistor(Graphics2D g) {
        line(g, -3, 0, -2, 0);
        Path2D p = new Path2D.Double();
        p.moveTo(-2, 0);
        double[] xs = {-1.75, -1.25, -0.75, -0.25, 0.25, 0.75, 1.25, 1.75};
        for (int i = 0; i < xs.length; i++) p.lineTo(xs[i], i % 2 == 0 ? -0.6 : 0.6);
        p.lineTo(2, 0);
        g.draw(p);
        line(g, 2, 0, 3, 0);
    }

    private static void diode(Graphics2D g) {
        line(g, -3, 0, -0.8, 0); line(g, 0.8, 0, 3, 0);
        Path2D tri = new Path2D.Double();
        tri.moveTo(-0.8, -1); tri.lineTo(-0.8, 1); tri.lineTo(0.8, 0); tri.closePath();
        fillWhite(g, tri); g.draw(tri);
        line(g, 0.8, -1, 0.8, 1);
    }

    private static void gate(Graphics2D g, ComponentType t) {
        boolean single = t == ComponentType.NOT || t == ComponentType.BUFFER;
        boolean bubble = t == ComponentType.NAND || t == ComponentType.NOR || t == ComponentType.XNOR || t == ComponentType.NOT;
        boolean orFamily = t == ComponentType.OR || t == ComponentType.NOR || t == ComponentType.XOR || t == ComponentType.XNOR;
        double tip;
        if (single) line(g, -3, 0, -1, 0);
        else { double lx = orFamily ? -1.3 : -1.5; line(g, -3, -1, lx, -1); line(g, -3, 1, lx, 1); }
        Path2D body = new Path2D.Double();
        if (single) {
            body.moveTo(-1, -1); body.lineTo(-1, 1); body.lineTo(1, 0); body.closePath(); tip = 1;
        } else if (orFamily) {
            body.moveTo(-1.6, -1.5);
            body.curveTo(0, -1.5, 1, -0.8, 1.6, 0);
            body.curveTo(1, 0.8, 0, 1.5, -1.6, 1.5);
            body.quadTo(-0.7, 0, -1.6, -1.5);
            body.closePath(); tip = 1.6;
        } else {
            body.moveTo(-1.5, -1.5); body.lineTo(0, -1.5);
            body.append(new Arc2D.Double(-1.5, -1.5, 3, 3, 90, -180, Arc2D.OPEN), true);
            body.lineTo(-1.5, 1.5); body.closePath(); tip = 1.5;
        }
        fillWhite(g, body); g.draw(body);
        if (t == ComponentType.XOR || t == ComponentType.XNOR) g.draw(new QuadCurve2D.Double(-2.0, -1.5, -1.1, 0, -2.0, 1.5));
        if (bubble) {
            Ellipse2D e = new Ellipse2D.Double(tip, -0.25, 0.5, 0.5);
            fillWhite(g, e); g.draw(e); line(g, tip + 0.5, 0, 3, 0);
        } else line(g, tip, 0, 3, 0);
    }

    /** IC-style body with stubs and (in canvas mode) pin names. */
    private static void box(Graphics2D g, ComponentType t, String title, int rot, double gridPx) {
        double[] b = t.bounds();
        double x0 = b[0] + 1, x1 = b[2] - 1;
        RoundRectangle2D body = new RoundRectangle2D.Double(x0, b[1], x1 - x0, b[3] - b[1], 0.4, 0.4);
        fillWhite(g, body);
        g.draw(body);
        for (PinDef p : t.pins()) {
            double sx = p.x() < 0 ? x0 : x1;
            line(g, p.x(), p.y(), sx, p.y());
            if (gridPx > 0) label(g, p.name(), p.x() < 0 ? x0 + 0.15 : x1 - 0.15, p.y(), rot, gridPx, 9f, p.x() < 0 ? -1 : 1);
        }
        if (title != null) label(g, title, 0, 0, rot, gridPx, 15f, 2);
    }

    private static void wave(Graphics2D g, double cx, double cy, double halfW, double amp) {
        Path2D w = new Path2D.Double();
        int n = 24;
        for (int i = 0; i <= n; i++) {
            double x = cx - halfW + 2 * halfW * i / n, y = cy - amp * Math.sin(i / (double) n * 2 * Math.PI);
            if (i == 0) w.moveTo(x, y); else w.lineTo(x, y);
        }
        g.draw(w);
    }

    // ---------- helpers ----------
    private static void circle(Graphics2D g, double r) {
        Ellipse2D e = new Ellipse2D.Double(-r, -r, 2 * r, 2 * r);
        fillWhite(g, e); g.draw(e);
    }

    private static void dot(Graphics2D g, double x, double y) {
        Ellipse2D e = new Ellipse2D.Double(x - 0.15, y - 0.15, 0.3, 0.3);
        g.fill(e);
    }

    private static void fillWhite(Graphics2D g, Shape s) {
        Color c = g.getColor();
        g.setColor(Color.WHITE); g.fill(s); g.setColor(c);
    }

    private static void arrow(Graphics2D g, double tx, double ty, double hx, double hy, double s) {
        double a = Math.atan2(hy - ty, hx - tx);
        g.draw(new Line2D.Double(tx, ty, hx, hy));
        Path2D p = new Path2D.Double();
        p.moveTo(hx, hy);
        p.lineTo(hx - s * Math.cos(a - 0.45), hy - s * Math.sin(a - 0.45));
        p.lineTo(hx - s * Math.cos(a + 0.45), hy - s * Math.sin(a + 0.45));
        p.closePath();
        g.fill(p);
    }

    /** Draws upright text at a local point; align: -1 left, 1 right, 2 centered. */
    static void label(Graphics2D g, String text, double lx, double ly, int rot, double gridPx, float size, int align) {
        double sc = Math.abs(gridPx);
        if (sc == 0 || (gridPx < 0 && size < 14)) return;
        AffineTransform saved = g.getTransform();
        g.translate(lx, ly);
        g.rotate(-rot * Math.PI / 2);
        g.scale(1.0 / sc, 1.0 / sc);
        g.setFont(Theme.UI.deriveFont(size));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text);
        int x = align == -1 ? 0 : align == 1 ? -w : -w / 2;
        if (rot % 2 == 1 && align != 2) x = -w / 2;
        g.drawString(text, x, fm.getAscent() / 2 - 1);
        g.setTransform(saved);
    }

    private static void line(Graphics2D g, double x1, double y1, double x2, double y2) {
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }
}
