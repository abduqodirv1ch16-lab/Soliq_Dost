package uz.pdp.soliqDost.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Controller
public class HomeController {


    @GetMapping({"/", "/home"})
    public String home(Model model) {
        model.addAttribute("appName", "Soliq Do'st");
        model.addAttribute("status", "Spring MVC + Thymeleaf ishga tushdi");
        return "index";
    }
}