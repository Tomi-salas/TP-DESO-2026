package com.deso.api.usuario;

import com.deso.api.auditoria.IRegistroEjecucionProcesoDAO;
import com.deso.api.auditoria.RegistroEjecucionProceso;
import com.deso.api.configuracion.ExcepcionApi;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class GestorCandidatos {

    private static final int CANTIDAD_COLUMNAS_ESPERADAS = 11;
    private static final DateTimeFormatter FORMATO_FECHA_BARRAS = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final IUsuarioDAO usuarioDAO;
    private final ICandidatoDAO candidatoDAO;
    private final IRegistroEjecucionProcesoDAO registroProcesoDAO;

    @Transactional
    public ResultadoImportacionCandidatosDTO importarDesdeCsv(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ExcepcionApi(HttpStatus.BAD_REQUEST, "Debe seleccionar un archivo CSV con datos");
        }

        String nombreArchivo = archivo.getOriginalFilename();
        if (nombreArchivo != null && !nombreArchivo.toLowerCase().endsWith(".csv")) {
            throw new ExcepcionApi(HttpStatus.BAD_REQUEST, "El archivo debe tener extensión .csv");
        }

        int totalFilas = 0;
        int creados = 0;
        int actualizados = 0;
        int eliminados = 0;
        List<String> errores = new ArrayList<>();

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {

            String cabecera = lector.readLine();
            if (cabecera == null || cabecera.isBlank()) {
                throw new ExcepcionApi(HttpStatus.BAD_REQUEST, "El archivo CSV está vacío");
            }

            cabecera = quitarBom(cabecera);
            String[] columnasCabecera = cabecera.split(";", -1);
            if (columnasCabecera.length != CANTIDAD_COLUMNAS_ESPERADAS) {
                throw new ExcepcionApi(
                        HttpStatus.BAD_REQUEST,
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

                String resultado = procesarFila(linea, nroFila, errores);
                if ("CREADO".equals(resultado)) {
                    creados++;
                } else if ("ACTUALIZADO".equals(resultado)) {
                    actualizados++;
                } else if ("ELIMINADO".equals(resultado)) {
                    eliminados++;
                }
            }
        } catch (IOException ex) {
            throw new ExcepcionApi(HttpStatus.BAD_REQUEST, "No se pudo leer el archivo CSV");
        }

        registrarEjecucion(totalFilas, creados, actualizados, eliminados, errores.size());

        return ResultadoImportacionCandidatosDTO.builder()
                .totalFilas(totalFilas)
                .creados(creados)
                .actualizados(actualizados)
                .eliminados(eliminados)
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

    private String procesarFila(String linea, int nroFila, List<String> errores) {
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

        String apellido = campos[1].trim().toUpperCase();
        String nombre = campos[2].trim().toUpperCase();
        String nroDoc = campos[3].trim();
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
            if (candidatoExistenteOpt.isEmpty()) {
                errores.add("Fila " + nroFila + ": no existe candidato con número " + legajo + " para eliminar");
                return "ERROR";
            }
            Candidato candidato = candidatoExistenteOpt.get();
            candidato.setEstaActivo(false);
            candidatoDAO.modificar(candidato);
            return "ELIMINADO";
        }

        if (apellido.isEmpty() || nombre.isEmpty() || nroDoc.isEmpty() || tipoDoc.isEmpty()) {
            errores.add("Fila " + nroFila + ": apellido, nombre, tipo y número de documento son obligatorios");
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
            if (generoTexto.length() != 1) {
                errores.add("Fila " + nroFila + ": el género debe tener un solo carácter");
                return "ERROR";
            }
            genero = generoTexto.charAt(0);
        }

        if (candidatoExistenteOpt.isPresent()) {
            Candidato candidato = candidatoExistenteOpt.get();
            Usuario usuario = candidato.getUsuario();
            actualizarDatosUsuario(usuario, apellido, nombre, tipoDoc, nroDoc,
                    fechaNacimiento, genero, nacionalidad, email, escolaridad);
            candidato.setEstaActivo(true);
            usuarioDAO.modificar(usuario);
            candidatoDAO.modificar(candidato);
            return "ACTUALIZADO";
        }

        Optional<Usuario> usuarioPorDocOpt = usuarioDAO.buscarPorDocumento(tipoDoc, nroDoc);
        if (usuarioPorDocOpt.isPresent()) {
            Usuario usuarioExistente = usuarioPorDocOpt.get();
            Optional<Candidato> otroCandidato = usuarioExistente.obtenerRolCandidatoActivo();
            if (otroCandidato.isPresent() && !otroCandidato.get().getLegajoCandidato().equals(legajo)) {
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
        return "CREADO";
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

    private void registrarEjecucion(int total, int creados, int actualizados, int eliminados, int errores) {
        String detalle = String.format(
                "Filas: %d | Creados: %d | Actualizados: %d | Eliminados: %d | Errores: %d",
                total, creados, actualizados, eliminados, errores
        );
        if (detalle.length() > 500) {
            detalle = detalle.substring(0, 500);
        }

        RegistroEjecucionProceso registro = new RegistroEjecucionProceso();
        registro.setProceso("IMPORTACION_CANDIDATOS");
        registro.setAccion("IMPORTAR_CSV");
        registro.setFecha(LocalDate.now());
        registro.setHora(LocalTime.now());
        registro.setDetalle(detalle);
        registroProcesoDAO.guardar(registro);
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