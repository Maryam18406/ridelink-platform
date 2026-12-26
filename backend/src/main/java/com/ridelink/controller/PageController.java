package com.ridelink.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

// Serves the HTML pages. The data itself comes from the /api endpoints.
@Controller
public class PageController {

    @GetMapping("/")
    public String dashboard() {
        return "dashboard";
    }

    @GetMapping("/riders")
    public String riders(Model model) {
        return records(model, "riders", "Riders");
    }

    @GetMapping("/drivers")
    public String drivers(Model model) {
        return records(model, "drivers", "Drivers");
    }

    @GetMapping("/vehicles")
    public String vehicles(Model model) {
        return records(model, "vehicles", "Vehicles");
    }

    @GetMapping("/trips")
    public String trips(Model model) {
        return records(model, "trips", "Trips");
    }

    @GetMapping("/payments")
    public String payments(Model model) {
        return records(model, "payments", "Payments");
    }

    @GetMapping("/ratings")
    public String ratings(Model model) {
        return records(model, "ratings", "Ratings");
    }

    @GetMapping("/assistant")
    public String assistant() {
        return "assistant";
    }

    // All six management pages share the records.html template.
    private String records(Model model, String module, String title) {
        model.addAttribute("module", module);
        model.addAttribute("title", title);
        return "records";
    }
}
