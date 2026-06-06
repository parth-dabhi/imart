package com.imart.deliveryservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class TrackingController {

    @Value("${geoapify.api-key}")
    private String geoapifyApiKey;

    @GetMapping("/customer_tracking.html")
    public String customerTrackingPage(Model model) {
        model.addAttribute("geoapifyApiKey", geoapifyApiKey);
        return "customer_tracking";
    }
}
