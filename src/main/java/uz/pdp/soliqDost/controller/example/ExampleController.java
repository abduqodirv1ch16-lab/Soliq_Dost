package uz.pdp.soliqDost.controller.example;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
@Controller
public class ExampleController {
    @GetMapping("/example")
    public String index(Model model) {
        model.addAttribute("pageTitle", "Namuna modul");
        model.addAttribute("message", "Skelet namuna moduli ishlayapti");
        return "example/index";
    }
}
