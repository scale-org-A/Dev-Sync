package com.devsync.git;

import com.devsync.exception.GitOperationException;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevSort;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.revwalk.filter.RevFilter;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.treewalk.AbstractTreeIterator;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.treewalk.filter.TreeFilter;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Low-level JGit client — raw Git operations.
 *
 * Design: thin shell around JGit API; no business logic here.
 * All methods throw GitOperationException (unchecked) to avoid leaking
 * JGit-specific exceptions into the service layer.
 */
@Component
@Slf4j
public class JGitClient {

    /**
     * Opens an existing clone or clones fresh if not present.
     * Performs a full fetch of all remote branches after opening.
     */
    public Repository openOrClone(String remoteUrl, String localPath) {
        File dir = new File(localPath);
        try {
            if (dir.exists() && new File(localPath, ".git").exists()) {
                log.debug("Repo exists at {}; fetching...", localPath);
                try (Git git = Git.open(dir)) {
                    git.fetch()
                            .setRemote("origin")
                            .setRefSpecs(new RefSpec("+refs/heads/*:refs/remotes/origin/*"))
                            .call();
                    return git.getRepository();
                }
            }
            log.info("Cloning {} → {}", remoteUrl, localPath);
            dir.mkdirs();
            Git git = Git.cloneRepository()
                    .setURI(remoteUrl)
                    .setDirectory(dir)
                    .setCloneAllBranches(true)
                    .call();
            return git.getRepository();
        } catch (GitAPIException | IOException e) {
            throw new GitOperationException("Git open/clone failed: " + e.getMessage(), e);
        }
    }

    /**
     * Returns up to maxCount commits from a branch, sorted by commit time
     * descending.
     */
    public List<CommitInfo> getCommitLog(Repository repo, String branch, int maxCount) {
        List<CommitInfo> commits = new ArrayList<>();
        try {
            ObjectId headId = repo.resolve("refs/remotes/origin/" + branch);
            if (headId == null) {
                log.warn("Branch {} not found", branch);
                return commits;
            }
            try (RevWalk walk = new RevWalk(repo)) {
                walk.markStart(walk.parseCommit(headId));
                walk.sort(RevSort.COMMIT_TIME_DESC);
                int count = 0;
                for (RevCommit commit : walk) {
                    if (count++ >= maxCount)
                        break;
                    commits.add(CommitInfo.builder()
                            .hash(commit.getId().getName())
                            .shortMessage(commit.getShortMessage())
                            .authorName(commit.getAuthorIdent().getName())
                            .authorEmail(commit.getAuthorIdent().getEmailAddress())
                            .committedAt(commit.getAuthorIdent().getWhenAsInstant())
                            .build());
                }
            }
        } catch (IOException e) {
            throw new GitOperationException("Failed to read commit log: " + e.getMessage(), e);
        }
        return commits;
    }

    /**
     * Returns file paths modified in sourceBranch relative to merge-base with
     * targetBranch.
     * Using ThreeWay merge-base detection avoids false positives from historical
     * commits.
     */
    public Set<String> getModifiedFiles(Repository repo, String sourceBranch, String targetBranch) {
        try {
            ObjectId sourceHead = repo.resolve("refs/remotes/origin/" + sourceBranch);
            ObjectId targetHead = repo.resolve("refs/remotes/origin/" + targetBranch);
            if (sourceHead == null || targetHead == null) {
                throw new GitOperationException("Cannot resolve branch refs: " + sourceBranch + " or " + targetBranch);
            }
            try (RevWalk walk = new RevWalk(repo)) {
                RevCommit srcCommit = walk.parseCommit(sourceHead);
                RevCommit tgtCommit = walk.parseCommit(targetHead);
                walk.setRevFilter(RevFilter.MERGE_BASE);
                walk.markStart(srcCommit);
                walk.markStart(tgtCommit);
                RevCommit mergeBase = walk.next();
                if (mergeBase == null) {
                    return getAllFilesInCommit(repo, srcCommit);
                }
                return getDiffedFiles(repo, mergeBase.getTree(), srcCommit.getTree());
            }
        } catch (IOException e) {
            throw new GitOperationException("Failed to get modified files: " + e.getMessage(), e);
        }
    }

    /** Returns all branches tracked in the remote */
    public List<String> listRemoteBranches(Repository repo) {
        List<String> branches = new ArrayList<>();
        try {
            for (Ref ref : repo.getRefDatabase().getRefsByPrefix("refs/remotes/origin/")) {
                String name = ref.getName().replace("refs/remotes/origin/", "");
                if (!name.equals("HEAD"))
                    branches.add(name);
            }
        } catch (IOException e) {
            throw new GitOperationException("Failed to list branches: " + e.getMessage(), e);
        }
        return branches;
    }

    private Set<String> getDiffedFiles(Repository repo, ObjectId baseTree, ObjectId headTree)
            throws IOException {
        Set<String> files = new LinkedHashSet<>();
        try (ObjectReader reader = repo.newObjectReader();
                TreeWalk tw = new TreeWalk(repo)) {
            tw.addTree(new CanonicalTreeParser(null, reader, baseTree));
            tw.addTree(new CanonicalTreeParser(null, reader, headTree));
            tw.setFilter(TreeFilter.ANY_DIFF);
            tw.setRecursive(true);
            while (tw.next())
                files.add(tw.getPathString());
        }
        return files;
    }

    private Set<String> getAllFilesInCommit(Repository repo, RevCommit commit) throws IOException {
        Set<String> files = new LinkedHashSet<>();
        try (TreeWalk tw = new TreeWalk(repo)) {
            tw.addTree(commit.getTree());
            tw.setRecursive(true);
            while (tw.next())
                files.add(tw.getPathString());
        }
        return files;
    }

    @Data
    @Builder
    public static class CommitInfo {
        private String hash;
        private String shortMessage;
        private String authorName;
        private String authorEmail;
        private Instant committedAt;
    }
}
