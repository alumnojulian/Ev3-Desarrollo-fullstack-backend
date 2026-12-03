package cl.duoc.levelup.service;

import cl.duoc.levelup.dto.ContactoDtos.MensajeRequest;
import cl.duoc.levelup.dto.ContactoDtos.MensajeResponse;
import cl.duoc.levelup.dto.ContactoDtos.MensajeSimple;
import cl.duoc.levelup.dto.ContactoDtos.SuscripcionResponse;
import cl.duoc.levelup.exception.RecursoNoEncontradoException;
import cl.duoc.levelup.model.MensajeContacto;
import cl.duoc.levelup.model.SuscripcionNewsletter;
import cl.duoc.levelup.repository.MensajeContactoRepository;
import cl.duoc.levelup.repository.SuscripcionNewsletterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Mensajes del formulario de contacto y suscripciones al newsletter. */
@Service
public class ContactoService {

    private final MensajeContactoRepository mensajes;
    private final SuscripcionNewsletterRepository suscripciones;

    public ContactoService(MensajeContactoRepository mensajes, SuscripcionNewsletterRepository suscripciones) {
        this.mensajes = mensajes;
        this.suscripciones = suscripciones;
    }

    @Transactional
    public MensajeResponse enviarMensaje(MensajeRequest req) {
        MensajeContacto m = new MensajeContacto();
        m.setNombre(req.nombre().trim());
        m.setCorreo(req.correo().trim().toLowerCase());
        m.setComentario(req.comentario().trim());
        return MensajeResponse.de(mensajes.save(m));
    }

    @Transactional(readOnly = true)
    public List<MensajeResponse> listarMensajes() {
        return mensajes.findAllByOrderByFechaDesc().stream().map(MensajeResponse::de).toList();
    }

    @Transactional
    public MensajeResponse marcarLeido(Long id, boolean leido) {
        MensajeContacto m = buscarMensaje(id);
        m.setLeido(leido);
        return MensajeResponse.de(m);
    }

    @Transactional
    public void eliminarMensaje(Long id) {
        mensajes.delete(buscarMensaje(id));
    }

    /** Idempotente: si el correo ya estaba suscrito no se duplica. */
    @Transactional
    public MensajeSimple suscribir(String correo) {
        String c = correo.trim().toLowerCase();
        if (suscripciones.existsByCorreoIgnoreCase(c)) {
            return new MensajeSimple("Ya estabas suscrito al newsletter. ¡Gracias por seguirnos!");
        }
        suscripciones.save(new SuscripcionNewsletter(c));
        return new MensajeSimple("¡Listo! Te suscribiste al newsletter de Level-Up Gamer.");
    }

    @Transactional(readOnly = true)
    public List<SuscripcionResponse> listarSuscripciones() {
        return suscripciones.findAllByOrderByFechaDesc().stream().map(SuscripcionResponse::de).toList();
    }

    @Transactional
    public void eliminarSuscripcion(Long id) {
        SuscripcionNewsletter s = suscripciones.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos la suscripción " + id + "."));
        suscripciones.delete(s);
    }

    private MensajeContacto buscarMensaje(Long id) {
        return mensajes.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("No encontramos el mensaje " + id + "."));
    }
}
