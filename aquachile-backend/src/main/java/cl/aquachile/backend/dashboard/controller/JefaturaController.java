package cl.aquachile.backend.dashboard.controller;
import cl.aquachile.backend.dashboard.service.JefaturaService;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="bearerAuth")
@RestController
@RequestMapping("/api/dashboard/jefatura")
public class JefaturaController {
    private final JefaturaService service;
    public JefaturaController(JefaturaService service){this.service=service;}
    @GetMapping public JefaturaService.Resumen consultar(){return service.consultar();}
}
