package com.ma.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * FileManagerUtil provides file management utilities for test automation.
 * <p>
 * <b>What it does:</b>
 * <ul>
 *   <li>Loads image files from specified directories.</li>
 *   <li>Supports filtering by count and file type.</li>
 *   <li>Thread-safe for parallel test execution.</li>
 *   <li>Logs file operations via SLF4J.</li>
 * </ul>
 * <b>Thread Safety:</b>
 * All methods use only local variables and are thread-safe for parallel execution.
 * Each thread gets its own File objects and List instances.
 * <p>
 * <b>When to use:</b> Call loadImagesByCount() when you need to load test images for upload scenarios.
 * <b>Example:</b>
 * <pre>
 *   List<File> images = FileManagerUtil.loadImagesByCount("src/test/resources/test-data/images", 3);
 *   // Returns: up to 3 image files from the specified folder
 * </pre>
 */
public class FileManagerUtil {
    private static final Logger logger = LoggerFactory.getLogger(FileManagerUtil.class);

    private FileManagerUtil() {
        // Utility class
    }

    /**
     * <b>Thread Safety:</b> This method is thread-safe. Each thread gets its own:
     * <ul>
     *   <li>Local variables (images list, folder object, files array)</li>
     *   <li>Independent File objects from the filesystem</li>
     *   <li>Separate return List instance</li>
     * </ul>
     * File system read operations are inherently thread-safe on modern OS.
     */
    public static List<File> loadImagesByCount(String folderPath, int count) {
        // Input validation
        if (folderPath == null || folderPath.isBlank() ||count < 0) {
            throw new IllegalArgumentException("Folder path or count cannot be null or blank");
        }
        // Local variables - each thread gets its own copy (thread-safe)
        List<File> images = new ArrayList<>();
        File imageFolder = new File(folderPath);

        // Check imageFolder validity
        if (!imageFolder.exists() || !imageFolder.isDirectory() || imageFolder.listFiles() == null) {
            logger.warn("[Thread-{}] Folder does not exist: {}",
                    Thread.currentThread().getId(), folderPath);
            throw new RuntimeException("Invalid folder path: " + folderPath);
        }

        // Read files from directory - file system read is thread-safe
        File[] files = imageFolder.listFiles();

        // Filter image files up to count
        for (File file : files) {
            if (images.size() -1 == count) {
                break;
            }

            String name = file.getName().toLowerCase();
            if (isImageFile(name)) {
                images.add(file);
                logger.debug("[Thread-{}] Loaded image: {}", 
                        Thread.currentThread().getId(), file.getName());
            }
        }

        logger.info("[Thread-{}] Successfully loaded {} image(s) from: {}", 
                Thread.currentThread().getId(), images.size(), folderPath);

        // Return unmodifiable list to prevent accidental modification
        return List.copyOf(images);
    }

    /**
     * Checks if a filename has an image file extension.
     * Thread-safe - uses only method parameters.
     *
     * @param fileName Lowercase filename to check
     * @return true if filename ends with a supported image extension
     */
    private static boolean isImageFile(String fileName) {
        return fileName.endsWith(".jpg") ||
               fileName.endsWith(".jpeg") ||
               fileName.endsWith(".png") ||
               fileName.endsWith(".gif") ||
               fileName.endsWith(".bmp") ||
               fileName.endsWith(".webp");
    }






}

