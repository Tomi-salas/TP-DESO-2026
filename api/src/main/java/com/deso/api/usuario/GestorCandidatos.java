package com.deso.api.usuario;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.usuario.dto.CandidatoDTO;
import com.deso.api.usuario.dto.ResultadoImportacionCandidatosDTO;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Gestor del CU06 encargado de importar la nómina de candidatos desde CSV,
 * auditar cada alta, modificación o baja en {@code registro_auditoria} y consultar candidatos.
 */
@Service
@RequiredArgsConstructor
public class GestorCandidatos {

    private static final int CANTIDAD_COLUMNAS_ESPERADAS = 11;
    private static final DateTimeFormatter FORMATO_FECHA_BARRAS = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Set<String> TIPOS_DOCUMENTO_VALIDOS = Set.of("DNI", "LE", "LC", "PP");
    private static final Set<String> GENEROS_VALIDOS = Set.of("H", "M");

    private final IUsuarioDAO usuarioDAO;
    private final ICandidatoDAO candidatoDAO;
    private final GestorDeAuditoria gestorDeAuditoria;

    @Transactional
    public ResultadoImportacionCandidatosDTO importarDesdeCsv(MultipartFile archivo) {
        return importarDesdeCsv(archivo, null);
    }

    @Transactional
    public ResultadoImportacionCandidatosDTO importarDesdeCsv(MultipartFile archivo, Integer idUsuario) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ReglaNegocioException("Debe seleccionar un archivo CSV con datos");
        }

        String nombreArchivo = archivo.getOriginalFilename();
        if (nombreArchivo != null && !nombreArchivo.toLowerCase().endsWith(".csv")) {
            throw new ReglaNegocioException("El archivo debe tener extensión .csv");
        }

        int totalFilas = 0;
        int creados = 0;
        int actualizados = 0;
        int eliminados = 0;
        int sinCambios = 0;
        List<String> errores = new ArrayList<>();
        Set<Integer> legajosProcesados = new HashSet<>();
        Set<String> documentosProcesados = new HashSet<>();

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {

            String cabecera = lector.readLine();
            if (cabecera == null || cabecera.isBlank()) {
                throw new ReglaNegocioException("El archivo CSV está vacío");
            }

            cabecera = quitarBom(cabecera);
            String[] columnasCabecera = cabecera.split(";", -1);
            if (columnasCabecera.length != CANTIDAD_COLUMNAS_ESPERADAS) {
                throw new ReglaNegocioException(
                        "La cabecera del CSV debe contener exactamente 11 columnas separadas por ';'"
                );
            }

            String linea;
            int nroFila = 1;
            while ((linea = lector.readLine()) != null) {
                nroFila++;
                if (linea.isBlank()) {
                    continue;
                }
                totalFilas++;

                String resultado = procesarFila(
                        linea, nroFila, idUsuario, errores, legajosProcesados, documentosProcesados);
                switch (resultado) {
                    case "CREADO" -> creados++;
                    case "ACTUALIZADO" -> actualizados++;
                    case "ELIMINADO" -> eliminados++;
                    case "SIN_CAMBIOS" -> sinCambios++;
                    default -> {
                        // ERROR ya acumulado en la lista de errores
                    }
                }
            }
        } catch (IOException ex) {
            throw new ReglaNegocioException("No se pudo leer el archivo CSV");
        }

        return ResultadoImportacionCandidatosDTO.builder()
                .totalFilas(totalFilas)
                .creados(creados)
                .actualizados(actualizados)
                .eliminados(eliminados)
                .sinCambios(sinCambios)
                .cantidadErrores(errores.size())
                .errores(errores)
                .build();
    }

    @Transactional(readOnly = true)
    public List<CandidatoDTO> buscarCandidatos(String nombre, String apellido, String nroCandidato) {
        String filtroNombre = normalizarFiltro(nombre);
        String filtroApellido = normalizarFiltro(apellido);
        String filtroNro = normalizarFiltro(nroCandidato);

        return candidatoDAO.buscarPorFiltros(filtroNombre, filtroApellido, filtroNro)
                .stream()
                .map(this::convertirADto)
                .toList();
    }

    private String procesarFila(
            String linea,
            int nroFila,
            Integer idUsuario,
            List<String> errores,
            Set<Integer> legajosProcesados,
            Set<String> documentosProcesados) {
        String[] campos = linea.split(";", -1);
        if (campos.length != CANTIDAD_COLUMNAS_ESPERADAS) {
            errores.add("Fila " + nroFila + ": se esperaban 11 columnas y se encontraron " + campos.length);
            return "ERROR";
        }

        Integer legajo = parsearEnteroPositivo(campos[0]);
        if (legajo == null) {
            errores.add("Fila " + nroFila + ": el número de candidato es inválido");
            return "ERROR";
        }

        if (legajosProcesados.contains(legajo)) {
            errores.add("Fila " + nroFila + ": el número de candidato " + legajo + " está repetido en el CSV");
            return "ERROR";
        }

        String apellido = campos[1].trim().toUpperCase();
        String nombre = campos[2].trim().toUpperCase();
        String nroDoc = campos[3].trim().toUpperCase();
        String tipoDoc = campos[4].trim().toUpperCase();
        String fechaTexto = campos[5].trim();
        String generoTexto = campos[6].trim().toUpperCase();
        String nacionalidad = campos[7].trim().toUpperCase();
        String email = campos[8].trim();
        String escolaridad = campos[9].trim().toUpperCase();
        Boolean eliminado = parsearBooleano(campos[10]);

        if (eliminado == null) {
            errores.add("Fila " + nroFila + ": el campo Eliminado debe ser True o False");
            return "ERROR";
        }

        Optional<Candidato> candidatoExistenteOpt = candidatoDAO.buscarPorLegajo(legajo);

        if (eliminado) {
            legajosProcesados.add(legajo);
            if (candidatoExistenteOpt.isEmpty()) {
                return "SIN_CAMBIOS";
            }
            Candidato candidato = candidatoExistenteOpt.get();
            if (!Boolean.TRUE.equals(candidato.getEstaActivo())) {
                return "SIN_CAMBIOS";
            }
            candidato.setEstaActivo(false);
            candidatoDAO.modificar(candidato);
            gestorDeAuditoria.registrar(idUsuario, "BAJA", "Candidato", obtenerIdAuditoria(candidato));
            return "ELIMINADO";
        }

        if (apellido.isEmpty() || nombre.isEmpty() || nroDoc.isEmpty() || tipoDoc.isEmpty()) {
            errores.add("Fila " + nroFila + ": apellido, nombre, tipo y número de documento son obligatorios");
            return "ERROR";
        }

        if (!TIPOS_DOCUMENTO_VALIDOS.contains(tipoDoc)) {
            errores.add("Fila " + nroFila + ": tipo de documento inválido (" + tipoDoc
                    + "). Valores permitidos: DNI, LE, LC, PP");
            return "ERROR";
        }

        LocalDate fechaNacimiento = null;
        if (!fechaTexto.isEmpty()) {
            fechaNacimiento = parsearFecha(fechaTexto);
            if (fechaNacimiento == null) {
                errores.add("Fila " + nroFila + ": fecha de nacimiento inválida (" + fechaTexto + ")");
                return "ERROR";
            }
        }

        Character genero = null;
        if (!generoTexto.isEmpty()) {
            if (!GENEROS_VALIDOS.contains(generoTexto)) {
                errores.add("Fila " + nroFila + ": género inválido (" + generoTexto
                        + "). Valores permitidos: H o M");
                return "ERROR";
            }
            genero = generoTexto.charAt(0);
        }

        String claveDocumento = tipoDoc + "|" + nroDoc;
        if (documentosProcesados.contains(claveDocumento)) {
            errores.add("Fila " + nroFila + ": el documento " + tipoDoc + " " + nroDoc
                    + " está repetido en el CSV");
            return "ERROR";
        }

        if (candidatoExistenteOpt.isPresent()) {
            Candidato candidato = candidatoExistenteOpt.get();
            Usuario usuario = candidato.getUsuario();

            if (Boolean.TRUE.equals(candidato.getEstaActivo())
                    && datosIdenticos(usuario, apellido, nombre, tipoDoc, nroDoc,
                    fechaNacimiento, genero, nacionalidad, email, escolaridad)) {
                legajosProcesados.add(legajo);
                documentosProcesados.add(claveDocumento);
                return "SIN_CAMBIOS";
            }

            boolean cambioDocumento = !igualTextoMayus(usuario.getTipoDocumento(), tipoDoc)
                    || !igualTextoMayus(usuario.getNroDocumento(), nroDoc);
            if (cambioDocumento) {
                Optional<Usuario> usuarioConDocOpt = usuarioDAO.buscarPorDocumento(tipoDoc, nroDoc);
                if (usuarioConDocOpt.isPresent()
                        && !Objects.equals(usuarioConDocOpt.get().getIdUsuario(), usuario.getIdUsuario())) {
                    errores.add("Fila " + nroFila + ": el documento " + tipoDoc + " " + nroDoc
                            + " ya pertenece a otro usuario");
                    return "ERROR";
                }
            }

            actualizarDatosUsuario(usuario, apellido, nombre, tipoDoc, nroDoc,
                    fechaNacimiento, genero, nacionalidad, email, escolaridad);
            candidato.setEstaActivo(true);
            usuarioDAO.modificar(usuario);
            candidatoDAO.modificar(candidato);
            gestorDeAuditoria.registrar(idUsuario, "MODIFICACION", "Candidato", obtenerIdAuditoria(candidato));
            legajosProcesados.add(legajo);
            documentosProcesados.add(claveDocumento);
            return "ACTUALIZADO";
        }

        Optional<Usuario> usuarioPorDocOpt = usuarioDAO.buscarPorDocumento(tipoDoc, nroDoc);
        if (usuarioPorDocOpt.isPresent()) {
            Usuario usuarioExistente = usuarioPorDocOpt.get();
            Optional<Candidato> rolCandidatoPrevio = buscarCualquierRolCandidato(usuarioExistente);
            if (rolCandidatoPrevio.isPresent()
                    && !rolCandidatoPrevio.get().getLegajoCandidato().equals(legajo)) {
                errores.add("Fila " + nroFila + ": el documento " + tipoDoc + " " + nroDoc
                        + " ya está asociado a otro candidato");
                return "ERROR";
            }
            actualizarDatosUsuario(usuarioExistente, apellido, nombre, tipoDoc, nroDoc,
                    fechaNacimiento, genero, nacionalidad, email, escolaridad);
            Candidato nuevoCandidato = new Candidato(legajo);
            nuevoCandidato.setFechaAsignacion(LocalDate.now());
            nuevoCandidato.setEstaActivo(true);
            usuarioExistente.agregarRol(nuevoCandidato);
            usuarioDAO.modificar(usuarioExistente);
            gestorDeAuditoria.registrar(idUsuario, "ALTA", "Candidato", obtenerIdAuditoria(nuevoCandidato));
            legajosProcesados.add(legajo);
            documentosProcesados.add(claveDocumento);
            return "CREADO";
        }

        Usuario nuevoUsuario = new Usuario();
        actualizarDatosUsuario(nuevoUsuario, apellido, nombre, tipoDoc, nroDoc,
                fechaNacimiento, genero, nacionalidad, email, escolaridad);
        Candidato nuevoCandidato = new Candidato(legajo);
        nuevoCandidato.setFechaAsignacion(LocalDate.now());
        nuevoCandidato.setEstaActivo(true);
        nuevoUsuario.agregarRol(nuevoCandidato);
        usuarioDAO.guardar(nuevoUsuario);
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "Candidato", obtenerIdAuditoria(nuevoCandidato));
        legajosProcesados.add(legajo);
        documentosProcesados.add(claveDocumento);
        return "CREADO";
    }

    private Optional<Candidato> buscarCualquierRolCandidato(Usuario usuario) {
        if (usuario.getRoles() != null) {
            for (Rol rol : usuario.getRoles()) {
                if (rol instanceof Candidato candidato) {
                    return Optional.of(candidato);
                }
            }
        }
        return usuario.obtenerRolCandidatoActivo();
    }

    private Integer obtenerIdAuditoria(Candidato candidato) {
        return candidato.getIdRol() != null ? candidato.getIdRol() : candidato.getLegajoCandidato();
    }

    private boolean datosIdenticos(
            Usuario usuario,
            String apellido,
            String nombre,
            String tipoDoc,
            String nroDoc,
            LocalDate fechaNacimiento,
            Character genero,
            String nacionalidad,
            String email,
            String escolaridad) {
        return igualTextoMayus(usuario.getApellido(), apellido)
                && igualTextoMayus(usuario.getNombre(), nombre)
                && igualTextoMayus(usuario.getTipoDocumento(), tipoDoc)
                && igualTextoMayus(usuario.getNroDocumento(), nroDoc)
                && Objects.equals(usuario.getFechaNacimiento(), fechaNacimiento)
                && Objects.equals(usuario.getGenero(), genero)
                && igualTextoMayus(usuario.getNacionalidad(), nacionalidad)
                && igualEmail(usuario.getEmail(), email)
                && igualTextoMayus(usuario.getEscolaridad(), escolaridad);
    }

    private boolean igualTextoMayus(String actual, String nuevo) {
        String a = (actual == null || actual.isBlank()) ? null : actual.trim().toUpperCase();
        String b = (nuevo == null || nuevo.isBlank()) ? null : nuevo.trim().toUpperCase();
        return Objects.equals(a, b);
    }

    private boolean igualEmail(String actual, String nuevo) {
        String a = (actual == null || actual.isBlank()) ? null : actual.trim();
        String b = (nuevo == null || nuevo.isBlank()) ? null : nuevo.trim();
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.equalsIgnoreCase(b);
    }

    private void actualizarDatosUsuario(
            Usuario usuario,
            String apellido,
            String nombre,
            String tipoDoc,
            String nroDoc,
            LocalDate fechaNacimiento,
            Character genero,
            String nacionalidad,
            String email,
            String escolaridad) {
        usuario.setApellido(apellido);
        usuario.setNombre(nombre);
        usuario.setTipoDocumento(tipoDoc);
        usuario.setNroDocumento(nroDoc);
        usuario.setFechaNacimiento(fechaNacimiento);
        usuario.setGenero(genero);
        usuario.setNacionalidad(nacionalidad.isEmpty() ? null : nacionalidad);
        usuario.setEmail(email.isEmpty() ? null : email);
        usuario.setEscolaridad(escolaridad.isEmpty() ? null : escolaridad);
    }

    private CandidatoDTO convertirADto(Candidato candidato) {
        Usuario u = candidato.getUsuario();
        return CandidatoDTO.builder()
                .idRol(candidato.getIdRol())
                .idUsuario(u.getIdUsuario())
                .legajoCandidato(candidato.getLegajoCandidato())
                .nombre(u.getNombre())
                .apellido(u.getApellido())
                .tipoDocumento(u.getTipoDocumento())
                .nroDocumento(u.getNroDocumento())
                .fechaNacimiento(u.getFechaNacimiento())
                .genero(u.getGenero())
                .nacionalidad(u.getNacionalidad())
                .email(u.getEmail())
                .escolaridad(u.getEscolaridad())
                .estaActivo(candidato.getEstaActivo())
                .build();
    }

    private String quitarBom(String texto) {
        return texto.startsWith("\uFEFF") ? texto.substring(1) : texto;
    }

    private Integer parsearEnteroPositivo(String valor) {
        try {
            int numero = Integer.parseInt(valor.trim());
            return numero > 0 ? numero : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Boolean parsearBooleano(String valor) {
        String limpio = valor.trim().toLowerCase();
        if ("true".equals(limpio)) {
            return Boolean.TRUE;
        }
        if ("false".equals(limpio)) {
            return Boolean.FALSE;
        }
        return null;
    }

    private LocalDate parsearFecha(String valor) {
        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException ex) {
            try {
                return LocalDate.parse(valor, FORMATO_FECHA_BARRAS);
            } catch (DateTimeParseException ex2) {
                return null;
            }
        }
    }

    private String normalizarFiltro(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}