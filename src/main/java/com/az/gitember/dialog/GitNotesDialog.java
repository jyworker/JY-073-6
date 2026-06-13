package com.az.gitember.dialog;

import com.az.gitember.service.GitNotesService;

import javax.swing.*;
import java.awt.*;

public class GitNotesDialog extends JDialog {

    private boolean confirmed = false;
    private boolean deleteRequested = false;
    private final JTextArea noteArea;
    private final JTextField shaField;
    private final JTextField refField;
    private final boolean isEdit;

    public GitNotesDialog(Frame parent, String commitSha, String existingNote) {
        super(parent, existingNote != null ? "Edit Git Note" : "Add Git Note",
                ModalityType.DOCUMENT_MODAL);
        this.isEdit = existingNote != null;
        setMinimumSize(new Dimension(500, 350));
        setSize(500, 350);
        setLocationRelativeTo(parent);

        JPanel mainPanel = new JPanel(new BorderLayout(8, 8));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel fieldsPanel = new JPanel(new GridBagLayout());
        GridBagConstraints lblGbc = new GridBagConstraints();
        lblGbc.anchor = GridBagConstraints.WEST;
        lblGbc.insets = new Insets(2, 2, 2, 4);

        GridBagConstraints fldGbc = new GridBagConstraints();
        fldGbc.fill = GridBagConstraints.HORIZONTAL;
        fldGbc.weightx = 1.0;
        fldGbc.insets = new Insets(2, 0, 2, 4);

        lblGbc.gridx = 0; lblGbc.gridy = 0;
        fieldsPanel.add(new JLabel("Commit SHA:"), lblGbc);
        fldGbc.gridx = 1; fldGbc.gridy = 0;
        shaField = new JTextField(commitSha);
        shaField.setEditable(false);
        fieldsPanel.add(shaField, fldGbc);

        lblGbc.gridx = 0; lblGbc.gridy = 1;
        fieldsPanel.add(new JLabel("Notes Ref:"), lblGbc);
        fldGbc.gridx = 1; fldGbc.gridy = 1;
        refField = new JTextField(GitNotesService.DEFAULT_NOTES_REF);
        fieldsPanel.add(refField, fldGbc);

        mainPanel.add(fieldsPanel, BorderLayout.NORTH);

        JLabel noteLabel = new JLabel("Note content:");
        noteArea = new JTextArea(10, 40);
        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        if (existingNote != null) {
            noteArea.setText(existingNote);
        }
        JScrollPane noteScroll = new JScrollPane(noteArea);

        JPanel centerPanel = new JPanel(new BorderLayout(4, 4));
        centerPanel.add(noteLabel, BorderLayout.NORTH);
        centerPanel.add(noteScroll, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveBtn = new JButton(isEdit ? "Save" : "Add");
        saveBtn.addActionListener(e -> onSave());
        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        JButton deleteBtn = null;
        if (isEdit) {
            deleteBtn = new JButton("Delete Note");
            deleteBtn.setForeground(Color.RED);
            JButton finalDeleteBtn = deleteBtn;
            deleteBtn.addActionListener(e -> onDelete());
            buttonPanel.add(finalDeleteBtn);
            buttonPanel.add(Box.createHorizontalStrut(20));
        }
        buttonPanel.add(saveBtn);
        buttonPanel.add(cancelBtn);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(saveBtn);

        getContentPane().add(mainPanel);
    }

    private void onSave() {
        String content = noteArea.getText().trim();
        if (content.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Note content cannot be empty",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        confirmed = true;
        dispose();
    }

    private void onDelete() {
        int option = JOptionPane.showConfirmDialog(this,
                "Delete this note?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (option == JOptionPane.YES_OPTION) {
            deleteRequested = true;
            confirmed = true;
            dispose();
        }
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getNoteContent() {
        return noteArea.getText().trim();
    }

    public String getNotesRef() {
        String ref = refField.getText().trim();
        return ref.isEmpty() ? GitNotesService.DEFAULT_NOTES_REF : ref;
    }

    public boolean isDeleteRequested() {
        return deleteRequested;
    }
}
