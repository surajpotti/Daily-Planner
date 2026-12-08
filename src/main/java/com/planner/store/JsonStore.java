package com.planner.store;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/** Reads and writes whole JSON files. Writes go to a temp file first so a crash cannot corrupt data. */
public class JsonStore {

    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    private final Path dir;

    public JsonStore(Path dir) {
        this.dir = dir;
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create " + dir, e);
        }
    }

    public synchronized <T> T read(String file, TypeReference<T> type, Supplier<T> empty) {
        Path p = dir.resolve(file);
        try {
            if (!Files.exists(p) || Files.size(p) == 0) return empty.get();
            return mapper.readValue(p.toFile(), type);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + p, e);
        }
    }

    public synchronized void write(String file, Object data) {
        Path p = dir.resolve(file);
        Path tmp = dir.resolve(file + ".tmp");
        try {
            mapper.writeValue(tmp.toFile(), data);
            Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + p, e);
        }
    }
}
