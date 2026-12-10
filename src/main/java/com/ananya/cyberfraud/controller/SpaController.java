package com.ananya.cyberfraud.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the React app for client-side routes like /alerts, so a page refresh doesn't 404. */
@Controller
public class SpaController {

    @GetMapping({"/", "/login", "/register", "/dashboard", "/transactions", "/pay", "/alerts", "/rules", "/blocklist", "/audit"})
    public String index() {
        return "forward:/index.html";
    }
}
