package com.nallani.teluguheros.rest;

import com.nallani.teluguheros.model.AAFilmography;
import com.nallani.teluguheros.model.UpdateInfo;
import com.nallani.teluguheros.model.UserRequest;
import com.nallani.teluguheros.repository.AAFilmRepository;
import com.nallani.teluguheros.repository.MaheshFilmRepository;
import com.nallani.teluguheros.repository.NTRFilmRepository;
import com.nallani.teluguheros.service.FilmographyImporter;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class FilmographyRest {
    private final FilmographyImporter importer;
    private final AAFilmRepository aa;
    private final NTRFilmRepository ntr;
    private final MaheshFilmRepository mahesh;

    public FilmographyRest(FilmographyImporter importer, AAFilmRepository aa,
                           NTRFilmRepository ntr, MaheshFilmRepository mahesh) {
        this.importer = importer;
        this.aa = aa;
        this.ntr = ntr;
        this.mahesh = mahesh;
    }

    @PostMapping("/save")
    public void saveDataToDB(@RequestBody UserRequest request) throws IOException {
        importer.importFile(request.getFilePath(), request.getHero());
    }

    @DeleteMapping("/aadelete")
    public void deleteAaData() {
        aa.deleteAllInBatch();
    }

    @DeleteMapping("/ntrdelete")
    public void deleteNtrData() {
        ntr.deleteAllInBatch();
    }

    @DeleteMapping("/maheshdelete")
    public void deleteMaheshData() {
        mahesh.deleteAllInBatch();
    }

    @Transactional
    @PostMapping("/aaupdate")
    public void updateDb(@RequestBody UpdateInfo request) {
        if (request.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing film id");
        }
        AAFilmography film = aa.findById(request.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown film"));
        film.setCritic(request.getCritic());
    }

    @GetMapping("/health")
    public String healthCheck() {
        return "OK";
    }
}
