package com.voltix.ui;

import com.voltix.model.*;
import com.voltix.model.Component;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.Optional;

/** Right-hand inspector for the selected object. Invalid values never reach the document. */
final class PropertiesPanel extends JPanel {
    private final CircuitDocument doc;
    private final CircuitCanvas canvas;
    private final CardLayout cards = new CardLayout();
    private final JLabel emptyMsg = new JLabel();
    private final JLabel typeLabel = new JLabel(), rotLabel = new JLabel(), posLabel = new JLabel(), note = new JLabel(), error = new JLabel();
    private final JTextField refField = new JTextField(), valueField = new JTextField();
    private final JLabel valueCaption = new JLabel("Value"), value2Caption = new JLabel("Value 2");
    private final JTextField value2Field = new JTextField();
    private String currentId;
    private boolean busy;

    PropertiesPanel(CircuitDocument doc, CircuitCanvas canvas) {
        this.doc = doc; this.canvas = canvas;
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, Theme.BORDER));
        setPreferredSize(new Dimension(250, 100));

        JLabel title = new JLabel("PROPERTIES");
        title.setFont(Theme.HEADER);
        title.setForeground(Theme.LABEL);
        title.setBorder(new EmptyBorder(14, 14, 8, 0));
        add(title, BorderLayout.NORTH);

        JPanel body = new JPanel(cards);
        body.setOpaque(false);

        emptyMsg.setForeground(Theme.LABEL);
        emptyMsg.setVerticalAlignment(SwingConstants.TOP);
        emptyMsg.setBorder(new EmptyBorder(4, 14, 0, 14));
        body.add(emptyMsg, "empty");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(0, 14, 0, 14));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; c.insets = new Insets(2, 0, 2, 0);
        int row = 0;
        row = addRow(form, c, row, "Type", typeLabel);
        row = addRow(form, c, row, "Reference", refField);
        c.gridy = row++; form.add(valueCaption, c); valueCaption.setForeground(Theme.LABEL);
        c.gridy = row++; form.add(valueField, c);
        c.gridy = row++; form.add(value2Caption, c); value2Caption.setForeground(Theme.LABEL);
        c.gridy = row++; form.add(value2Field, c);
        error.setForeground(Theme.ERROR);
        c.gridy = row++; form.add(error, c);
        row = addRow(form, c, row, "Position", posLabel);
        row = addRow(form, c, row, "Rotation", rotLabel);
        note.setForeground(Theme.WARN);
        c.gridy = row++; form.add(note, c);

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.setOpaque(false);
        JButton rot = new JButton("Rotate  (R)"), del = new JButton("Delete");
        rot.addActionListener(e -> canvas.rotateSelected());
        del.addActionListener(e -> canvas.deleteSelected());
        buttons.add(rot); buttons.add(del);
        c.gridy = row++; c.insets = new Insets(14, 0, 0, 0); form.add(buttons, c);
        c.gridy = row; c.weighty = 1; form.add(Box.createGlue(), c);
        body.add(form, "form");
        add(body, BorderLayout.CENTER);

        for (JTextField f : new JTextField[]{refField, valueField, value2Field}) {
            f.setFont(Theme.UI);
            f.addActionListener(e -> commit(currentId));
            f.addFocusListener(new FocusAdapter() { @Override public void focusLost(FocusEvent e) { if (!busy) commit(currentId); } });
        }
        canvas.addSelectionListener(this::refresh);
        refresh();
    }

    private int addRow(JPanel p, GridBagConstraints c, int row, String caption, JComponent field) {
        JLabel l = new JLabel(caption);
        l.setForeground(Theme.LABEL);
        c.gridy = row++; p.add(l, c);
        c.gridy = row++; p.add(field, c);
        return row;
    }

    private void refresh() {
        if (busy) return;
        busy = true;
        try {
            Optional<Component> now = canvas.selectedComponent();
            String newId = now.map(Component::id).orElse(null);
            if (currentId != null && !currentId.equals(newId)) commit(currentId); // flush pending edit of previous selection
            currentId = newId;
            now = canvas.selectedComponent();
            if (now.isEmpty()) {
                Optional<Wire> w = canvas.selectedWire();
                emptyMsg.setText(w.isPresent()
                        ? "<html><b>Wire</b><br>" + pinName(w.get().a()) + " ↔ " + pinName(w.get().b()) + "<br><br>Press Delete to remove it.</html>"
                        : "<html>Select a component to edit its properties.<br><br>Shortcuts:<br>R rotate · Del delete · F fit view<br>Esc cancel<br>Drag empty space to pan<br>Wheel scrolls · Ctrl+wheel zooms<br>Arrow keys pan</html>");
                cards.show(((JPanel) emptyMsg.getParent()), "empty");
                return;
            }
            Component c = now.get();
            ComponentType t = c.type();
            typeLabel.setText(t.displayName());
            refField.setText(c.ref());
            boolean hasValue = t.valueKind() != ComponentType.ValueKind.NONE;
            valueCaption.setVisible(hasValue);
            valueField.setVisible(hasValue);
            valueCaption.setText(t.valueLabel());
            if (hasValue) valueField.setText(EngineeringValue.format(c.value(), t.unit()));
            ComponentType.Extra ex = t.extra();
            value2Caption.setVisible(ex != null);
            value2Field.setVisible(ex != null);
            if (ex != null) { value2Caption.setText(ex.label()); value2Field.setText(EngineeringValue.format(c.value2(), ex.unit())); }
            posLabel.setText("x " + c.gx() + ",  y " + c.gy());
            rotLabel.setText((c.rot() * 90) + "°");
            note.setText(t.simulated() ? " " : "<html>Drawing only: no simulation model yet. It is ignored by the simulator.</html>");
            error.setText(" ");
            cards.show(((JPanel) emptyMsg.getParent()), "form");
        } finally {
            busy = false;
        }
    }

    private String pinName(PinRef r) {
        return doc.find(r.componentId()).map(c -> c.ref() + "." + c.type().pin(r.pin()).name()).orElse("?");
    }

    private void commit(String id) {
        if (id == null) return;
        Optional<Component> opt = doc.find(id);
        if (opt.isEmpty()) return;
        Component c = opt.get();
        error.setText(" ");

        String ref = refField.getText().trim();
        if (ref.isEmpty() || ref.chars().anyMatch(Character::isWhitespace)) {
            error.setText("Reference can't be empty or contain spaces.");
            return;
        }
        if (doc.isRefInUse(ref, id)) { error.setText("Reference \"" + ref + "\" is already used."); return; }

        Double newValue = null;
        ComponentType t = c.type();
        if (t.valueKind() != ComponentType.ValueKind.NONE) {
            try {
                double v = EngineeringValue.parse(valueField.getText(), t.unit());
                if (t.valueKind() == ComponentType.ValueKind.POSITIVE && v <= 0) throw new NumberFormatException("Value must be greater than zero.");
                newValue = v;
            } catch (NumberFormatException ex) {
                error.setText(ex.getMessage());
                return;
            }
        }
        Double newValue2 = null;
        ComponentType.Extra ex = t.extra();
        if (ex != null) {
            try {
                double v = EngineeringValue.parse(value2Field.getText(), ex.unit());
                boolean ok = ex.max() > 0 ? (v >= 0 && v <= ex.max()) : v > 0;
                if (!ok) throw new NumberFormatException(ex.max() > 0 ? ex.label() + " must be between 0 and " + ex.max() + "." : ex.label() + " must be greater than zero.");
                newValue2 = v;
            } catch (NumberFormatException ex2) {
                error.setText(ex2.getMessage());
                return;
            }
        }
        final Double nv = newValue, nv2 = newValue2;
        boolean refChanged = !ref.equals(c.ref()), valChanged = nv != null && nv != c.value(), val2Changed = nv2 != null && nv2 != c.value2();
        if (refChanged || valChanged || val2Changed) {
            canvas.edit(() -> {
                if (refChanged) doc.setRef(id, ref);
                if (valChanged) doc.setValue(id, nv);
                if (val2Changed) doc.setValue2(id, nv2);
            });
        }
    }
}
