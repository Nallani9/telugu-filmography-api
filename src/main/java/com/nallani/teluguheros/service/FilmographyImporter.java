package com.nallani.teluguheros.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nallani.teluguheros.model.*;
import jakarta.persistence.EntityManager;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FilmographyImporter {
    private final Path directory;
    private final EntityManager entities;
    private final ObjectMapper mapper;

    public FilmographyImporter(@Value("${filmography.import-dir}") Path directory,
                               EntityManager entities, ObjectMapper mapper) {
        this.directory = directory.toAbsolutePath().normalize();
        this.entities = entities;
        this.mapper = mapper;
    }

    @Transactional(rollbackFor = IOException.class)
    public void importFile(String path, String hero) throws IOException {
        Supplier<Filmography> factory = switch (hero == null ? "" : hero.toLowerCase(Locale.ROOT)) {
            case "alluarjun" -> AAFilmography::new;
            case "jrntr" -> NTRFilmography::new;
            case "mahesh" -> MaheshFilmography::new;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown hero");
        };
        Path source = inputFile(path);
        String name = source.getFileName().toString();
        Path destination = source.resolveSibling(name.substring(0, name.length() - 4) + "Object.txt");
        Path temp = Files.createTempFile(directory, ".filmography-", ".tmp");
        try {
            try (BufferedReader reader = Files.newBufferedReader(source);
                 BufferedWriter writer = Files.newBufferedWriter(temp)) {
                int rows = 0;
                for (String line; (line = reader.readLine()) != null; ) {
                    if (line.isBlank()) {
                        continue;
                    }
                    Info info = parse(line);
                    Filmography film = factory.get();
                    film.setMovieName(info.getMovieName());
                    film.setReleasedYear(info.getYear());
                    film.setRoleName(info.getActorRoleName());
                    entities.persist(film);
                    writer.write(mapper.writeValueAsString(info));
                    writer.newLine();
                    if (++rows % 250 == 0) {
                        entities.flush();
                        entities.clear();
                    }
                }
                if (rows == 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty filmography");
                }
            }
            entities.flush();
            Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private Path inputFile(String path) {
        if (path == null || !path.toLowerCase(Locale.ROOT).endsWith(".txt")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected a text file");
        }
        try {
            Path file = directory.resolve(path).normalize();
            if (!directory.equals(file.getParent()) || Files.isSymbolicLink(file)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid import path");
            }
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Input file not found");
            }
            return file;
        } catch (InvalidPathException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid import path", ex);
        }
    }

    private static Info parse(String line) {
        String[] parts = line.toUpperCase(Locale.ROOT).split("\t", 4);
        if (parts.length < 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected year and movie name");
        }
        Info info = new Info();
        info.setYear(parts[0]);
        info.setMovieName(parts[1]);
        if (parts.length > 2 && !parts[2].isBlank()) {
            info.setActorRoleName(parts[2]);
        }
        return info;
    }
}
