package com.az.gitember.service;

import com.az.gitember.data.GitNote;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GitNotesService {

    private static final Logger log = Logger.getLogger(GitNotesService.class.getName());
    public static final String DEFAULT_NOTES_REF = "refs/notes/commits";

    private final Repository repository;

    public GitNotesService(Repository repository) {
        this.repository = repository;
    }

    public void addNote(String commitSha, String message) throws IOException {
        addNote(commitSha, message, DEFAULT_NOTES_REF);
    }

    public void addNote(String commitSha, String message, String notesRef) throws IOException {
        try (Git git = new Git(repository);
             RevWalk revWalk = new RevWalk(repository)) {
            ObjectId objectId = repository.resolve(commitSha);
            if (objectId == null) {
                throw new IOException("Cannot resolve commit: " + commitSha);
            }
            RevCommit revCommit = revWalk.parseCommit(objectId);
            git.notesAdd()
                    .setObjectId(revCommit)
                    .setMessage(message)
                    .setNotesRef(notesRef)
                    .call();
            log.log(Level.FINE, "Added note to commit {0}", commitSha);
        } catch (GitAPIException e) {
            throw new IOException("Cannot add note to " + commitSha, e);
        }
    }

    public void editNote(String commitSha, String newMessage) throws IOException {
        editNote(commitSha, newMessage, DEFAULT_NOTES_REF);
    }

    public void editNote(String commitSha, String newMessage, String notesRef) throws IOException {
        removeNote(commitSha, notesRef);
        addNote(commitSha, newMessage, notesRef);
    }

    public void removeNote(String commitSha) throws IOException {
        removeNote(commitSha, DEFAULT_NOTES_REF);
    }

    public void removeNote(String commitSha, String notesRef) throws IOException {
        try (Git git = new Git(repository);
             RevWalk revWalk = new RevWalk(repository)) {
            ObjectId objectId = repository.resolve(commitSha);
            if (objectId == null) {
                throw new IOException("Cannot resolve commit: " + commitSha);
            }
            RevCommit revCommit = revWalk.parseCommit(objectId);
            git.notesRemove()
                    .setObjectId(revCommit)
                    .setNotesRef(notesRef)
                    .call();
            log.log(Level.FINE, "Removed note from commit {0}", commitSha);
        } catch (GitAPIException e) {
            throw new IOException("Cannot remove note from " + commitSha, e);
        }
    }

    public String getNote(String commitSha) throws IOException {
        return getNote(commitSha, DEFAULT_NOTES_REF);
    }

    public String getNote(String commitSha, String notesRef) throws IOException {
        try (Git git = new Git(repository);
             RevWalk revWalk = new RevWalk(repository)) {
            ObjectId objectId = repository.resolve(commitSha);
            if (objectId == null) {
                throw new IOException("Cannot resolve commit: " + commitSha);
            }
            RevCommit revCommit = revWalk.parseCommit(objectId);
            org.eclipse.jgit.notes.Note note = git.notesShow()
                    .setObjectId(revCommit)
                    .setNotesRef(notesRef)
                    .call();
            if (note == null) {
                return null;
            }
            return readNoteContent(note);
        } catch (GitAPIException e) {
            throw new IOException("Cannot read note for " + commitSha, e);
        }
    }

    public boolean hasNote(String commitSha) {
        try {
            return getNote(commitSha) != null;
        } catch (IOException e) {
            return false;
        }
    }

    public Set<String> listCommitShasWithNotes() {
        return listCommitShasWithNotes(DEFAULT_NOTES_REF);
    }

    public Set<String> listCommitShasWithNotes(String notesRef) {
        Set<String> result = new HashSet<>();
        try (Git git = new Git(repository);
             RevWalk revWalk = new RevWalk(repository);
             ObjectReader reader = repository.newObjectReader()) {
            ObjectId notesRefId = repository.resolve(notesRef);
            if (notesRefId == null) {
                return result;
            }
            RevCommit notesCommit = revWalk.parseCommit(notesRefId);
            org.eclipse.jgit.notes.NoteMap noteMap = org.eclipse.jgit.notes.NoteMap.read(reader, notesCommit);
            if (noteMap == null) {
                return result;
            }
            for (RevCommit commit : git.log().setMaxCount(500).call()) {
                if (noteMap.getNote(commit) != null) {
                    result.add(commit.getName());
                }
            }
        } catch (Exception e) {
            log.log(Level.FINE, "Cannot list commit SHAs with notes", e);
        }
        return result;
    }

    public List<GitNote> listNotes() throws IOException {
        return listNotes(DEFAULT_NOTES_REF);
    }

    public List<GitNote> listNotes(String notesRef) throws IOException {
        List<GitNote> result = new ArrayList<>();
        try (Git git = new Git(repository);
             RevWalk revWalk = new RevWalk(repository);
             ObjectReader reader = repository.newObjectReader()) {
            ObjectId notesRefId = repository.resolve(notesRef);
            if (notesRefId == null) {
                return result;
            }
            RevCommit notesCommit = revWalk.parseCommit(notesRefId);
            org.eclipse.jgit.notes.NoteMap noteMap = org.eclipse.jgit.notes.NoteMap.read(reader, notesCommit);
            if (noteMap == null) {
                return result;
            }
            for (RevCommit commit : git.log().setMaxCount(500).call()) {
                org.eclipse.jgit.notes.Note note = noteMap.getNote(commit);
                if (note != null) {
                    String content = readNoteContent(note);
                    result.add(new GitNote(commit.getName(), content, notesRef));
                }
            }
        } catch (GitAPIException e) {
            throw new IOException("Cannot list notes", e);
        }
        return result;
    }

    public List<GitNote> searchNotes(String searchTerm) throws IOException {
        if (searchTerm == null || searchTerm.isBlank()) {
            return listNotes();
        }
        String term = searchTerm.toLowerCase();
        List<GitNote> allNotes = listNotes();
        List<GitNote> result = new ArrayList<>();
        for (GitNote note : allNotes) {
            if (note.getNoteContent() != null
                    && note.getNoteContent().toLowerCase().contains(term)) {
                result.add(note);
            }
        }
        return result;
    }

    public String exportToJson(List<GitNote> notes) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        return mapper.writeValueAsString(notes);
    }

    public void exportToJsonFile(List<GitNote> notes, Path filePath) throws IOException {
        String json = exportToJson(notes);
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            writer.write(json);
        }
    }

    public String exportToCsv(List<GitNote> notes) {
        StringBuilder sb = new StringBuilder();
        sb.append("commit_sha,note_content\n");
        for (GitNote note : notes) {
            sb.append(escapeCsv(note.getCommitSha()));
            sb.append(",");
            sb.append(escapeCsv(note.getNoteContent()));
            sb.append("\n");
        }
        return sb.toString();
    }

    public void exportToCsvFile(List<GitNote> notes, Path filePath) throws IOException {
        String csv = exportToCsv(notes);
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            writer.write(csv);
        }
    }

    public List<GitNote> importFromJson(Path filePath) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(filePath.toFile(),
                mapper.getTypeFactory().constructCollectionType(List.class, GitNote.class));
    }

    public List<GitNote> importFromCsv(Path filePath) throws IOException {
        List<GitNote> result = new ArrayList<>();
        List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
        if (lines.size() <= 1) {
            return result;
        }
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            int commaIdx = line.indexOf(',');
            if (commaIdx < 0) continue;
            String sha = unescapeCsv(line.substring(0, commaIdx));
            String content = unescapeCsv(line.substring(commaIdx + 1));
            result.add(new GitNote(sha, content));
        }
        return result;
    }

    public void importNotes(List<GitNote> notes) throws IOException {
        for (GitNote note : notes) {
            String existing = getNote(note.getCommitSha());
            if (existing == null) {
                addNote(note.getCommitSha(),
                        note.getNoteContent(),
                        note.getNotesRef() != null ? note.getNotesRef() : DEFAULT_NOTES_REF);
            }
        }
    }

    private String readNoteContent(org.eclipse.jgit.notes.Note note) throws IOException {
        ObjectId dataId = note.getData();
        if (dataId == null) return "";
        org.eclipse.jgit.lib.ObjectLoader loader = repository.open(dataId);
        byte[] bytes = loader.getBytes();
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String unescapeCsv(String value) {
        if (value == null) return "";
        value = value.trim();
        if (value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
            value = value.replace("\"\"", "\"");
        }
        return value;
    }
}
