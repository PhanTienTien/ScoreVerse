package com.scoreverse.media.application;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.stereotype.Component;
import ws.schild.jave.Encoder;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;

@Component
public class FfmpegAudioProcessor {

    public double readDurationSeconds(Path inputPath) throws IOException {
        try {
            MultimediaObject source = new MultimediaObject(inputPath.toFile());
            return source.getInfo().getDuration() / 1000.0;
        } catch (EncoderException e) {
            throw new IOException("Failed to read audio duration: " + e.getMessage(), e);
        }
    }

    // Trims audio to durationSeconds, re-encodes to MP3 192kbps.
    public byte[] trimToSeconds(Path inputPath, double durationSeconds) throws IOException {
        Path outputPath = Files.createTempFile("sv-audio-trim-", ".mp3");
        try {
            AudioAttributes audio = new AudioAttributes();
            audio.setCodec("libmp3lame");
            audio.setBitRate(192000);
            audio.setSamplingRate(44100);
            audio.setChannels(2);

            EncodingAttributes attrs = new EncodingAttributes();
            attrs.setOutputFormat("mp3");
            attrs.setDuration((float) durationSeconds);
            attrs.setAudioAttributes(audio);

            new Encoder().encode(new MultimediaObject(inputPath.toFile()), outputPath.toFile(), attrs);
            return Files.readAllBytes(outputPath);
        } catch (EncoderException e) {
            throw new IOException("Failed to trim audio: " + e.getMessage(), e);
        } finally {
            Files.deleteIfExists(outputPath);
        }
    }
}
