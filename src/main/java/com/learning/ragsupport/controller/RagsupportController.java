package com.learning.ragsupport.controller;

import com.learning.ragsupport.services.RagsupportService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;


@RestController
@RequestMapping("/api")
public class RagsupportController {

    private RagsupportService ragsupportService;
    public RagsupportController(RagsupportService ragsupportService) {
        this.ragsupportService = ragsupportService;
    }

    @GetMapping("/chatbot")
    public String getQueryResponse(@RequestParam String query) {
        return ragsupportService.queryResponse(query);
    }
    @PostMapping("upload/pdf")
    public String uploadPdf(@RequestBody MultipartFile file) {
        String response;
        try {
             response = ragsupportService.uploadPdf(file);
        } catch (IOException ioe) {
            System.out.println("Uploading File Issues : ");
            response = "IOException raised during process.....";
        }
        return response;
    }
}
