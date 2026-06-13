package com.az.gitember.data;

public class GitNote {

    private String commitSha;
    private String noteContent;
    private String notesRef;

    public GitNote() {
    }

    public GitNote(String commitSha, String noteContent) {
        this.commitSha = commitSha;
        this.noteContent = noteContent;
        this.notesRef = "refs/notes/commits";
    }

    public GitNote(String commitSha, String noteContent, String notesRef) {
        this.commitSha = commitSha;
        this.noteContent = noteContent;
        this.notesRef = notesRef;
    }

    public String getCommitSha() {
        return commitSha;
    }

    public void setCommitSha(String commitSha) {
        this.commitSha = commitSha;
    }

    public String getNoteContent() {
        return noteContent;
    }

    public void setNoteContent(String noteContent) {
        this.noteContent = noteContent;
    }

    public String getNotesRef() {
        return notesRef;
    }

    public void setNotesRef(String notesRef) {
        this.notesRef = notesRef;
    }

    public String getShortSha() {
        return commitSha != null && commitSha.length() >= 7
                ? commitSha.substring(0, 7) : commitSha;
    }

    @Override
    public String toString() {
        return getShortSha() + ": " + (noteContent != null ? noteContent : "");
    }
}
