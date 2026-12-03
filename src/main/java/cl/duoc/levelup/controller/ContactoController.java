package cl.duoc.levelup.controller;

import cl.duoc.levelup.config.OpenApiConfig;
import cl.duoc.levelup.dto.ContactoDtos.MensajeRequest;
import cl.duoc.levelup.dto.ContactoDtos.MensajeResponse;
import cl.duoc.levelup.dto.ContactoDtos.MensajeSimple;
import cl.duoc.levelup.dto.ContactoDtos.NewsletterRequest;
import cl.duoc.levelup.dto.ContactoDtos.SuscripcionResponse;
import cl.duoc.levelup.security.Permisos;
import cl.duoc.levelup.service.ContactoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Formulario de contacto y newsletter: enviar es público, gestionar es del Administrador. */
@RestController
@RequestMapping("/api/v1")
public class ContactoController {

    private final ContactoService contacto;

    public ContactoController(ContactoService contacto) {
        this.contacto = contacto;
    }

    @PostMapping("/contacto")
    @Tag(name = "Contacto")
    @Operation(summary = "Enviar mensaje de contacto (público)")
    public ResponseEntity<MensajeResponse> enviar(@Valid @RequestBody MensajeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contacto.enviarMensaje(req));
    }

    @GetMapping("/contacto")
    @Tag(name = "Contacto")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Listar mensajes (Administrador)")
    public List<MensajeResponse> listar() {
        return contacto.listarMensajes();
    }

    @PatchMapping("/contacto/{id}/leido")
    @Tag(name = "Contacto")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Marcar mensaje como leído o no leído (Administrador)")
    public MensajeResponse marcarLeido(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean valor) {
        return contacto.marcarLeido(id, valor);
    }

    @DeleteMapping("/contacto/{id}")
    @Tag(name = "Contacto")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Eliminar mensaje (Administrador)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        contacto.eliminarMensaje(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/newsletter")
    @Tag(name = "Newsletter")
    @Operation(summary = "Suscribirse al newsletter (público)", description = "Si el correo ya estaba suscrito no se duplica.")
    public MensajeSimple suscribir(@Valid @RequestBody NewsletterRequest req) {
        return contacto.suscribir(req.correo());
    }

    @GetMapping("/newsletter")
    @Tag(name = "Newsletter")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Listar suscripciones (Administrador)")
    public List<SuscripcionResponse> suscripciones() {
        return contacto.listarSuscripciones();
    }

    @DeleteMapping("/newsletter/{id}")
    @Tag(name = "Newsletter")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Eliminar suscripción (Administrador)")
    public ResponseEntity<Void> eliminarSuscripcion(@PathVariable Long id) {
        contacto.eliminarSuscripcion(id);
        return ResponseEntity.noContent().build();
    }
}
