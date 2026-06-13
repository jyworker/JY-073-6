package com.az.gitember.dialog;

import com.az.gitember.data.GitNote;
import com.az.gitember.service.Context;
import com.az.gitember.service.GitNotesService;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class GitNotesSearchDialog extends JDialog {

    private static final String[] COLUMNS = {"Commit SHA", "Note Content"};
    private final JTextField searchField;
    private final NotesTableModel tableModel;
    private final JTable resultsTable;
    private GitNote selectedNote;

    public GitNotesSearchDialog(Frame parent) {
        super(parent, "Search Git Notes", ModalityType.DOCUMENT_MODAL);
        setMinimumSize(new Dimension(700, 500));
        setSize(700, 500);
        setLocationRelativeTo(parent);

        JPanel topPanel = new JPanel(new BorderLayout(8, 4));
        topPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        topPanel.add(new JLabel("Search term:"), BorderLayout.WEST);
        searchField = new JTextField(30);
        topPanel.add(searchField, BorderLayout.CENTER);
        JButton searchBtn = new JButton("Search");
        searchBtn.addActionListener(e -> performSearch());
        topPanel.add(searchBtn, BorderLayout.EAST);

        searchField.addActionListener(e -> performSearch());

        tableModel = new NotesTableModel();
        resultsTable = new JTable(tableModel);
        resultsTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        resultsTable.getColumnModel().getColumn(0).setMaxWidth(160);
        resultsTable.getColumnModel().getColumn(1).setPreferredWidth(520);
        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        resultsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = resultsTable.getSelectedRow();
                selectedNote = row >= 0 ? tableModel.getNoteAt(row) : null;
            }
        });

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 8, 4, 8));
        centerPanel.add(new JScrollPane(resultsTable), BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton viewBtn = new JButton("View/Edit Note");
        viewBtn.addActionListener(e -> onViewNote());
        JButton goToBtn = new JButton("Go to Commit");
        goToBtn.addActionListener(e -> onGoToCommit());
        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dispose());
        buttonPanel.add(viewBtn);
        buttonPanel.add(goToBtn);
        buttonPanel.add(closeBtn);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(topPanel, BorderLayout.NORTH);
        getContentPane().add(centerPanel, BorderLayout.CENTER);
        getContentPane().add(buttonPanel, BorderLayout.SOUTH);
    }

    private void performSearch() {
        String term = searchField.getText().trim();
        new SwingWorker<List<GitNote>, Void>() {
            @Override
            protected List<GitNote> doInBackground() throws Exception {
                GitNotesService service = new GitNotesService(
                        Context.getGitRepoService().getRepository());
                return service.searchNotes(term);
            }

            @Override
            protected void done() {
                try {
                    List<GitNote> results = get();
                    tableModel.setData(results);
                    if (results.isEmpty()) {
                        JOptionPane.showMessageDialog(GitNotesSearchDialog.this,
                                "No notes found matching \"" + term + "\"",
                                "Search Results", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(GitNotesSearchDialog.this,
                            "Search failed: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void onViewNote() {
        if (selectedNote == null) return;
        GitNotesDialog dlg = new GitNotesDialog(
                (Frame) getOwner(), selectedNote.getCommitSha(),
                selectedNote.getNoteContent());
        dlg.setVisible(true);
        if (dlg.isConfirmed()) {
            try {
                GitNotesService service = new GitNotesService(
                        Context.getGitRepoService().getRepository());
                service.editNote(selectedNote.getCommitSha(),
                        dlg.getNoteContent(), dlg.getNotesRef());
                performSearch();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this,
                        "Failed to update note: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void onGoToCommit() {
        if (selectedNote == null) return;
        Context.navigateToHistory(selectedNote.getCommitSha());
        dispose();
    }

    public void doSearchOnOpen() {
        SwingUtilities.invokeLater(this::performSearch);
    }

    static class NotesTableModel extends AbstractTableModel {
        private List<GitNote> notes = new ArrayList<>();

        public void setData(List<GitNote> data) {
            this.notes = data != null ? data : new ArrayList<>();
            fireTableDataChanged();
        }

        public GitNote getNoteAt(int row) {
            return row >= 0 && row < notes.size() ? notes.get(row) : null;
        }

        @Override
        public int getRowCount() {
            return notes.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            GitNote note = notes.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> note.getShortSha();
                case 1 -> {
                    String content = note.getNoteContent();
                    if (content != null && content.length() > 200) {
                        yield content.substring(0, 200) + "...";
                    }
                    yield content != null ? content : "";
                }
                default -> "";
            };
        }
    }
}
