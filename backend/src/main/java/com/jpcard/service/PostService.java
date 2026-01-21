package com.jpcard.service;

import com.jpcard.domain.post.Post;
import com.jpcard.domain.post.PostAttachment;
import com.jpcard.repository.PostAttachmentRepository;
import com.jpcard.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final PostAttachmentRepository postAttachmentRepository;

    @Transactional(readOnly = true)
    public List<Post> search(String keyword) {
        return postRepository.search(keyword);
    }

    @Transactional(readOnly = true)
    public List<Post> findNotices() {
        return postRepository.findByIsNoticeTrueOrderByIdDesc();
    }

    @Transactional(readOnly = true)
    public List<Post> findAll() {
        return postRepository.findAll();
    }

    @Transactional
    public Post create(String title, String content, boolean isNotice, String authorName, String ipAddress, List<MultipartFile> files, boolean isManager) {
        Post post = new Post();
        post.setTitle(title);
        post.setContent(content);

        // Only managers can create notices
        if (isNotice && !isManager) {
            isNotice = false;
        }
        post.setNotice(isNotice);

        post.setAuthorName(authorName);
        post.setIpAddress(ipAddress);
        Post savedPost = postRepository.save(post);

        if (files != null && !files.isEmpty()) {
            for (MultipartFile file : files) {
                if (file.isEmpty()) continue;
                try {
                    String originalFilename = file.getOriginalFilename();
                    validateFileExtension(originalFilename);

                    String storeFilename = createStoreFilename(originalFilename);
                    String fullPath = getFullPath(storeFilename);

                    file.transferTo(new File(fullPath).getAbsoluteFile());

                    PostAttachment attachment = new PostAttachment();
                    attachment.setPost(savedPost);
                    attachment.setOriginalFilename(originalFilename);
                    attachment.setStoreFilename(storeFilename);
                    postAttachmentRepository.save(attachment);

                    savedPost.getAttachments().add(attachment);
                } catch (IOException e) {
                    throw new RuntimeException("Failed to store file", e);
                }
            }
        }
        return savedPost;
    }

    private String createStoreFilename(String originalFilename) {
        String ext = extractExt(originalFilename);
        String uuid = UUID.randomUUID().toString();
        return uuid + "." + ext;
    }

    private String extractExt(String originalFilename) {
        int pos = originalFilename.lastIndexOf(".");
        return (pos == -1) ? "" : originalFilename.substring(pos + 1);
    }

    private void validateFileExtension(String originalFilename) {
        String ext = extractExt(originalFilename).toLowerCase();
        List<String> allowed = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");
        if (!allowed.contains(ext)) {
            throw new IllegalArgumentException("Invalid file type: " + ext);
        }
    }

    private String getFullPath(String filename) {
        String uploadDir = "uploads/";
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return uploadDir + filename;
    }

    @Transactional(readOnly = true)
    public Post findById(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new com.jpcard.util.ResourceNotFoundException("Post not found with id: " + id));
    }

    @Transactional
    public Post update(Long id, String title, String content, boolean isNotice, boolean isManager) {
        Post post = findById(id);
        post.setTitle(title);
        post.setContent(content);

        // Only managers can set notice
        if (isNotice && !isManager) {
            // If it was already a notice, and a non-manager edits it, should it stay a notice?
            // Usually, only managers should be touching notices.
            // If a regular user edits their own post (if allowed), they shouldn't be able to make it a notice.
            // If it was ALREADY a notice, can they keep it a notice?
            // The requirement says "Any anonymous user can create ... Notices".
            // Let's enforce: if !isManager, isNotice becomes false (or stays false).
            // But if it was already true?
            // Ideally, regular users shouldn't be able to edit notices at all if they aren't theirs.
            // Assuming post ownership logic exists or anyone can edit anonymous posts?
            // For now, let's enforce: !isManager -> isNotice = false.
            // This is safer.
            isNotice = false;
        }
        post.setNotice(isNotice);
        return post;
    }

    @Transactional
    public void delete(Long id) {
        postRepository.deleteById(id);
    }

    @Transactional
    public Post likePost(Long id) {
        Post post = findById(id);
        post.setLikeCount(post.getLikeCount() + 1);
        return post;
    }
}
