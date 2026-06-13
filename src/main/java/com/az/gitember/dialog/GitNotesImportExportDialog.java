package com.az.gitember.dialog;

import com.az.gitember.data.GitNote;
import com.az.gitember.service.Context;
import com.az.gitember.service.GitNotesService;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

public class GitNotesImportExportDialog extends JDialog {

    public GitNotesImportExportDialog(Frame parent) {
        super(parent, "Git Notes Import / Export", ModalityType.DOCUMENT_MODAL);
        setMinimumSize(new Dimension(450, 300));
        setSize(450, 300);
        setLocationRelativeTo(parent);

        JPanel mainPanel = new JPanel(new BorderLayout(8, 8));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel titleLabel = new JLabel("Import and export Git Notes");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.weightx = 1.0;

        JButton exportJsonBtn = new JButton("Export Notes to JSON");
        exportJsonBtn.setToolTipText("Export all notes to a JSON file");
        exportJsonBtn.addActionListener(e -> exportNotes("JSON"));

        JButton exportCsvBtn = new JButton("Export Notes to CSV");
        exportCsvBtn.setToolTipText("Export all notes to a CSV file");
        exportCsvBtn.addActionListener(e -> exportNotes("CSV"));

        JButton importJsonBtn = new JButton("Import Notes from JSON");
        importJsonBtn.setToolTipText("Import notes from a JSON file");
        importJsonBtn.addActionListener(e -> importNotes("JSON"));

        JButton importCsvBtn = new JButton("Import Notes from CSV");
        importCsvBtn.setToolTipText("Import notes from a CSV file");
        importCsvBtn.addActionListener(e -> importNotes("CSV"));

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        JLabel exportLabel = new JLabel("Export");
        exportLabel.setFont(exportLabel.getFont().deriveFont(Font.BOLD));
        centerPanel.add(exportLabel, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1;
        centerPanel.add(exportJsonBtn, gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        centerPanel.add(exportCsvBtn, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        JLabel importLabel = new JLabel("Import");
        importLabel.setFont(importLabel.getFont().deriveFont(Font.BOLD));
        centerPanel.add(importLabel, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 1;
        centerPanel.add(importJsonBtn, gbc);
        gbc.gridx = 1; gbc.gridy = 3;
        centerPanel.add(importCsvBtn, gbc);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dispose());
        buttonPanel.add(closeBtn);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        getContentPane().add(mainPanel);
    }

    private void exportNotes(String format) {
        JFileChooser chooser = new JFileChooser();
        if ("JSON".equals(format)) {
            chooser.setDialogTitle("Export Notes to JSON");
            chooser.setFileFilter(new FileNameExtensionFilter("JSON files (*.json)", "json"));
            chooser.setSelectedFile(new File("git-notes.json"));
        } else {
            chooser.setDialogTitle("Export Notes to CSV");
            chooser.setFileFilter(new FileNameExtensionFilter("CSV files (*.csv)", "csv"));
            chooser.setSelectedFile(new File("git-notes.csv"));
        }

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        Path filePath = chooser.getSelectedFile().toPath();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                GitNotesService service = new GitNotesService(
                        Context.getGitRepoService().getRepository());
                List<GitNote> notes = service.listNotes();
                if ("JSON".equals(format)) {
                    service.exportToJsonFile(notes, filePath);
                } else {
                    service.exportToCsvFile(notes, filePath);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(GitNotesImportExportDialog.this,
                            "Notes exported successfully to:\n" + filePath,
                            "Export Complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(GitNotesImportExportDialog.this,
                            "Export failed: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void importNotes(String format) {
        JFileChooser chooser = new JFileChooser();
        if ("JSON".equals(format)) {
            chooser.setDialogTitle("Import Notes from JSON");
            chooser.setFileFilter(new FileNameExtensionFilter("JSON files (*.json)", "json"));
        } else {
            chooser.setDialogTitle("Import Notes from CSV");
            chooser.setFileFilter(new FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        }

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        Path filePath = chooser.getSelectedFile().toPath();
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                GitNotesService service = new GitNotesService(
                        Context.getGitRepoService().getRepository());
                List<GitNote> notes;
                if ("JSON".equals(format)) {
                    notes = service.importFromJson(filePath);
                } else {
                    notes = service.importFromCsv(filePath);
                }
                int before = service.listNotes().size();
                service.importNotes(notes);
                int after = service.listNotes().size();
                return after - before;
            }

            @Override
            protected void done() {
                try {
                    int imported = get();
                    JOptionPane.showMessageDialog(GitNotesImportExportDialog.this,
                            imported + " note(s) imported successfully.",
                            "Import Complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(GitNotesImportExportDialog.this,
                            "Import failed: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
