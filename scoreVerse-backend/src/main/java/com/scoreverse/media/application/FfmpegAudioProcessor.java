package com.scoreverse.media.application;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

@Component
public class FfmpegAudioProcessor {

    public double readDurationSeconds(Path inputPath) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(
                "ffprobe", "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=noprint_wrappers=1:nokey=1",
                inputPath.toAbsolutePath().toString()
        );
        pb.redirectErrorStream(true);
        Process process = pb.start();
        String output = new String(process.getInputStream().readAllBytes()).trim();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IOException("ffprobe failed (exit " + exitCode + "): " + output);
        }
        return Double.parseDouble(output);
    }

    // Trims audio to durationSeconds using the same codec (no re-encoding).
    public byte[] trimToSeconds(Path inputPath, double durationSeconds) throws IOException, InterruptedException {
        String ext = extractExtension(inputPath.getFileName().toString());
        Path outputPath = Files.createTempFile("sv-audio-trim-", ext);
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "ffmpeg",
                    "-i", inputPath.toAbsolutePath().toString(),
                    "-t", String.format("%.3f", durationSeconds),
                    "-acodec", "copy",
                    "-y",
                    outputPath.toAbsolutePath().toString()
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            process.getInputStream().readAllBytes();
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IOException("ffmpeg trim failed with exit code " + exitCode);
            }
            return Files.readAllBytes(outputPath);
        } finally {
            Files.deleteIfExists(outputPath);
        }
    }

    private static String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot) : ".mp3";
    }
}
